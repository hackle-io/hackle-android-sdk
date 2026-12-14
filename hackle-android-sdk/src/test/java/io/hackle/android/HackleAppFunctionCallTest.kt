package io.hackle.android

import android.content.Intent
import android.webkit.WebView
import io.hackle.android.internal.HackleAppCore
import io.hackle.android.internal.model.Sdk
import io.hackle.android.support.attachFunctionCallRegistry
import io.hackle.android.support.functionCallCount
import io.hackle.android.ui.inappmessage.InAppMessageUi
import io.hackle.android.ui.notification.NotificationHandler
import io.hackle.sdk.common.Event
import io.hackle.sdk.common.PropertyOperations
import io.hackle.sdk.common.Screen
import io.hackle.sdk.common.User
import io.hackle.sdk.common.Variation
import io.hackle.sdk.common.decision.Decision
import io.hackle.sdk.common.decision.DecisionReason
import io.hackle.sdk.common.decision.FeatureFlagDecision
import io.hackle.sdk.common.subscription.HackleSubscriptionOperations
import io.hackle.sdk.core.internal.metrics.cumulative.CumulativeMetricRegistry
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import org.junit.After
import org.junit.Before
import org.junit.Test
import strikt.api.expectThat
import strikt.assertions.isEqualTo

class HackleAppFunctionCallTest {

    private lateinit var registry: CumulativeMetricRegistry
    private lateinit var sut: HackleApp

    @Before
    fun before() {
        val core = mockk<HackleAppCore>(relaxed = true)
        every { core.variationDetail(any(), any()) } returns Decision.of(Variation.A, DecisionReason.DEFAULT_RULE)
        every { core.featureFlagDetail(any(), any()) } returns FeatureFlagDecision.on(DecisionReason.DEFAULT_RULE)

        mockkObject(InAppMessageUi.Companion)
        every { InAppMessageUi.instance } returns mockk(relaxed = true)

        sut = HackleApp(core, Sdk.of("", HackleConfig.DEFAULT), HackleConfig.DEFAULT, mockk(), mockk(relaxed = true))
        registry = attachFunctionCallRegistry()
    }

    @After
    fun after() {
        unmockkAll()
    }

    private fun count(function: String, async: String = "false", deprecated: String = "false"): Long {
        return registry.functionCallCount("HackleApp", function, async = async, deprecated = deprecated)
    }

    @Test
    fun `deviceId`() {
        sut.deviceId
        expectThat(count("deviceId")).isEqualTo(1)
    }

    @Test
    fun `sessionId`() {
        sut.sessionId
        expectThat(count("sessionId")).isEqualTo(1)
    }

    @Test
    fun `user`() {
        sut.user
        expectThat(count("user")).isEqualTo(1)
    }

    @Test
    fun `displayedInAppMessageView`() {
        sut.displayedInAppMessageView
        expectThat(count("displayedInAppMessageView")).isEqualTo(1)
    }

    @Test
    fun `isOptOutTracking`() {
        sut.isOptOutTracking
        expectThat(count("isOptOutTracking")).isEqualTo(1)
    }

    @Test
    fun `showUserExplorer`() {
        sut.showUserExplorer()
        expectThat(count("showUserExplorer()")).isEqualTo(1)
    }

    @Test
    fun `hideUserExplorer`() {
        sut.hideUserExplorer()
        expectThat(count("hideUserExplorer()")).isEqualTo(1)
    }

    @Test
    fun `setDelegate`() {
        sut.setDelegate(null)
        expectThat(count("setDelegate(delegate)")).isEqualTo(1)
    }

    @Test
    fun `setUser`() {
        sut.setUser(User.of("id"))
        sut.setUser(User.of("id")) {}
        expectThat(count("setUser(user)", async = "true")).isEqualTo(2)
        expectThat(count("setUser(user)")).isEqualTo(0)
    }

    @Test
    fun `setUserId`() {
        sut.setUserId("id")
        expectThat(count("setUserId(userId)", async = "true")).isEqualTo(1)
    }

    @Test
    fun `setDeviceId`() {
        sut.setDeviceId("id")
        expectThat(count("setDeviceId(deviceId)", async = "true")).isEqualTo(1)
    }

    @Test
    fun `updateUserProperties`() {
        sut.updateUserProperties(PropertyOperations.builder().set("k", "v").build())
        expectThat(count("updateUserProperties(operations)", async = "true")).isEqualTo(1)
    }

    @Test
    fun `updatePushSubscriptions`() {
        sut.updatePushSubscriptions(HackleSubscriptionOperations.builder().build())
        expectThat(count("updatePushSubscriptions(operations)")).isEqualTo(1)
    }

    @Test
    fun `updateSmsSubscriptions`() {
        sut.updateSmsSubscriptions(HackleSubscriptionOperations.builder().build())
        expectThat(count("updateSmsSubscriptions(operations)")).isEqualTo(1)
    }

    @Test
    fun `updateKakaoSubscriptions`() {
        sut.updateKakaoSubscriptions(HackleSubscriptionOperations.builder().build())
        expectThat(count("updateKakaoSubscriptions(operations)")).isEqualTo(1)
    }

