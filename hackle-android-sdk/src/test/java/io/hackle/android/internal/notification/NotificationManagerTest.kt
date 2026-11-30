package io.hackle.android.internal.notification

import io.hackle.android.internal.database.shared.NotificationHistoryEntity
import io.hackle.android.internal.user.UserManager
import io.hackle.android.support.Workspaces
import io.hackle.android.ui.notification.NotificationButton
import io.hackle.android.ui.notification.NotificationClickAction
import io.hackle.android.ui.notification.NotificationClickData
import io.hackle.android.ui.notification.NotificationData
import io.hackle.sdk.core.HackleCore
import io.hackle.sdk.core.workspace.WorkspaceFetcher
import io.mockk.*
import org.hamcrest.CoreMatchers.`is`
import org.hamcrest.MatcherAssert.assertThat
import org.junit.Before
import org.junit.Test
import java.util.concurrent.Executor

class NotificationManagerTest {

    private lateinit var core: HackleCore
    private lateinit var userManager: UserManager
    private lateinit var executor: Executor
    private lateinit var workspaceFetcher: WorkspaceFetcher

    private val repository = MockNotificationHistoryRepository()

    private lateinit var manager: NotificationManager

    @Before
    fun setup() {
        core = mockk(relaxed = true)
        userManager = mockk()
        every { userManager.currentUser } returns mockk()
        every { userManager.hackleUser(any(), any()) } returns mockk()
        executor = mockk()
        every { executor.execute(any()) } answers { firstArg<Runnable>().run() }
        workspaceFetcher = mockk()
        every { workspaceFetcher.metadata() } returns Workspaces.configMetadata(id = 111, environmentId = 222)

        manager = NotificationManager(
            core = core,
            coreExecutor = executor,
            workspaceFetcher = workspaceFetcher,
            userManager = userManager,
            repository = repository,
        )
    }

    @Test
    fun `track push click event when notification data received`() {
        val data = NotificationData(
            "hackle",
            "abcd1234",
            111L,
            222L,
            1111L,
            2222L,
            3333L,
            4444L,
            true,
            "#FF00FF",
            "foo",
            "bar",
            "https://foo.bar/image",
            "https://foo.foo",
            NotificationClickAction.APP_OPEN,
            "foo://bar",
            1L,
            2L,
            3L,
            "JOURNEY",
            debug = true
        )
        val timestamp = System.currentTimeMillis()
        manager.onNotificationDataReceived(data, requireNotNull(NotificationClickData.from(data, -1)), timestamp)

        verify(exactly = 1) {
            core.track(
                withArg { assertThat(it.key, `is`("\$push_click")) },
                any(), timestamp
            )
        }
    }

    @Test
    fun `does not propagate non-Exception throwable raised while handling notification`() {
        // given - track raises an Error (Throwable, not Exception)
        every { core.track(any(), any(), any()) } answers { throw AssertionError("boom") }

        val data = NotificationData(
            "hackle",
            "abcd1234",
            111L,
            222L,
            1111L,
            2222L,
            3333L,
            4444L,
            true,
            "#FF00FF",
            "foo",
            "bar",
            "https://foo.bar/image",
            "https://foo.foo",
            NotificationClickAction.APP_OPEN,
            "foo://bar",
            1L,
            2L,
            3L,
            "JOURNEY",
            debug = true
        )

        // when - must not propagate to the (main-thread) caller
        manager.onNotificationDataReceived(data, requireNotNull(NotificationClickData.from(data, -1)), 1L)

        // then - the throwable came from the handling path and was swallowed
        verify(exactly = 1) { core.track(any(), any(), any()) }
    }

