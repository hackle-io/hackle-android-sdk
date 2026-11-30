package io.hackle.android.ui.notification

import android.app.Activity
import android.net.Uri
import android.os.Bundle
import androidx.core.app.NotificationManagerCompat
import io.hackle.android.HackleApp
import io.hackle.android.HackleUrlChannel
import io.hackle.android.internal.platform.ManifestMetadata
import io.hackle.android.ui.core.LinkOpener
import io.hackle.sdk.core.internal.log.Logger

internal class NotificationTrampolineActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        log.debug { "Notification trampoline activity open." }

        val notificationExtras = intent?.extras
        if (notificationExtras == null) {
            log.debug { "Notification trampoline activity received nothing." }
            finish()
            return
        }

        val actionIndex = intent.getIntExtra(Constants.KEY_ACTION_INDEX, -1)
        val notificationData = NotificationData.from(intent)
        val clickData = notificationData?.let { NotificationClickData.from(it, actionIndex) }
        if (notificationData == null || clickData == null) {
            log.debug { "Notification data parse error." }
            finish()
            return
        }

        if (actionIndex >= 0) {
            NotificationManagerCompat.from(this).cancel(Constants.NOTIFICATION_TAG, notificationData.notificationId)
        }
        NotificationHandler.getInstance(this).handleNotificationData(notificationData, clickData)
        val link = if (actionIndex >= 0) {
            clickData.link?.let(Uri::parse)
        } else {
            intent.data
        }
        trampoline(link, notificationExtras, clickData)
        finish()
    }

    private fun trampoline(uri: Uri?, extras: Bundle, clickData: NotificationClickData) {
        log.debug { "Notification click action: ${clickData.clickAction}" }

        when (clickData.clickAction) {
            NotificationClickAction.APP_OPEN -> {
                LinkOpener.startLauncherActivity(this, extras)
            }
            NotificationClickAction.DEEP_LINK -> {
                if (uri == null) {
                    log.debug { "Landing url is empty." }
                    LinkOpener.startLauncherActivity(this, extras)
                } else {
                    dispatchLink(uri, extras)
                }
            }
        }
    }

    /**
     * The trampoline runs in the app process, so Application.onCreate has already completed.
     * The instance is missing only when the app initializes HackleApp later (e.g. in an Activity).
     */
    private fun dispatchLink(uri: Uri, extras: Bundle) {
        val app = HackleApp.currentInstance()
        if (app == null) {
            if (ManifestMetadata.boolean(this, DEFER_PUSH_LINK_KEY)) {
                log.debug { "HackleApp is not initialized. Pending landing url until initialized" }
                PendingNotificationLinkStorage.store(PendingNotificationLink(uri, extras))
                LinkOpener.startLauncherActivity(this, extras)
            } else {
                LinkOpener.openLink(this, uri, extras)
            }
            return
        }
        app.urlDispatcher.open(this, uri, HackleUrlChannel.PUSH, extras)
    }

    companion object {
        private const val DEFER_PUSH_LINK_KEY = "io.hackle.android.defer_push_link_until_initialized"
        private val log = Logger<NotificationTrampolineActivity>()
    }
}
