package io.hackle.android.ui.notification

import org.hamcrest.CoreMatchers.`is`
import org.hamcrest.CoreMatchers.nullValue
import org.hamcrest.MatcherAssert.assertThat
import org.junit.Test

class NotificationClickDataTest {

    @Test
    fun `button click uses clicked button values`() {
        val data = notificationData()

        val clickData = requireNotNull(NotificationClickData.from(data, 0))

        assertThat(clickData.clickArea, `is`(NotificationClickArea.BUTTON))
        assertThat(clickData.clickAction, `is`(NotificationClickAction.DEEP_LINK))
        assertThat(clickData.link, `is`("https://example.com"))
        assertThat(clickData.buttonType, `is`("PRIMARY"))
        assertThat(clickData.clickValue, `is`("https://example.com"))
    }

    @Test
    fun `app open button click has no click value`() {
        val data = notificationData()

        val clickData = requireNotNull(NotificationClickData.from(data, 1))

        assertThat(clickData.clickArea, `is`(NotificationClickArea.BUTTON))
        assertThat(clickData.clickAction, `is`(NotificationClickAction.APP_OPEN))
        assertThat(clickData.link, `is`("https://later.com"))
        assertThat(clickData.buttonType, `is`(nullValue()))
        assertThat(clickData.clickValue, `is`(nullValue()))
    }

    @Test
    fun `message click uses message values`() {
        val data = notificationData(clickAction = NotificationClickAction.DEEP_LINK)

        val clickData = requireNotNull(NotificationClickData.from(data, -1))

        assertThat(clickData.clickArea, `is`(NotificationClickArea.MESSAGE))
        assertThat(clickData.clickAction, `is`(NotificationClickAction.DEEP_LINK))
        assertThat(clickData.link, `is`("foo://bar"))
        assertThat(clickData.buttonType, `is`(nullValue()))
        assertThat(clickData.clickValue, `is`("foo://bar"))
    }

    @Test
    fun `app open message click has no click value`() {
        val data = notificationData(clickAction = NotificationClickAction.APP_OPEN)

        val clickData = requireNotNull(NotificationClickData.from(data, -1))

        assertThat(clickData.clickArea, `is`(NotificationClickArea.MESSAGE))
        assertThat(clickData.clickAction, `is`(NotificationClickAction.APP_OPEN))
        assertThat(clickData.link, `is`("foo://bar"))
        assertThat(clickData.clickValue, `is`(nullValue()))
    }

    @Test
    fun `returns null when action index has no button`() {
        val data = notificationData()

        assertThat(NotificationClickData.from(data, 8), `is`(nullValue()))
    }

    private fun notificationData(
        clickAction: NotificationClickAction = NotificationClickAction.APP_OPEN,
    ) = NotificationData(
        channelId = "hackle_default_channel",
        messageId = "abcd1234",
        workspaceId = 123L,
        environmentId = 456L,
        pushMessageId = 1111L,
        pushMessageKey = 2222L,
        pushMessageExecutionId = 3333L,
        pushMessageDeliveryId = 4444L,
        showForeground = true,
        iconColorFilter = null,
        title = "foo",
        body = "bar",
        thumbnailImageUrl = null,
        largeImageUrl = null,
        clickAction = clickAction,
        link = "foo://bar",
        journeyId = null,
        journeyKey = null,
        journeyNodeId = null,
        campaignType = "PUSH_MESSAGE",
        buttons = listOf(
            NotificationButton("Open", NotificationClickAction.DEEP_LINK, "https://example.com", "PRIMARY"),
            NotificationButton("Later", NotificationClickAction.APP_OPEN, "https://later.com", null),
        ),
        debug = false
    )
}