    @Test
    fun `save notification data if environment is not same`() {
        val timestamp = System.currentTimeMillis()
        val correctData = NotificationData(
            "hackle",
            "0",
            111L,
            222L,
            1111L,
            2222L,
            3333L,
            4444L,
            true,
            "#FF00FF",
            "foo",
            "bar",
            "https://foo.bar/image",
            "https://foo.foo",
            NotificationClickAction.APP_OPEN,
            "foo://bar",
            1L,
            2L,
            3L,
            "PUSH_MESSAGE",
            debug = true
        )
        manager.onNotificationDataReceived(correctData, requireNotNull(NotificationClickData.from(correctData, -1)), timestamp)

        val diffWorkspaceData = NotificationData(
            "hackle",
            "1",
            333L,
            222L,
            1111L,
            2222L,
            3333L,
            4444L,
            true,
            "#FF00FF",
            "foo",
            "bar",
            "https://foo.bar/image",
            "https://foo.foo",
            NotificationClickAction.APP_OPEN,
            "foo://bar",
            2L,
            3L,
            4L,
            "PUSH_MESSAGE",
            debug = true
        )
        manager.onNotificationDataReceived(diffWorkspaceData, requireNotNull(NotificationClickData.from(diffWorkspaceData, -1)), 2L)

        val diffEnvironmentData = NotificationData(
            "hackle",
            "2",
            111L,
            333L,
            1111L,
            2222L,
            3333L,
            4444L,
            true,
            "#FF00FF",
            "foo",
            "bar",
            "https://foo.bar/image",
            "https://foo.foo",
            NotificationClickAction.APP_OPEN,
            "foo://bar",
            3L,
            4L,
            5L,
            "PUSH_MESSAGE",
            debug = true
        )
        manager.onNotificationDataReceived(diffEnvironmentData, requireNotNull(NotificationClickData.from(diffEnvironmentData, -1)), 3L)

        val bothDiffData = NotificationData(
            "hackle",
            "4",
            333L,
            333L,
            1111L,
            2222L,
            3333L,
            4444L,
            true,
            "#FF00FF",
            "foo",
            "bar",
            "https://foo.bar/image",
            "https://foo.foo",
            NotificationClickAction.APP_OPEN,
            "foo://bar",
            4L,
            5L,
            6L,
            "PUSH_MESSAGE",
            debug = true
        )
        manager.onNotificationDataReceived(bothDiffData, requireNotNull(NotificationClickData.from(bothDiffData, -1)), 4L)

        verify(exactly = 1) {
            core.track(
                withArg {
                    assertThat(it.key, `is`("\$push_click"))
                    assertThat(it.properties["push_message_id"], `is`(1111L))
                    assertThat(it.properties["push_message_key"], `is`(2222L))
                    assertThat(it.properties["push_message_execution_id"], `is`(3333L))
                    assertThat(it.properties["push_message_delivery_id"], `is`(4444L))
                    assertThat(it.properties["journey_id"], `is`(1L))
                    assertThat(it.properties["journey_key"], `is`(2L))
                    assertThat(it.properties["journey_node_id"], `is`(3L))
                    assertThat(it.properties["campaign_type"], `is`("PUSH_MESSAGE"))
                    assertThat(it.properties["debug"], `is`(true))
                }, any(), timestamp
            )
        }
        assertThat(repository.count(111L, 222L), `is`(0))
        assertThat(repository.count(333L, 222L), `is`(1))
        assertThat(repository.count(111L, 333L), `is`(1))
        assertThat(repository.count(333L, 333L), `is`(1))
    }

    @Test
    fun `save notification data if workspace fetcher returns null`() {
        every { workspaceFetcher.metadata() } returns null

        val data = NotificationData(
            "hackle",
            "abcd1234",
            111L,
            222L,
            1111L,
            2222L,
            3333L,
            4444L,
            true,
            "#FF00FF",
            "foo",
            "bar",
            "https://foo.bar/image",
            "https://foo.foo",
            NotificationClickAction.APP_OPEN,
            "foo://bar",
            null,
            null,
            null,
            null,
            debug = true
        )
        manager.onNotificationDataReceived(data, requireNotNull(NotificationClickData.from(data, -1)), 1L)

        verify { core wasNot called }
        assertThat(repository.count(111L, 222L), `is`(1))
    }

