package io.hackle.android.ui.notification

import io.hackle.android.internal.database.repository.NotificationHistoryRepository
import io.hackle.sdk.core.internal.log.Logger
import java.util.concurrent.Executor

internal interface NotificationDataReceiver {

    fun onNotificationDataReceived(data: NotificationData, clickData: NotificationClickData, timestamp: Long)
}

internal class DefaultNotificationDataReceiver(
    private val executor: Executor,
    private val repository: NotificationHistoryRepository,
) : NotificationDataReceiver {

    override fun onNotificationDataReceived(data: NotificationData, clickData: NotificationClickData, timestamp: Long) {
        saveInLocal(data, clickData, timestamp)
    }

    private fun saveInLocal(data: NotificationData, clickData: NotificationClickData, timestamp: Long) {
        executor.execute {
            try {
                repository.save(data, clickData, timestamp)
                log.debug { "Saved notification data: ${data.pushMessageId}[${timestamp}]" }
            } catch (e: Exception) {
                log.debug { "Notification data save error: $e" }
            }
        }
    }

    companion object {

        private val log = Logger<DefaultNotificationDataReceiver>()
    }
}