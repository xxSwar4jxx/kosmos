package space.swar4j.kosmos

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import android.view.View
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.edit
import java.util.Locale

data class ArkaLanguageOption(
    val code: String,
    val nativeLabel: String
)

object ArkaLocaleManager {
    const val SETTINGS_PREFS = "arka_settings"
    const val KEY_LANGUAGE_PREFERENCE = "language_preference"
    const val DEFAULT_LANGUAGE = "en-GB"

    val supportedLanguages: List<ArkaLanguageOption> = listOf(
        ArkaLanguageOption("en-GB", "English (UK)"),
        ArkaLanguageOption("en-US", "English (US)"),
        ArkaLanguageOption("hi", "हिन्दी"),
        ArkaLanguageOption("bn", "বাংলা"),
        ArkaLanguageOption("ta", "தமிழ்"),
        ArkaLanguageOption("te", "తెలుగు"),
        ArkaLanguageOption("mr", "मराठी"),
        ArkaLanguageOption("gu", "ગુજરાતી"),
        ArkaLanguageOption("kn", "ಕನ್ನಡ"),
        ArkaLanguageOption("ml", "മലയാളം"),
        ArkaLanguageOption("pa", "ਪੰਜਾਬੀ"),
        ArkaLanguageOption("ur", "اردو"),
        ArkaLanguageOption("ar", "العربية"),
        ArkaLanguageOption("zh-CN", "中文 (简体)"),
        ArkaLanguageOption("ja", "日本語"),
        ArkaLanguageOption("ko", "한국어"),
        ArkaLanguageOption("es", "Español"),
        ArkaLanguageOption("fr", "Français"),
        ArkaLanguageOption("de", "Deutsch"),
        ArkaLanguageOption("it", "Italiano"),
        ArkaLanguageOption("pt", "Português"),
        ArkaLanguageOption("ru", "Русский"),
        ArkaLanguageOption("nl", "Nederlands"),
        ArkaLanguageOption("id", "Bahasa Indonesia"),
        ArkaLanguageOption("tr", "Türkçe"),
        ArkaLanguageOption("el", "Ελληνικά")
    )

    private val supportedCodes: Set<String> = supportedLanguages.map { it.code }.toSet()

    fun getSavedLanguage(context: Context): String {
        val prefs = context.getSharedPreferences(SETTINGS_PREFS, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LANGUAGE_PREFERENCE, "") ?: ""
    }

    fun getEffectiveLanguage(context: Context): String {
        val saved = getSavedLanguage(context)
        return resolveSupportedTag(saved)
    }

    fun resolveSupportedTag(tag: String?): String {
        if (tag.isNullOrBlank()) return DEFAULT_LANGUAGE
        return if (tag in supportedCodes) tag else DEFAULT_LANGUAGE
    }

    fun saveLanguage(context: Context, languageTag: String) {
        val resolved = resolveSupportedTag(languageTag)
        context.getSharedPreferences(SETTINGS_PREFS, Context.MODE_PRIVATE).edit {
            putString(KEY_LANGUAGE_PREFERENCE, resolved)
        }
        Locale.setDefault(toLocale(resolved))
    }

    fun toLocale(languageTag: String?): Locale {
        val resolved = resolveSupportedTag(languageTag)
        return Locale.forLanguageTag(resolved)
    }

    fun isRtl(languageTag: String?): Boolean {
        val locale = toLocale(languageTag)
        return View.LAYOUT_DIRECTION_RTL == android.text.TextUtils.getLayoutDirectionFromLocale(locale)
    }

    fun localizedConfiguration(baseConfig: Configuration, languageTag: String?): Configuration {
        val locale = toLocale(languageTag)
        Locale.setDefault(locale)
        return Configuration(baseConfig).apply {
            setLocale(locale)
            setLocales(LocaleList(locale))
            setLayoutDirection(locale)
        }
    }

    fun createLocalizedContext(base: Context, languageTag: String?): Context {
        val config = localizedConfiguration(base.resources.configuration, languageTag)
        return base.createConfigurationContext(config)
    }

    /**
     * Wraps an Activity or Service base context with the persisted Arka language.
     * Ensures cold launches, secondary Activities, notifications, and widgets start
     * in the selected locale immediately.
     */
    fun wrapContext(base: Context): Context {
        val saved = getSavedLanguage(base)
        if (saved.isBlank()) return base
        return createLocalizedContext(base, saved)
    }

    /**
     * Translates internal WallpaperMetadataStore category keys into localized display names.
     */
    fun localizedCategory(context: Context, categoryKey: String): String =
        localizedCategory(context.resources, categoryKey)

    fun localizedCategory(resources: Resources, categoryKey: String): String {
        val resId = categoryStringRes(categoryKey) ?: return categoryKey
        return resources.getString(resId)
    }

