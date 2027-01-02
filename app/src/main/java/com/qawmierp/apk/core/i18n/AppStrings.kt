package com.qawmierp.apk.core.i18n

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * String-resource access for non-composable code (ViewModels, workers, label
 * helpers). Composables should prefer stringResource(), which follows the
 * localized context provided by MainActivity. This helper mirrors the same
 * in-app language choice so messages produced outside composition match the UI.
 */
object AppStrings {

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var languageTag: String = "bn"

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun setLanguage(tag: String) {
        languageTag = tag.ifBlank { "bn" }
    }

    fun get(resId: Int, vararg args: Any?): String {
        val context = checkNotNull(appContext) { "AppStrings.init() was not called" }
        val config = Configuration(context.resources.configuration).apply {
            setLocale(Locale(languageTag))
        }
        val localized = context.createConfigurationContext(config)
        if (args.isEmpty()) return localized.getString(resId)
        return try {
            localized.getString(resId, *args)
        } catch (e: java.util.IllegalFormatException) {
            // A placeholder/argument mismatch must never crash the app
            // (2027-01-02: face sync summary gained %5$s, one call site
            // still passed 4 args and the camera screen crashed).
            // StringFormatContractTest guards the call sites; this is the
            // last line of defence.
            localized.getString(resId)
        }
    }
}
