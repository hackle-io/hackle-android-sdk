package io.hackle.android.ui.notification

internal class NotificationClickData private constructor(
    val clickArea: NotificationClickArea,
    val clickAction: NotificationClickAction,
    val link: String?,
    val buttonType: String?,
) {

    val clickValue: String?
        get() = when (clickAction) {
            NotificationClickAction.APP_OPEN -> null
            NotificationClickAction.DEEP_LINK -> link
        }

    companion object {

        fun from(data: NotificationData, actionIndex: Int): NotificationClickData? {
            if (actionIndex < 0) {
                return NotificationClickData(
                    clickArea = NotificationClickArea.MESSAGE,
                    clickAction = data.clickAction,
                    link = data.link,
                    buttonType = null,
                )
            }
            val button = data.buttons.getOrNull(actionIndex) ?: return null
            return NotificationClickData(
                clickArea = NotificationClickArea.BUTTON,
                clickAction = button.clickAction,
                link = button.link,
                buttonType = button.type,
            )
        }
    }
}
