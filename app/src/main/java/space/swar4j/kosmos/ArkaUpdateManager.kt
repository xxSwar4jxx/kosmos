package space.swar4j.kosmos

import android.app.DownloadManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.util.Log
import androidx.core.content.IntentCompat
import androidx.core.content.edit
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

object ArkaUpdateManager {
    private const val TAG = "ArkaUpdate"
    private const val RELEASES_API = "https://api.github.com/repos/xxSwar4jxx/kosmos/releases?per_page=50"
    private const val APK_MIME = "application/vnd.android.package-archive"
    private const val PREFS_NAME = "arka_update_state"

    private const val KEY_PENDING_BUILD = "pending_build"
    private const val KEY_PENDING_VERSION = "pending_version"
    private const val KEY_PENDING_PRERELEASE = "pending_prerelease"
    private const val KEY_PENDING_NOTES = "pending_notes"
    private const val KEY_PENDING_APK_URL = "pending_apk_url"
    private const val KEY_PENDING_RELEASE_URL = "pending_release_url"
    private const val KEY_PENDING_APK_PATH = "pending_apk_path"
    private const val KEY_PENDING_EXPECTED_SIZE = "pending_expected_size"
    private const val KEY_PENDING_SHA256 = "pending_sha256"
    private const val KEY_PENDING_SESSION_ID = "pending_session_id"
    private const val KEY_ACTIVE_DOWNLOAD_ID = "active_download_id"

    const val ACTION_INSTALL_RESULT = "space.swar4j.kosmos.ACTION_UPDATE_INSTALL_RESULT"
    const val EXTRA_BUILD_NUMBER = "extra_build_number"
    const val EXTRA_DISPLAY_VERSION = "extra_display_version"
    const val EXTRA_APK_PATH = "extra_apk_path"

    private val _state = MutableStateFlow<UpdateLifecycleState>(UpdateLifecycleState.Idle)
    val state: StateFlow<UpdateLifecycleState> = _state.asStateFlow()

    @Volatile
    private var pendingConfirmIntent: Intent? = null

    @Volatile
    private var activeDownloadId: Long = -1L

    fun dismissTransientState() {
        val current = _state.value
        if (current is UpdateLifecycleState.Downloading || current is UpdateLifecycleState.Verifying) {
            return
        }
        pendingConfirmIntent = null
        _state.value = UpdateLifecycleState.Idle
    }

