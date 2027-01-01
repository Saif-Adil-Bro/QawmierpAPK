package com.qawmierp.apk.core.push

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.qawmierp.apk.MainActivity
import com.qawmierp.apk.R
import com.qawmierp.apk.core.storage.SessionManager
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.util.Locale

/**
 * Batch B (FCM push): receives FCM messages.
 *
 * - Foreground (any payload) and background data-only messages land here and
 *   are shown by [showNotification].
 * - Background notification-payload messages are shown by the system tray;
 *   their data payload arrives as MainActivity intent extras on tap, which
 *   MainActivity forwards to PushManager as a deep link.
 */
class QawmiMessagingService : FirebaseMessagingService() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface PushEntryPoint {
        fun pushManager(): PushManager
        fun sessionManager(): SessionManager
    }

    private val entryPoint: PushEntryPoint
        get() = EntryPointAccessors.fromApplication(applicationContext, PushEntryPoint::class.java)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        runCatching { entryPoint.pushManager().onNewToken(token) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        runCatching { showNotification(message) }
    }

    private fun showNotification(message: RemoteMessage) {
        val pushManager = entryPoint.pushManager()
        pushManager.ensureNotificationChannel()

        val data = message.data
        val localized = localizedContext()
        val title = message.notification?.title
            ?: data["title"]
            ?: localized.getString(R.string.push_default_title)
        val body = message.notification?.body
            ?: data["body"]
            ?: data["message"]
            ?: localized.getString(R.string.push_default_body)
        val type = data["type"]
        val screen = data["screen"] ?: data["route"]

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(PushDeepLink.EXTRA_TYPE, type)
            putExtra(PushDeepLink.EXTRA_SCREEN, screen)
            // Keep the raw payload too, so MainActivity can also read a
            // system-tray tap (extras there use the payload's own keys).
            data.forEach { (key, value) -> putExtra(key, value) }
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            (type.hashCode() * 31 + screen.hashCode()),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, PushManager.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // Distinct id per message so notices don't overwrite each other.
        val id = (message.messageId?.hashCode() ?: System.currentTimeMillis().toInt())
        manager.notify(id, notification)
    }

    private fun localizedContext(): Context {
        val lang = runCatching { entryPoint.sessionManager().getLanguage() }.getOrDefault("bn")
        val config = Configuration(resources.configuration).apply { setLocale(Locale(lang)) }
        return createConfigurationContext(config)
    }
}
