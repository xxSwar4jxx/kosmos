package space.swar4j.kosmos

import org.json.JSONArray
import java.util.Locale

data class ArkaUpdate(
    val buildNumber: Int,
    val displayVersion: String,
    val isPrerelease: Boolean,
    val releaseNotes: String,
    val apkUrl: String,
    val releaseUrl: String,
    val expectedSizeBytes: Long = -1L,
    val expectedSha256: String? = null
)

enum class UpdateStage {
    CHECK,
    DOWNLOAD,
    VERIFY,
    PERMISSION,
    INSTALL
}

sealed interface UpdateLifecycleState {
    data object Idle : UpdateLifecycleState
    data object Checking : UpdateLifecycleState
    data class UpdateAvailable(val update: ArkaUpdate) : UpdateLifecycleState
    data object UpToDate : UpdateLifecycleState
    data class Downloading(
        val update: ArkaUpdate,
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val progressPercent: Int?,
        val isPaused: Boolean = false,
        val isPending: Boolean = false,
        val pauseReason: Int? = null
    ) : UpdateLifecycleState

    data class Verifying(val update: ArkaUpdate) : UpdateLifecycleState

    data class ReadyToInstall(
        val update: ArkaUpdate,
        val apkPath: String,
        val verifiedSizeBytes: Long,
        val sha256Verified: Boolean
    ) : UpdateLifecycleState

    data class PermissionRequired(
        val update: ArkaUpdate,
        val apkPath: String? = null
    ) : UpdateLifecycleState

    data class Installing(
        val update: ArkaUpdate,
        val sessionId: Int? = null,
        val awaitingUserAction: Boolean = false,
        val apkPath: String? = null,
        val confirmIntentAvailable: Boolean = false
    ) : UpdateLifecycleState

    data class Succeeded(
        val installedBuild: Int,
        val displayVersion: String
    ) : UpdateLifecycleState

    data class Cancelled(
        val update: ArkaUpdate,
        val apkPath: String? = null,
        val message: String? = null
    ) : UpdateLifecycleState

    data class Failed(
        val update: ArkaUpdate?,
        val stage: UpdateStage,
        val message: String,
        val retryable: Boolean = true,
        val apkPath: String? = null
    ) : UpdateLifecycleState
}

enum class InstallOutcomeKind {
    PENDING_USER_ACTION,
    SUCCESS,
    CANCELLED,
    FAILED
}

data class InstallCallbackDecision(
    val kind: InstallOutcomeKind,
    val reason: String? = null
)

/**
 * Pure-Kotlin parsing, progress, timeout, digest, and installer-status helpers
 * for the in-app update lifecycle.
 */
object ArkaUpdateLogic {
    private val BUILD_TAG_REGEX = Regex("arka-build-(\\d+)-")
    private val SHA256_HEX_REGEX = Regex("^[a-f0-9]{64}$")

    const val MISSING_ROW_TIMEOUT_MS = 15_000L
    const val STALL_TIMEOUT_MS = 60_000L
    const val PENDING_TIMEOUT_MS = 45_000L

    fun isValidApkUrl(url: String): Boolean {
        return url.startsWith("https://github.com/") &&
            url.endsWith(".apk", ignoreCase = true) ||
            (url.startsWith("https://github.com/") && url.contains("/releases/download/"))
    }