    @Test
    fun `flush data until empty`() {
        val notifications = listOf(
            NotificationHistoryEntity(0, 111L, 222L, 1111L, 2222L, 3333L, 4444L, 1L, 2L, 3L, "JOURNEY", timestamp = 1L, debug = true),
            NotificationHistoryEntity(1, 111L, 222L, 2222L, 3333L, 4444L, 5555L, 2L, 3L, 4L, "PUSH_MESSAGE", timestamp = 2L, debug = false),
            NotificationHistoryEntity(2, 111L, 222L, 3333L, 4444L, 5555L, 6666L, 3L, 4L, 5L, "JOURNEY", timestamp = 3L, debug = true),
        )
        repository.putAll(notifications)

        manager.flush()

        verifySequence {
            core.track(withArg {
                assertThat(it.key, `is`("\$push_click"))
                assertThat(it.properties["push_message_id"], `is`(1111L))
                assertThat(it.properties["push_message_key"], `is`(2222L))
                assertThat(it.properties["push_message_execution_id"], `is`(3333L))
                assertThat(it.properties["push_message_delivery_id"], `is`(4444L))
                assertThat(it.properties["journey_id"], `is`(1L))
                assertThat(it.properties["journey_key"], `is`(2L))
                assertThat(it.properties["journey_node_id"], `is`(3L))
                assertThat(it.properties["campaign_type"], `is`("JOURNEY"))
                assertThat(it.properties["debug"], `is`(true))
            }, any(), 1L)
            core.track(withArg {
                assertThat(it.key, `is`("\$push_click"))
                assertThat(it.properties["push_message_id"], `is`(2222L))
                assertThat(it.properties["push_message_key"], `is`(3333L))
                assertThat(it.properties["push_message_execution_id"], `is`(4444L))
                assertThat(it.properties["push_message_delivery_id"], `is`(5555L))
                assertThat(it.properties["journey_id"], `is`(2L))
                assertThat(it.properties["journey_key"], `is`(3L))
                assertThat(it.properties["journey_node_id"], `is`(4L))
                assertThat(it.properties["campaign_type"], `is`("PUSH_MESSAGE"))
                assertThat(it.properties["debug"], `is`(false))
            }, any(), 2L)
            core.track(withArg {
                assertThat(it.key, `is`("\$push_click"))
                assertThat(it.properties["push_message_id"], `is`(3333L))
                assertThat(it.properties["push_message_key"], `is`(4444L))
                assertThat(it.properties["push_message_execution_id"], `is`(5555L))
                assertThat(it.properties["push_message_delivery_id"], `is`(6666L))
                assertThat(it.properties["journey_id"], `is`(3L))
                assertThat(it.properties["journey_key"], `is`(4L))
                assertThat(it.properties["journey_node_id"], `is`(5L))
                assertThat(it.properties["campaign_type"], `is`("JOURNEY"))
                assertThat(it.properties["debug"], `is`(true))
            }, any(), 3L)
        }
        assertThat(repository.count(111L, 222L), `is`(0))
    }

    @Test
    fun `flush only same environment data`() {
        val notifications = listOf(
            NotificationHistoryEntity(0, 111L, 222L, 1L, 1L, 1L, 1L, null, null, null, null, timestamp = 1L, debug = true),
            NotificationHistoryEntity(1, 111L, 111L, 2L, 2L, 2L, 2L, null, null, null, null, timestamp = 2L, debug = false),
            NotificationHistoryEntity(2, 111L, 222L, 3L, 3L, 3L, 3L, null, null, null, null, timestamp = 3L, debug = true),
            NotificationHistoryEntity(3, 222L, 111L, 4L, 4L, 4L, 4L, null, null, null, null, timestamp = 4L, debug = false),
            NotificationHistoryEntity(4, 222L, 222L, 5L, 5L, 5L, 5L, null, null, null, null, timestamp = 5L, debug = true),
        )
        repository.putAll(notifications)

        manager.flush()

        verifySequence {
            core.track(withArg { assertThat(it.key, `is`("\$push_click")) }, any(), 1L)
            core.track(withArg { assertThat(it.key, `is`("\$push_click")) }, any(), 3L)
        }
        assertThat(repository.count(111L, 222L), `is`(0))
        assertThat(repository.count(111L, 111L), `is`(1))
        assertThat(repository.count(222L, 111L), `is`(1))
        assertThat(repository.count(222L, 222L), `is`(1))
    }