    @Test
    fun `resetUser`() {
        sut.resetUser()
        expectThat(count("resetUser()", async = "true")).isEqualTo(1)
    }

    @Test
    fun `setPhoneNumber`() {
        sut.setPhoneNumber("010")
        expectThat(count("setPhoneNumber(phoneNumber)", async = "true")).isEqualTo(1)
    }

    @Test
    fun `unsetPhoneNumber`() {
        sut.unsetPhoneNumber()
        expectThat(count("unsetPhoneNumber()", async = "true")).isEqualTo(1)
    }

    @Test
    fun `variation`() {
        sut.variation(1)
        expectThat(count("variation(experimentKey)")).isEqualTo(1)
        expectThat(count("variationDetail(experimentKey)")).isEqualTo(0)
    }

    @Test
    fun `variationDetail`() {
        sut.variationDetail(1)
        expectThat(count("variationDetail(experimentKey)")).isEqualTo(1)
    }

    @Test
    fun `allVariationDetails`() {
        sut.allVariationDetails()
        expectThat(count("allVariationDetails()")).isEqualTo(1)
    }

    @Test
    fun `isFeatureOn`() {
        sut.isFeatureOn(1)
        expectThat(count("isFeatureOn(featureKey)")).isEqualTo(1)
        expectThat(count("featureFlagDetail(featureKey)")).isEqualTo(0)
    }

    @Test
    fun `featureFlagDetail`() {
        sut.featureFlagDetail(1)
        expectThat(count("featureFlagDetail(featureKey)")).isEqualTo(1)
    }

    @Test
    fun `track eventKey`() {
        sut.track("e")
        expectThat(count("track(eventKey)")).isEqualTo(1)
        expectThat(count("track(event)")).isEqualTo(0)
    }

    @Test
    fun `track event`() {
        sut.track(Event.of("e"))
        expectThat(count("track(event)")).isEqualTo(1)
    }

    @Test
    fun `setWebViewBridge`() {
        sut.setWebViewBridge(mockk<WebView>(relaxed = true))
        expectThat(count("setWebViewBridge(webView,webViewConfig)")).isEqualTo(1)
    }

    @Test
    fun `setInAppMessageListener`() {
        sut.setInAppMessageListener(null)
        expectThat(count("setInAppMessageListener(listener)")).isEqualTo(1)
    }

    @Test
    fun `setBackButtonDismissesInAppMessageView`() {
        sut.setBackButtonDismissesInAppMessageView(true)
        expectThat(count("setBackButtonDismissesInAppMessageView(isDismisses)")).isEqualTo(1)
    }

    @Test
    fun `fetch`() {
        sut.fetch()
        expectThat(count("fetch()", async = "true")).isEqualTo(1)
    }

    @Test
    fun `setCurrentScreen`() {
        sut.setCurrentScreen(Screen.builder("s", "c").build())
        expectThat(count("setCurrentScreen(screen)")).isEqualTo(1)
    }

    @Test
    fun `setOptOutTracking`() {
        sut.setOptOutTracking(true)
        expectThat(count("setOptOutTracking(optOut)")).isEqualTo(1)
    }

    @Test
    fun `close`() {
        sut.close()
        expectThat(count("close()")).isEqualTo(1)
    }

    @Test
    fun `remoteConfig and invocator are not recorded`() {
        sut.remoteConfig()
        sut.invocator()
        expectThat(count("remoteConfig()")).isEqualTo(0)
        expectThat(count("invocator()")).isEqualTo(0)
    }

    @Test
    @Suppress("DEPRECATION")
    fun `deprecated variation with defaultVariation`() {
        sut.variation(1, Variation.A)
        expectThat(count("variation(experimentKey,defaultVariation)", deprecated = "true")).isEqualTo(1)
        expectThat(count("variation(experimentKey)")).isEqualTo(0)
        expectThat(count("variationDetail(experimentKey)")).isEqualTo(0)
    }

    @Test
    @Suppress("DEPRECATION")
    fun `deprecated variationDetail with defaultVariation`() {
        sut.variationDetail(1, Variation.A)
        expectThat(count("variationDetail(experimentKey,defaultVariation)", deprecated = "true")).isEqualTo(1)
        expectThat(count("variationDetail(experimentKey)")).isEqualTo(0)
    }

    @Test
    @Suppress("DEPRECATION")
    fun `deprecated setUserProperty`() {
        sut.setUserProperty("k", "v")
        expectThat(count("setUserProperty(key,value)", async = "true", deprecated = "true")).isEqualTo(1)
        expectThat(count("updateUserProperties(operations)", async = "true")).isEqualTo(0)
    }

    @Test
    fun `isHacklePushMessage`() {
        mockkObject(NotificationHandler.Companion)
        every { NotificationHandler.isHackleIntent(any()) } returns true

        HackleApp.isHacklePushMessage(mockk<Intent>())

        expectThat(count("isHacklePushMessage(intent)")).isEqualTo(1)
    }
}