    fun normalizeReleaseNotes(raw: String?, isJsonNull: Boolean = false): String {
        if (isJsonNull || raw == null) return ""
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.equals("null", ignoreCase = true)) return ""
        return trimmed.take(4000)
    }

    fun parseSha256Digest(rawDigest: String?): String? {
        if (rawDigest.isNullOrBlank()) return null
        val cleaned = rawDigest.trim().lowercase(Locale.ROOT)
            .removePrefix("sha256:")
            .removePrefix("sha-256:")
            .trim()
        return cleaned.takeIf { SHA256_HEX_REGEX.matches(it) }
    }

    fun parseLatestUpdateFromReleasesJson(rawJson: String, currentVersionCode: Int): ArkaUpdate? {
        val releases = JSONArray(rawJson)
        val latest = (0 until releases.length()).map { releases.getJSONObject(it) }
            .filterNot { it.optBoolean("draft", false) }
            .mapNotNull { release ->
                val tag = if (release.isNull("tag_name")) "" else release.optString("tag_name", "")
                val build = BUILD_TAG_REGEX.find(tag)?.groupValues?.getOrNull(1)?.toIntOrNull()
                    ?: return@mapNotNull null
                val assets = release.optJSONArray("assets") ?: return@mapNotNull null
                val apk = (0 until assets.length()).map { assets.getJSONObject(it) }
                    .firstOrNull { !it.isNull("name") && it.optString("name", "").endsWith(".apk", ignoreCase = true) }
                    ?: return@mapNotNull null
                val name = if (release.isNull("name")) "" else release.optString("name", "").trim()
                val notes = normalizeReleaseNotes(
                    raw = if (release.isNull("body")) null else release.optString("body", ""),
                    isJsonNull = release.isNull("body")
                )
                val apkUrl = if (apk.isNull("browser_download_url")) "" else apk.optString("browser_download_url", "").trim()
                if (apkUrl.isBlank()) return@mapNotNull null
                val releaseUrl = if (release.isNull("html_url")) "" else release.optString("html_url", "").trim()
                val expectedSize = apk.optLong("size", -1L).let { if (it > 0L) it else -1L }
                val expectedSha256 = if (apk.isNull("digest")) null else parseSha256Digest(apk.optString("digest", ""))
                ArkaUpdate(
                    buildNumber = build,
                    displayVersion = name.ifBlank { "Build $build" },
                    isPrerelease = release.optBoolean("prerelease", false),
                    releaseNotes = notes,
                    apkUrl = apkUrl,
                    releaseUrl = releaseUrl,
                    expectedSizeBytes = expectedSize,
                    expectedSha256 = expectedSha256
                )
            }.maxByOrNull { it.buildNumber }
        return if (latest == null || latest.buildNumber <= currentVersionCode) null else latest
    }

    fun computeDownloadProgress(bytesDownloaded: Long, totalBytes: Long): Int? {
        if (totalBytes <= 0L) return null
        val safeDownloaded = bytesDownloaded.coerceAtLeast(0L)
        return ((safeDownloaded * 100.0) / totalBytes.toDouble()).toInt().coerceIn(0, 100)
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 0L) return "0 B"
        val mb = bytes.toDouble() / (1024.0 * 1024.0)
        return if (mb >= 1.0) {
            String.format(Locale.US, "%.1f MB", mb)
        } else {
            val kb = bytes.toDouble() / 1024.0
            String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(0.0))
        }
    }

    fun isMissingRowTimedOut(missingSinceMs: Long?, nowMs: Long): Boolean {
        return missingSinceMs != null && (nowMs - missingSinceMs) >= MISSING_ROW_TIMEOUT_MS
    }

    fun isDownloadStalled(
        lastProgressMs: Long,
        nowMs: Long,
        isPending: Boolean,
        isPaused: Boolean
    ): Boolean {
        val elapsed = nowMs - lastProgressMs
        return when {
            isPending -> elapsed >= PENDING_TIMEOUT_MS
            isPaused -> elapsed >= STALL_TIMEOUT_MS
            else -> elapsed >= STALL_TIMEOUT_MS
        }
    }

    fun isInstalledBuildUpToDate(installedBuild: Int, expectedBuild: Int): Boolean {
        return expectedBuild > 0 && installedBuild >= expectedBuild
    }

    /**
     * Maps Android PackageInstaller status constants (numeric values used so this helper stays
     * pure Kotlin and testable without Android framework stubs).
     */
    fun classifyInstallerStatus(status: Int, statusMessage: String?): InstallCallbackDecision {
        return when (status) {
            STATUS_PENDING_USER_ACTION -> InstallCallbackDecision(
                kind = InstallOutcomeKind.PENDING_USER_ACTION,
                reason = statusMessage
            )
            STATUS_SUCCESS -> InstallCallbackDecision(
                kind = InstallOutcomeKind.SUCCESS,
                reason = statusMessage
            )
            STATUS_FAILURE_ABORTED -> InstallCallbackDecision(
                kind = InstallOutcomeKind.CANCELLED,
                reason = statusMessage?.takeIf { it.isNotBlank() && !it.equals("null", true) }
            )
            STATUS_FAILURE_CONFLICT -> InstallCallbackDecision(
                kind = InstallOutcomeKind.FAILED,
                reason = statusMessage?.takeIf { it.isNotBlank() } ?: "Signature conflict with the installed app."
            )
            STATUS_FAILURE_STORAGE -> InstallCallbackDecision(
                kind = InstallOutcomeKind.FAILED,
                reason = statusMessage?.takeIf { it.isNotBlank() } ?: "Not enough storage space to install the update."
            )
            STATUS_FAILURE_INCOMPATIBLE -> InstallCallbackDecision(
                kind = InstallOutcomeKind.FAILED,
                reason = statusMessage?.takeIf { it.isNotBlank() } ?: "This update is incompatible with this device."
            )
            STATUS_FAILURE_INVALID -> InstallCallbackDecision(
                kind = InstallOutcomeKind.FAILED,
                reason = statusMessage?.takeIf { it.isNotBlank() } ?: "The downloaded APK package is invalid."
            )
            STATUS_FAILURE_BLOCKED -> InstallCallbackDecision(
                kind = InstallOutcomeKind.FAILED,
                reason = statusMessage?.takeIf { it.isNotBlank() } ?: "Installation was blocked by the system."
            )
            else -> InstallCallbackDecision(
                kind = InstallOutcomeKind.FAILED,
                reason = statusMessage?.takeIf { it.isNotBlank() && !it.equals("null", true) }
                    ?: "Package installer failed (status $status)."
            )
        }
    }

    // Standard android.content.pm.PackageInstaller status constant values.
    const val STATUS_PENDING_USER_ACTION = -1
    const val STATUS_SUCCESS = 0
    const val STATUS_FAILURE = 1
    const val STATUS_FAILURE_BLOCKED = 2
    const val STATUS_FAILURE_ABORTED = 3
    const val STATUS_FAILURE_INVALID = 4
    const val STATUS_FAILURE_CONFLICT = 5
    const val STATUS_FAILURE_STORAGE = 6
    const val STATUS_FAILURE_INCOMPATIBLE = 7
}