    @Test
    fun `do not flush any data if workspace returns null`() {
        val notifications = listOf(
            NotificationHistoryEntity(0, 111L, 222L, 1L, 1L, 1L, 1L, 1L, 2L, 3L, "JOURNEY", timestamp = 1L, debug = true),
            NotificationHistoryEntity(1, 111L, 111L, 2L, 2L, 2L, 2L, 1L, 2L, 3L, "JOURNEY", timestamp = 2L, debug = false),
            NotificationHistoryEntity(2, 111L, 222L, 3L, 3L, 3L, 3L, 1L, 2L, 3L, "JOURNEY", timestamp = 3L, debug = true),
            NotificationHistoryEntity(3, 222L, 222L, 4L, 4L, 4L, 4L, 1L, 2L, 3L, "JOURNEY", timestamp = 4L, debug = false),
            NotificationHistoryEntity(4, 222L, 222L, 5L, 5L, 5L, 5L, 1L, 2L, 3L, "JOURNEY", timestamp = 5L, debug = true),
        )
        repository.putAll(notifications)
        every { workspaceFetcher.metadata() } returns null

        verify { core wasNot called }
        assertThat(repository.count(111L, 111L), `is`(1))
        assertThat(repository.count(111L, 222L), `is`(2))
        assertThat(repository.count(222L, 222L), `is`(2))
    }

    @Test
    fun `track push click event with message app open click`() {
        val data = clickNotificationData(clickAction = NotificationClickAction.APP_OPEN)

        manager.onNotificationDataReceived(data, requireNotNull(NotificationClickData.from(data, -1)), 1L)

        verify(exactly = 1) {
            core.track(withArg {
                assertThat(it.key, `is`("\$push_click"))
                assertThat(it.properties["push_message_id"], `is`(1111L))
                assertThat(it.properties["push_message_key"], `is`(2222L))
                assertThat(it.properties["push_message_execution_id"], `is`(3333L))
                assertThat(it.properties["push_message_delivery_id"], `is`(4444L))
                assertThat(it.properties["journey_id"], `is`(5555L))
                assertThat(it.properties["journey_key"], `is`(6666L))
                assertThat(it.properties["journey_node_id"], `is`(7777L))
                assertThat(it.properties["campaign_type"], `is`("JOURNEY"))
                assertThat(it.properties["debug"], `is`(true))
                assertThat(it.properties["push_message_click_area"], `is`("MESSAGE"))
                assertThat(it.properties["push_message_click_action"], `is`("APP_OPEN"))
                assertThat(it.properties.containsKey("push_message_click_value"), `is`(false))
                assertThat(it.properties.containsKey("push_message_button_type"), `is`(false))
            }, any(), 1L)
        }
    }

    @Test
    fun `track push click event with message deep link click`() {
        val data = clickNotificationData(clickAction = NotificationClickAction.DEEP_LINK)

        manager.onNotificationDataReceived(data, requireNotNull(NotificationClickData.from(data, -1)), 1L)

        verify(exactly = 1) {
            core.track(withArg {
                assertThat(it.properties["push_message_click_area"], `is`("MESSAGE"))
                assertThat(it.properties["push_message_click_action"], `is`("DEEP_LINK"))
                assertThat(it.properties["push_message_click_value"], `is`("foo://bar"))
                assertThat(it.properties.containsKey("push_message_button_type"), `is`(false))
            }, any(), 1L)
        }
    }