    fun getInstalledBuildNumber(context: Context): Int {
        return runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            PackageInfoCompat.getLongVersionCode(info).toInt()
        }.getOrDefault(BuildConfig.VERSION_CODE)
    }

    fun canInstallPackages(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun launchPendingConfirmIntent(context: Context): Boolean {
        val confirm = pendingConfirmIntent ?: return false
        return runCatching {
            context.startActivity(Intent(confirm).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }

    fun cancelActiveDownload(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val id = if (activeDownloadId > 0L) activeDownloadId else prefs.getLong(KEY_ACTIVE_DOWNLOAD_ID, -1L)
        if (id > 0L) {
            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            runCatching { manager.remove(id) }
            activeDownloadId = -1L
            prefs.edit { remove(KEY_ACTIVE_DOWNLOAD_ID) }
        }
    }

    suspend fun checkForUpdates(context: Context): ArkaUpdate? = withContext(Dispatchers.IO) {
        val currentState = _state.value
        val shouldEmitChecking = currentState !is UpdateLifecycleState.Downloading &&
            currentState !is UpdateLifecycleState.Verifying &&
            currentState !is UpdateLifecycleState.Installing
        if (shouldEmitChecking) {
            _state.value = UpdateLifecycleState.Checking
        }

        val connection = URL(RELEASES_API).openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 12_000
        connection.readTimeout = 12_000
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("User-Agent", "Arka-Android-Updater")
        connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        try {
            if (connection.responseCode !in 200..299) {
                throw IllegalStateException("GitHub update check failed (HTTP ${connection.responseCode})")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val installedBuild = getInstalledBuildNumber(context)
            val latest = ArkaUpdateLogic.parseLatestUpdateFromReleasesJson(body, installedBuild)
            if (shouldEmitChecking) {
                _state.value = if (latest == null) {
                    UpdateLifecycleState.UpToDate
                } else {
                    UpdateLifecycleState.UpdateAvailable(latest)
                }
            }
            latest
        } catch (error: Exception) {
            if (shouldEmitChecking && error !is CancellationException) {
                val localized = ArkaLocaleManager.wrapContext(context)
                _state.value = UpdateLifecycleState.Failed(
                    update = null,
                    stage = UpdateStage.CHECK,
                    message = error.message ?: localized.getString(R.string.msg_update_check_failed),
                    retryable = true
                )
            }
            throw error
        } finally {
            connection.disconnect()
        }
    }

    /**
     * Checks persisted pending install metadata on startup/resume so we confirm actual installed
     * version changes after Android restarts the app, and never leave the UI stuck on "Installing".
     */
    fun reconcileStateOnResume(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val pendingBuild = prefs.getInt(KEY_PENDING_BUILD, -1)
        if (pendingBuild > 0) {
            val installedBuild = getInstalledBuildNumber(context)
            val pendingVersion = prefs.getString(KEY_PENDING_VERSION, null) ?: "Build $pendingBuild"
            val pendingApkPath = prefs.getString(KEY_PENDING_APK_PATH, null)
            if (ArkaUpdateLogic.isInstalledBuildUpToDate(installedBuild, pendingBuild)) {
                cleanupApkFile(pendingApkPath)
                clearPendingPrefs(context)
                pendingConfirmIntent = null
                _state.value = UpdateLifecycleState.Succeeded(installedBuild, pendingVersion)
                return
            }

            val current = _state.value
            val pendingUpdate = loadPendingUpdate(context)
            if (current is UpdateLifecycleState.PermissionRequired && canInstallPackages(context)) {
                val apkFile = pendingApkPath?.let(::File)?.takeIf { it.isFile && it.length() > 0L }
                _state.value = if (apkFile != null && pendingUpdate != null) {
                    UpdateLifecycleState.ReadyToInstall(
                        update = pendingUpdate,
                        apkPath = apkFile.absolutePath,
                        verifiedSizeBytes = apkFile.length(),
                        sha256Verified = pendingUpdate.expectedSha256 != null
                    )
                } else {
                    UpdateLifecycleState.Idle
                }
                return
            }

            if (current is UpdateLifecycleState.Installing) {
                val sessionId = prefs.getInt(KEY_PENDING_SESSION_ID, -1)
                val sessionAlive = sessionId > 0 && runCatching {
                    context.packageManager.packageInstaller.mySessions.any { it.sessionId == sessionId }
                }.getOrDefault(false)
                if (!sessionAlive && pendingConfirmIntent == null && pendingUpdate != null) {
                    val apkFile = pendingApkPath?.let(::File)?.takeIf { it.isFile && it.length() > 0L }
                    _state.value = if (apkFile != null) {
                        UpdateLifecycleState.Cancelled(
                            update = pendingUpdate,
                            apkPath = apkFile.absolutePath,
                            message = null
                        )
                    } else {
                        UpdateLifecycleState.Idle
                    }
                }
            }
        }
    }

    /**
     * Full update pipeline: permission check -> DownloadManager download with real progress &
     * timeouts -> size/SHA-256/PackageArchiveInfo verification -> PackageInstaller session commit.
     */
    suspend fun downloadAndInstall(context: Context, update: ArkaUpdate) = withContext(Dispatchers.IO) {
        val localized = ArkaLocaleManager.wrapContext(context)
        if (!ArkaUpdateLogic.isValidApkUrl(update.apkUrl)) {
            val message = localized.getString(R.string.err_update_untrusted_url)
            _state.value = UpdateLifecycleState.Failed(update, UpdateStage.DOWNLOAD, message, retryable = false)
            return@withContext
        }

        val apkFile = apkDestinationFile(context, update.buildNumber)
        savePendingUpdate(context, update, apkFile.absolutePath)

        // Reuse an already downloaded and valid APK (e.g. retrying after permission grant or cancel).
        val cachedVerification = if (apkFile.isFile && apkFile.length() > 0L) {
            _state.value = UpdateLifecycleState.Verifying(update)
            verifyApk(context, update, apkFile)
        } else {
            null
        }

        val verifiedFile = if (cachedVerification is VerificationResult.Valid) {
            _state.value = UpdateLifecycleState.ReadyToInstall(
                update = update,
                apkPath = apkFile.absolutePath,
                verifiedSizeBytes = cachedVerification.sizeBytes,
                sha256Verified = cachedVerification.sha256Verified
            )
            apkFile
        } else {
            if (apkFile.exists()) apkFile.delete()
            if (!canInstallPackages(context)) {
                _state.value = UpdateLifecycleState.PermissionRequired(update, apkPath = null)
                withContext(Dispatchers.Main) { openInstallPermissionSettings(context) }
                return@withContext
            }

            val downloadedFile = try {
                downloadApkWithProgress(context, update, apkFile, localized)
            } catch (cancel: CancellationException) {
                cancelActiveDownload(context)
                cleanupApkFile(apkFile.absolutePath)
                _state.value = UpdateLifecycleState.Cancelled(update, apkPath = null)
                throw cancel
            } catch (error: Exception) {
                cancelActiveDownload(context)
                cleanupApkFile(apkFile.absolutePath)
                _state.value = UpdateLifecycleState.Failed(
                    update = update,
                    stage = UpdateStage.DOWNLOAD,
                    message = error.message ?: localized.getString(R.string.msg_update_download_failed),
                    retryable = true
                )
                return@withContext
            }

            _state.value = UpdateLifecycleState.Verifying(update)
            when (val verification = verifyApk(context, update, downloadedFile)) {
                is VerificationResult.Valid -> {
                    _state.value = UpdateLifecycleState.ReadyToInstall(
                        update = update,
                        apkPath = downloadedFile.absolutePath,
                        verifiedSizeBytes = verification.sizeBytes,
                        sha256Verified = verification.sha256Verified
                    )
                    downloadedFile
                }
                is VerificationResult.Invalid -> {
                    cleanupApkFile(downloadedFile.absolutePath)
                    _state.value = UpdateLifecycleState.Failed(
                        update = update,
                        stage = UpdateStage.VERIFY,
                        message = verification.reason,
                        retryable = true
                    )
                    return@withContext
                }
            }
        }

        if (!canInstallPackages(context)) {
            _state.value = UpdateLifecycleState.PermissionRequired(update, apkPath = verifiedFile.absolutePath)
            withContext(Dispatchers.Main) { openInstallPermissionSettings(context) }
            return@withContext
        }

        installVerifiedApk(context, update, verifiedFile)
    }

    /**
     * Installs an already verified APK using Android's PackageInstaller session API with status
     * callbacks handled by [ArkaUpdateInstallReceiver].
     */
    suspend fun installVerifiedApk(context: Context, update: ArkaUpdate, apkFile: File) = withContext(Dispatchers.IO) {
        val localized = ArkaLocaleManager.wrapContext(context)
        if (!apkFile.isFile || apkFile.length() <= 0L) {
            _state.value = UpdateLifecycleState.Failed(
                update = update,
                stage = UpdateStage.INSTALL,
                message = localized.getString(R.string.update_err_apk_missing),
                retryable = true
            )
            return@withContext
        }

        if (!canInstallPackages(context)) {
            _state.value = UpdateLifecycleState.PermissionRequired(update, apkPath = apkFile.absolutePath)
            withContext(Dispatchers.Main) { openInstallPermissionSettings(context) }
            return@withContext
        }

        val installer = context.packageManager.packageInstaller
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val oldSessionId = prefs.getInt(KEY_PENDING_SESSION_ID, -1)
        if (oldSessionId > 0) {
            runCatching { installer.abandonSession(oldSessionId) }
        }
        pendingConfirmIntent = null

        var session: PackageInstaller.Session? = null
        var committed = false
        try {
            val fileSize = apkFile.length()
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(context.packageName)
                setSize(fileSize)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
                }
            }
            val sessionId = installer.createSession(params)
            savePendingUpdate(context, update, apkFile.absolutePath, sessionId)
            session = installer.openSession(sessionId)

            _state.value = UpdateLifecycleState.Installing(
                update = update,
                sessionId = sessionId,
                awaitingUserAction = false,
                apkPath = apkFile.absolutePath
            )

            FileInputStream(apkFile).use { input ->
                session.openWrite("Arka-${update.buildNumber}.apk", 0L, fileSize).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                    }
                    session.fsync(output)
                }
            }

            val callbackIntent = Intent(context, ArkaUpdateInstallReceiver::class.java).apply {
                action = ACTION_INSTALL_RESULT
                setPackage(context.packageName)
                putExtra(EXTRA_BUILD_NUMBER, update.buildNumber)
                putExtra(EXTRA_DISPLAY_VERSION, update.displayVersion)
                putExtra(EXTRA_APK_PATH, apkFile.absolutePath)
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
            val pendingIntent = PendingIntent.getBroadcast(context, sessionId, callbackIntent, flags)

            session.commit(pendingIntent.intentSender)
            committed = true
            Log.i(TAG, "Committed PackageInstaller session $sessionId for build ${update.buildNumber}")
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            Log.e(TAG, "PackageInstaller commit failed", error)
            if (!committed) {
                runCatching { session?.abandon() }
            }
            _state.value = UpdateLifecycleState.Failed(
                update = update,
                stage = UpdateStage.INSTALL,
                message = error.message ?: localized.getString(R.string.update_err_installer_launch),
                retryable = true,
                apkPath = apkFile.absolutePath
            )
        } finally {
            runCatching { session?.close() }
        }
    }

    internal fun onInstallerStatusReceived(
        context: Context,
        status: Int,
        statusMessage: String?,
        confirmIntent: Intent?,
        sessionId: Int,
        expectedBuild: Int,
        displayVersion: String,
        apkPath: String?
    ) {
        val localized = ArkaLocaleManager.wrapContext(context)
        val decision = ArkaUpdateLogic.classifyInstallerStatus(status, statusMessage)
        val update = loadPendingUpdate(context) ?: ArkaUpdate(
            buildNumber = expectedBuild,
            displayVersion = displayVersion.ifBlank { "Build $expectedBuild" },
            isPrerelease = false,
            releaseNotes = "",
            apkUrl = "",
            releaseUrl = ""
        )

        Log.i(TAG, "Installer callback status=$status kind=${decision.kind} session=$sessionId msg=$statusMessage")

        when (decision.kind) {
            InstallOutcomeKind.PENDING_USER_ACTION -> {
                pendingConfirmIntent = confirmIntent
                _state.value = UpdateLifecycleState.Installing(
                    update = update,
                    sessionId = sessionId.takeIf { it > 0 },
                    awaitingUserAction = true,
                    apkPath = apkPath,
                    confirmIntentAvailable = confirmIntent != null
                )
                if (confirmIntent != null) {
                    val launched = launchPendingConfirmIntent(context)
                    if (!launched) {
                        Log.w(TAG, "Could not auto-launch installer confirmation from receiver; user can tap Open installer.")
                    }
                }
            }

            InstallOutcomeKind.SUCCESS -> {
                pendingConfirmIntent = null
                val installedBuild = getInstalledBuildNumber(context)
                if (ArkaUpdateLogic.isInstalledBuildUpToDate(installedBuild, expectedBuild)) {
                    cleanupApkFile(apkPath)
                    clearPendingPrefs(context)
                    _state.value = UpdateLifecycleState.Succeeded(
                        installedBuild = installedBuild,
                        displayVersion = displayVersion.ifBlank { update.displayVersion }
                    )
                } else {
                    _state.value = UpdateLifecycleState.Failed(
                        update = update,
                        stage = UpdateStage.INSTALL,
                        message = localized.getString(R.string.update_err_version_mismatch, expectedBuild, installedBuild),
                        retryable = true,
                        apkPath = apkPath
                    )
                }
            }

            InstallOutcomeKind.CANCELLED -> {
                pendingConfirmIntent = null
                _state.value = UpdateLifecycleState.Cancelled(
                    update = update,
                    apkPath = apkPath,
                    message = decision.reason
                )
            }

            InstallOutcomeKind.FAILED -> {
                pendingConfirmIntent = null
                val isCorrupt = status == PackageInstaller.STATUS_FAILURE_INVALID
                if (isCorrupt) {
                    cleanupApkFile(apkPath)
                }
                _state.value = UpdateLifecycleState.Failed(
                    update = update,
                    stage = UpdateStage.INSTALL,
                    message = decision.reason ?: localized.getString(R.string.update_err_installer_launch),
                    retryable = true,
                    apkPath = if (isCorrupt) null else apkPath
                )
            }
        }
    }

    private suspend fun downloadApkWithProgress(
        context: Context,
        update: ArkaUpdate,
        destinationFile: File,
        localized: Context
    ): File {
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val previousId = prefs.getLong(KEY_ACTIVE_DOWNLOAD_ID, -1L)
        if (previousId > 0L) {
            runCatching { manager.remove(previousId) }
        }

        destinationFile.parentFile?.mkdirs()
        if (destinationFile.exists()) destinationFile.delete()

        val request = DownloadManager.Request(Uri.parse(update.apkUrl))
            .setTitle("Arka update • ${update.displayVersion}")
            .setDescription(localized.getString(R.string.update_stage_downloading))
            .setMimeType(APK_MIME)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, destinationFile.name)

        val downloadId = manager.enqueue(request)
        activeDownloadId = downloadId
        prefs.edit { putLong(KEY_ACTIVE_DOWNLOAD_ID, downloadId) }

        var lastProgressAt = System.currentTimeMillis()
        var lastBytes = -1L
        var missingRowSince: Long? = null

        _state.value = UpdateLifecycleState.Downloading(
            update = update,
            bytesDownloaded = 0L,
            totalBytes = update.expectedSizeBytes,
            progressPercent = null,
            isPending = true
        )

        try {
            while (true) {
                val now = System.currentTimeMillis()
                var completed = false
                var completedUri: Uri? = null

                manager.query(DownloadManager.Query().setFilterById(downloadId))?.use { cursor ->
                    if (!cursor.moveToFirst()) {
                        if (missingRowSince == null) missingRowSince = now
                        if (ArkaUpdateLogic.isMissingRowTimedOut(missingRowSince, now)) {
                            throw IllegalStateException(localized.getString(R.string.update_err_missing_download))
                        }
                    } else {
                        missingRowSince = null
                        val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                        val bytes = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                            .coerceAtLeast(0L)
                        val cursorTotal = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                        val total = when {
                            cursorTotal > 0L -> cursorTotal
                            update.expectedSizeBytes > 0L -> update.expectedSizeBytes
                            else -> -1L
                        }
                        val progress = ArkaUpdateLogic.computeDownloadProgress(bytes, total)
                        val reason = runCatching {
                            cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                        }.getOrNull()

                        if (bytes > lastBytes) {
                            lastBytes = bytes
                            lastProgressAt = now
                        }

                        when (status) {
                            DownloadManager.STATUS_PENDING -> {
                                _state.value = UpdateLifecycleState.Downloading(
                                    update = update,
                                    bytesDownloaded = bytes,
                                    totalBytes = total,
                                    progressPercent = progress,
                                    isPending = true
                                )
                                if (ArkaUpdateLogic.isDownloadStalled(lastProgressAt, now, isPending = true, isPaused = false)) {
                                    throw IllegalStateException(localized.getString(R.string.update_err_download_stalled))
                                }
                            }

                            DownloadManager.STATUS_PAUSED -> {
                                _state.value = UpdateLifecycleState.Downloading(
                                    update = update,
                                    bytesDownloaded = bytes,
                                    totalBytes = total,
                                    progressPercent = progress,
                                    isPaused = true,
                                    pauseReason = reason
                                )
                                if (ArkaUpdateLogic.isDownloadStalled(lastProgressAt, now, isPending = false, isPaused = true)) {
                                    throw IllegalStateException(localized.getString(R.string.update_err_download_stalled))
                                }
                            }

                            DownloadManager.STATUS_RUNNING -> {
                                _state.value = UpdateLifecycleState.Downloading(
                                    update = update,
                                    bytesDownloaded = bytes,
                                    totalBytes = total,
                                    progressPercent = progress
                                )
                                if (ArkaUpdateLogic.isDownloadStalled(lastProgressAt, now, isPending = false, isPaused = false)) {
                                    throw IllegalStateException(localized.getString(R.string.update_err_download_stalled))
                                }
                            }

                            DownloadManager.STATUS_SUCCESSFUL -> {
                                completedUri = manager.getUriForDownloadedFile(downloadId)
                                if (completedUri == null) {
                                    if (!destinationFile.isFile || destinationFile.length() <= 0L) {
                                        throw IllegalStateException(localized.getString(R.string.update_err_missing_uri))
                                    }
                                }
                                completed = true
                            }

                            DownloadManager.STATUS_FAILED -> {
                                val code = reason ?: -1
                                throw IllegalStateException(localized.getString(R.string.update_err_download_code, code))
                            }
                        }
                    }
                } ?: run {
                    if (missingRowSince == null) missingRowSince = now
                    if (ArkaUpdateLogic.isMissingRowTimedOut(missingRowSince, now)) {
                        throw IllegalStateException(localized.getString(R.string.update_err_missing_download))
                    }
                }

                if (completed) {
                    // Ensure the APK exists at destinationFile; if DownloadManager only exposed a URI, copy it.
                    if (!destinationFile.isFile || destinationFile.length() <= 0L) {
                        val uri = completedUri
                            ?: throw IllegalStateException(localized.getString(R.string.update_err_missing_uri))
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            destinationFile.outputStream().use { output -> input.copyTo(output) }
                        } ?: throw IllegalStateException(localized.getString(R.string.update_err_missing_uri))
                    }
                    return destinationFile
                }

                delay(500L)
            }
        } finally {
            activeDownloadId = -1L
            prefs.edit { remove(KEY_ACTIVE_DOWNLOAD_ID) }
        }
    }

    private sealed interface VerificationResult {
        data class Valid(val sizeBytes: Long, val sha256Verified: Boolean) : VerificationResult
        data class Invalid(val reason: String) : VerificationResult
    }

    private fun verifyApk(context: Context, update: ArkaUpdate, apkFile: File): VerificationResult {
        val localized = ArkaLocaleManager.wrapContext(context)
        if (!apkFile.isFile || apkFile.length() <= 0L) {
            return VerificationResult.Invalid(localized.getString(R.string.update_err_apk_missing))
        }
        val size = apkFile.length()
        if (update.expectedSizeBytes > 0L && size != update.expectedSizeBytes) {
            return VerificationResult.Invalid(localized.getString(R.string.update_err_verify_size))
        }

        val sha256Verified = if (!update.expectedSha256.isNullOrBlank()) {
            val actualHash = computeSha256(apkFile)
                ?: return VerificationResult.Invalid(localized.getString(R.string.update_err_verify_hash))
            if (!actualHash.equals(update.expectedSha256, ignoreCase = true)) {
                return VerificationResult.Invalid(localized.getString(R.string.update_err_verify_hash))
            }
            true
        } else {
            false
        }

        val archiveInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageArchiveInfo(
                    apkFile.absolutePath,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageArchiveInfo(apkFile.absolutePath, 0)
            }
        }.getOrNull() ?: return VerificationResult.Invalid(localized.getString(R.string.update_err_verify_package))

        if (archiveInfo.packageName != context.packageName) {
            return VerificationResult.Invalid(localized.getString(R.string.update_err_verify_package))
        }
        val archiveBuild = PackageInfoCompat.getLongVersionCode(archiveInfo).toInt()
        if (archiveBuild < update.buildNumber) {
            return VerificationResult.Invalid(localized.getString(R.string.update_err_verify_package))
        }

        return VerificationResult.Valid(sizeBytes = size, sha256Verified = sha256Verified)
    }

    private fun computeSha256(file: File): String? {
        return runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { input ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count <= 0) break
                    digest.update(buffer, 0, count)
                }
            }
            digest.digest().joinToString("") { "%02x".format(Locale.ROOT, it) }
        }.getOrNull()
    }

    private fun apkDestinationFile(context: Context, buildNumber: Int): File {
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.cacheDir
        return File(dir, "Arka-$buildNumber.apk")
    }

    private fun cleanupApkFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).delete() }
    }

    private fun savePendingUpdate(context: Context, update: ArkaUpdate, apkPath: String, sessionId: Int = -1) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putInt(KEY_PENDING_BUILD, update.buildNumber)
            putString(KEY_PENDING_VERSION, update.displayVersion)
            putBoolean(KEY_PENDING_PRERELEASE, update.isPrerelease)
            putString(KEY_PENDING_NOTES, update.releaseNotes)
            putString(KEY_PENDING_APK_URL, update.apkUrl)
            putString(KEY_PENDING_RELEASE_URL, update.releaseUrl)
            putString(KEY_PENDING_APK_PATH, apkPath)
            putLong(KEY_PENDING_EXPECTED_SIZE, update.expectedSizeBytes)
            putString(KEY_PENDING_SHA256, update.expectedSha256)
            if (sessionId > 0) putInt(KEY_PENDING_SESSION_ID, sessionId) else remove(KEY_PENDING_SESSION_ID)
        }
    }

    private fun loadPendingUpdate(context: Context): ArkaUpdate? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val build = prefs.getInt(KEY_PENDING_BUILD, -1)
        if (build <= 0) return null
        return ArkaUpdate(
            buildNumber = build,
            displayVersion = prefs.getString(KEY_PENDING_VERSION, null) ?: "Build $build",
            isPrerelease = prefs.getBoolean(KEY_PENDING_PRERELEASE, false),
            releaseNotes = ArkaUpdateLogic.normalizeReleaseNotes(prefs.getString(KEY_PENDING_NOTES, null)),
            apkUrl = prefs.getString(KEY_PENDING_APK_URL, null).orEmpty(),
            releaseUrl = prefs.getString(KEY_PENDING_RELEASE_URL, null).orEmpty(),
            expectedSizeBytes = prefs.getLong(KEY_PENDING_EXPECTED_SIZE, -1L),
            expectedSha256 = prefs.getString(KEY_PENDING_SHA256, null)
        )
    }

    private fun clearPendingPrefs(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            clear()
        }
    }
}

class ArkaUpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ArkaUpdateManager.ACTION_INSTALL_RESULT) return
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val statusMessage = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        val sessionId = intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1)
        val expectedBuild = intent.getIntExtra(ArkaUpdateManager.EXTRA_BUILD_NUMBER, -1)
        val displayVersion = intent.getStringExtra(ArkaUpdateManager.EXTRA_DISPLAY_VERSION).orEmpty()
        val apkPath = intent.getStringExtra(ArkaUpdateManager.EXTRA_APK_PATH)
        val confirmIntent = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)

        ArkaUpdateManager.onInstallerStatusReceived(
            context = context.applicationContext,
            status = status,
            statusMessage = statusMessage,
            confirmIntent = confirmIntent,
            sessionId = sessionId,
            expectedBuild = expectedBuild,
            displayVersion = displayVersion,
            apkPath = apkPath
        )
    }
}