    fun categoryStringRes(categoryKey: String): Int? = when (categoryKey) {
        "Nature" -> R.string.category_nature
        "Space" -> R.string.category_space
        "Abstract" -> R.string.category_abstract
        "Minimal" -> R.string.category_minimal
        "Anime" -> R.string.category_anime
        "Unsorted" -> R.string.category_unsorted
        else -> null
    }

    /**
     * Translates PlaybackError category keys into localized display names.
     */
    fun localizedPlaybackError(context: Context, error: PlaybackError): Pair<String, String> =
        localizedPlaybackError(context.resources, error)

    fun localizedPlaybackError(resources: Resources, error: PlaybackError): Pair<String, String> {
        val categoryRes = when (error) {
            PlaybackError.NO_WALLPAPER_SELECTED -> R.string.err_cat_configuration
            PlaybackError.FILE_ACCESS_FAILED,
            PlaybackError.FILE_MISSING -> R.string.err_cat_storage
            PlaybackError.UNSUPPORTED_FILE_TYPE,
            PlaybackError.VIDEO_FORMAT_UNSUPPORTED,
            PlaybackError.GIF_UNSUPPORTED -> R.string.err_cat_format
            PlaybackError.VIDEO_PLAYER_INIT_FAILED,
            PlaybackError.VIDEO_PREPARE_FAILED,
            PlaybackError.VIDEO_PLAYBACK_FAILED -> R.string.err_cat_playback
            PlaybackError.VIDEO_TRANSCODE_FAILED,
            PlaybackError.GIF_DECODE_FAILED -> R.string.err_cat_decoding
            PlaybackError.VIDEO_START_TIMEOUT -> R.string.err_cat_timeout
            PlaybackError.GIF_DIMENSIONS_INVALID -> R.string.err_cat_validation
        }
        val msgRes = when (error) {
            PlaybackError.NO_WALLPAPER_SELECTED -> R.string.err_no_wallpaper_selected
            PlaybackError.FILE_ACCESS_FAILED -> R.string.err_file_access_failed
            PlaybackError.FILE_MISSING -> R.string.err_file_missing
            PlaybackError.UNSUPPORTED_FILE_TYPE -> R.string.err_unsupported_file_type
            PlaybackError.VIDEO_PLAYER_INIT_FAILED -> R.string.err_video_player_init_failed
            PlaybackError.VIDEO_PREPARE_FAILED -> R.string.err_video_prepare_failed
            PlaybackError.VIDEO_PLAYBACK_FAILED -> R.string.err_video_playback_failed
            PlaybackError.VIDEO_FORMAT_UNSUPPORTED -> R.string.err_video_format_unsupported
            PlaybackError.VIDEO_TRANSCODE_FAILED -> R.string.err_video_transcode_failed
            PlaybackError.VIDEO_START_TIMEOUT -> R.string.err_video_start_timeout
            PlaybackError.GIF_DECODE_FAILED -> R.string.err_gif_decode_failed
            PlaybackError.GIF_UNSUPPORTED -> R.string.err_gif_unsupported
            PlaybackError.GIF_DIMENSIONS_INVALID -> R.string.err_gif_dimensions_invalid
        }
        return resources.getString(categoryRes) to resources.getString(msgRes)
    }
}

/**
 * Provides a live localized [Context], [Resources], [Configuration], and [LayoutDirection]
 * to the entire Compose tree so switching languages immediately updates every string,
 * dialog, bottom sheet, navigation label, and RTL/LTR direction without losing state.
 */
@Composable
fun ArkaLocaleProvider(
    languageTag: String,
    content: @Composable () -> Unit
) {
    val baseContext = LocalContext.current
    val activityResultRegistryOwner = LocalActivityResultRegistryOwner.current
        ?: generateSequence(baseContext) { (it as? ContextWrapper)?.baseContext }
            .filterIsInstance<ActivityResultRegistryOwner>()
            .firstOrNull()
    val baseConfig = LocalConfiguration.current
    val effectiveTag = ArkaLocaleManager.resolveSupportedTag(languageTag)

    val localizedConfig = remember(effectiveTag, baseConfig) {
        ArkaLocaleManager.localizedConfiguration(baseConfig, effectiveTag)
    }
    val localizedContext = remember(effectiveTag, baseContext, localizedConfig) {
        baseContext.createConfigurationContext(localizedConfig)
    }
    val layoutDirection = remember(effectiveTag) {
        if (ArkaLocaleManager.isRtl(effectiveTag)) LayoutDirection.Rtl else LayoutDirection.Ltr
    }

    SideEffect {
        Locale.setDefault(ArkaLocaleManager.toLocale(effectiveTag))
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalResources provides localizedContext.resources,
        LocalConfiguration provides localizedConfig,
        LocalLayoutDirection provides layoutDirection
    ) {
        if (activityResultRegistryOwner != null) {
            CompositionLocalProvider(
                LocalActivityResultRegistryOwner provides activityResultRegistryOwner,
                content = content
            )
        } else {
            content()
        }
    }
}