    @Test
    fun `track push click event with deep link button click`() {
        val data = clickNotificationData(clickAction = NotificationClickAction.APP_OPEN)

        manager.onNotificationDataReceived(data, requireNotNull(NotificationClickData.from(data, 0)), 1L)

        verify(exactly = 1) {
            core.track(withArg {
                assertThat(it.properties["push_message_id"], `is`(1111L))
                assertThat(it.properties["push_message_click_area"], `is`("BUTTON"))
                assertThat(it.properties["push_message_click_action"], `is`("DEEP_LINK"))
                assertThat(it.properties["push_message_click_value"], `is`("https://example.com"))
                assertThat(it.properties["push_message_button_type"], `is`("PRIMARY"))
            }, any(), 1L)
        }
    }

    @Test
    fun `track push click event with app open button click`() {
        val data = clickNotificationData(clickAction = NotificationClickAction.DEEP_LINK)

        manager.onNotificationDataReceived(data, requireNotNull(NotificationClickData.from(data, 1)), 1L)

        verify(exactly = 1) {
            core.track(withArg {
                assertThat(it.properties["push_message_click_area"], `is`("BUTTON"))
                assertThat(it.properties["push_message_click_action"], `is`("APP_OPEN"))
                assertThat(it.properties.containsKey("push_message_click_value"), `is`(false))
                assertThat(it.properties.containsKey("push_message_button_type"), `is`(false))
            }, any(), 1L)
        }
    }

    @Test
    fun `flush push click event with click properties`() {
        repository.putAll(
            listOf(
                NotificationHistoryEntity(
                    historyId = 0,
                    workspaceId = 111L,
                    environmentId = 222L,
                    pushMessageId = 1111L,
                    pushMessageKey = 2222L,
                    pushMessageExecutionId = 3333L,
                    pushMessageDeliveryId = 4444L,
                    journeyId = 5555L,
                    journeyKey = 6666L,
                    journeyNodeId = 7777L,
                    campaignType = "JOURNEY",
                    clickArea = "BUTTON",
                    clickAction = "DEEP_LINK",
                    clickValue = "https://example.com",
                    buttonType = "PRIMARY",
                    timestamp = 1L,
                    debug = true,
                )
            )
        )

        manager.flush()

        verify(exactly = 1) {
            core.track(withArg {
                assertThat(it.key, `is`("\$push_click"))
                assertThat(it.properties["push_message_id"], `is`(1111L))
                assertThat(it.properties["journey_id"], `is`(5555L))
                assertThat(it.properties["campaign_type"], `is`("JOURNEY"))
                assertThat(it.properties["push_message_click_area"], `is`("BUTTON"))
                assertThat(it.properties["push_message_click_action"], `is`("DEEP_LINK"))
                assertThat(it.properties["push_message_click_value"], `is`("https://example.com"))
                assertThat(it.properties["push_message_button_type"], `is`("PRIMARY"))
                assertThat(it.properties["debug"], `is`(true))
            }, any(), 1L)
        }
    }

    private fun clickNotificationData(clickAction: NotificationClickAction) = NotificationData(
        channelId = "hackle",
        messageId = "abcd1234",
        workspaceId = 111L,
        environmentId = 222L,
        pushMessageId = 1111L,
        pushMessageKey = 2222L,
        pushMessageExecutionId = 3333L,
        pushMessageDeliveryId = 4444L,
        showForeground = true,
        iconColorFilter = "#FF00FF",
        title = "foo",
        body = "bar",
        thumbnailImageUrl = null,
        largeImageUrl = null,
        clickAction = clickAction,
        link = "foo://bar",
        journeyId = 5555L,
        journeyKey = 6666L,
        journeyNodeId = 7777L,
        campaignType = "JOURNEY",
        buttons = listOf(
            NotificationButton("Open", NotificationClickAction.DEEP_LINK, "https://example.com", "PRIMARY"),
            NotificationButton("Later", NotificationClickAction.APP_OPEN, "https://later.com", null),
        ),
        debug = true
    )
}
