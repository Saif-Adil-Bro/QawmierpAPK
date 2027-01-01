package com.qawmierp.apk

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.qawmierp.apk.core.push.PushDeepLink
import com.qawmierp.apk.core.push.PushManager
import com.qawmierp.apk.core.storage.SessionManager
import com.qawmierp.apk.ui.navigation.AppNavGraph
import com.qawmierp.apk.ui.theme.QawmiErpTheme
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var sessionManager: SessionManager

    @Inject
    lateinit var pushManager: PushManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pushManager.ensureNotificationChannel()
        handlePushIntent(intent)
        setContent {
            val lang by sessionManager.languageFlow.collectAsStateWithLifecycle()
            val sessionExpired by sessionManager.sessionExpiredFlow.collectAsStateWithLifecycle()

            val localizedActivityContext = remember(lang) {
                val locale = Locale(lang)
                Locale.setDefault(locale)
                val config = Configuration(resources.configuration).apply { setLocale(locale) }
                val resContext = createConfigurationContext(config)
                object : ContextWrapper(this@MainActivity) {
                    override fun getResources(): Resources = resContext.resources
                }
            }

            CompositionLocalProvider(LocalContext provides localizedActivityContext) {
                QawmiErpTheme {
                    AppNavGraph(sessionExpired = sessionExpired, pushManager = pushManager, sessionManager = sessionManager)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handlePushIntent(intent)
    }

    /**
     * Batch B (FCM push): a notification tap lands here. Our own foreground
     * notifications use push_type/push_screen extras; system-tray taps carry
     * the FCM data payload's own keys (type/screen/route).
     */
    private fun handlePushIntent(intent: Intent?) {
        val extras = intent?.extras ?: return
        val type = extras.getString(PushDeepLink.EXTRA_TYPE) ?: extras.getString("type")
        val screen = extras.getString(PushDeepLink.EXTRA_SCREEN)
            ?: extras.getString("screen") ?: extras.getString("route")
        pushManager.setPendingDeepLink(type, screen)
    }
}
