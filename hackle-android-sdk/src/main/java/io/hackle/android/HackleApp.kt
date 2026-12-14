package io.hackle.android

import android.content.Context
import android.content.Intent
import android.webkit.WebView
import io.hackle.android.internal.HackleAppCore
import io.hackle.android.internal.activity.lifecycle.ActivityLifecycleManager
import io.hackle.android.internal.application.lifecycle.ApplicationLifecycleManager
import io.hackle.android.internal.context.HackleAppContext
import io.hackle.android.internal.invocator.web.HackleJavascriptInterface
import io.hackle.android.internal.model.Sdk
import io.hackle.android.internal.monitoring.metric.FunctionCallMetrics
import io.hackle.android.internal.remoteconfig.HackleRemoteConfigImpl
import io.hackle.android.internal.task.TaskExecutors
import io.hackle.android.ui.explorer.base.HackleUserExplorerService
import io.hackle.android.ui.inappmessage.InAppMessageUi
import io.hackle.android.ui.notification.NotificationHandler
import io.hackle.sdk.common.*
import io.hackle.sdk.common.decision.Decision
import io.hackle.sdk.common.decision.FeatureFlagDecision
import io.hackle.sdk.common.subscription.HackleSubscriptionOperations
import io.hackle.android.ui.core.HackleUrlDispatcher
import io.hackle.android.ui.notification.PendingNotificationLinkStorage
import io.hackle.sdk.core.internal.log.Logger
import java.io.Closeable

/**
 * Entry point of Hackle Sdk.
 */
class HackleApp internal constructor(
    private val hackleAppCore: HackleAppCore,
    internal val sdk: Sdk,
    internal val config: HackleConfig,
    internal val invocator: HackleInvocator,
    internal val urlDispatcher: HackleUrlDispatcher,
) : Closeable {
    /**
     * The user's device ID.
     *
     * @return the current device ID
     */
    val deviceId: String
        get() {
            FunctionCallMetrics.record("HackleApp", "deviceId")
            return hackleAppCore.deviceId
        }

    /**
     * Current session ID. If session is unavailable, returns "0.ffffffff"
     *
     * @return the current session ID
     */
    val sessionId: String
        get() {
            FunctionCallMetrics.record("HackleApp", "sessionId")
            return hackleAppCore.sessionId
        }

    /**
     * Current user.
     *
     * @return the current [User] instance
     */
    val user: User
        get() {
            FunctionCallMetrics.record("HackleApp", "user")
            return hackleAppCore.user
        }

    /**
     * Get displayed InAppMessage view.
     *
     * @return [HackleInAppMessageView],
     *         null if there is no displayed InAppMessage
     */
    val displayedInAppMessageView: HackleInAppMessageView?
        get() {
            FunctionCallMetrics.record("HackleApp", "displayedInAppMessageView")
            return hackleAppCore.currentInAppMessageView
        }

    /**
     * Whether opt-out tracking is currently enabled.
     * When true, all event tracking is blocked.
     *
     * @return true if the user has opted out of tracking
     */
    val isOptOutTracking: Boolean
        get() {
            FunctionCallMetrics.record("HackleApp", "isOptOutTracking")
            return hackleAppCore.isOptOutTracking
        }

    internal val userExplorerService: HackleUserExplorerService get() = hackleAppCore.userExplorerService

    /**
     * Shows the user explorer UI button.
     *
     * This is typically used for debugging purposes to view the current user's state.
     */
    fun showUserExplorer() {
        FunctionCallMetrics.record("HackleApp", "showUserExplorer()")
        hackleAppCore.showUserExplorer()
    }

    /**
     * Hides the user explorer UI button if it is currently visible.
     */
    fun hideUserExplorer() {
        FunctionCallMetrics.record("HackleApp", "hideUserExplorer()")
        hackleAppCore.hideUserExplorer()
    }

    /**
     * Sets the delegate that handles links from push notifications and in-app messages.
     *
     * While a delegate is registered, the SDK does not open links itself.
     * Push links held until initialization are received if the delegate is registered before replay.
     * Links are held only when `io.hackle.android.defer_push_link_until_initialized` is enabled.
     * See [HackleDelegate] for the contract the delegate must fulfill.
     *
     * @param delegate the [HackleDelegate], or null to remove it
     */
    fun setDelegate(delegate: HackleDelegate?) {
        FunctionCallMetrics.record("HackleApp", "setDelegate(delegate)")
        urlDispatcher.setDelegate(delegate)
    }

    /**
     * Sets or replaces the current user.
     *
     * @param user the [User] to set
     * @param callback an optional callback to be executed when the operation is complete
     */
    @JvmOverloads
    fun setUser(user: User, callback: Runnable? = null) {
        FunctionCallMetrics.record("HackleApp", "setUser(user)", async = true)
        hackleAppCore.setUser(user, callback)
    }

    /**
     * Sets the userId for the current user.
     *
     * @param userId the userId to set for the user. Can be null to identify an anonymous user
     * @param callback an optional callback to be executed when the operation is complete
     */
    @JvmOverloads
    fun setUserId(userId: String?, callback: Runnable? = null) {
        FunctionCallMetrics.record("HackleApp", "setUserId(userId)", async = true)
        hackleAppCore.setUserId(userId, callback)
    }

    /**
     * Sets a custom device ID.
     *
     * @param deviceId the custom device ID to set
     * @param callback an optional callback to be executed when the operation is complete
     */
    @JvmOverloads
    fun setDeviceId(deviceId: String, callback: Runnable? = null) {
        FunctionCallMetrics.record("HackleApp", "setDeviceId(deviceId)", async = true)
        hackleAppCore.setDeviceId(deviceId, callback)
    }

    /**
     * Updates user properties with a set of operations.
     *
     * @param operations a set of [PropertyOperations] to apply to user properties
     * @param callback an optional callback to be executed when the operation is complete
     */
    @JvmOverloads
    fun updateUserProperties(operations: PropertyOperations, callback: Runnable? = null) {
        FunctionCallMetrics.record("HackleApp", "updateUserProperties(operations)", async = true)
        hackleAppCore.updateUserProperties(operations, callback)
    }

    /**
     * Updates push notification subscription status.
     *
     * @param operations a set of [HackleSubscriptionOperations] to apply
     */
    fun updatePushSubscriptions(operations: HackleSubscriptionOperations) {
        FunctionCallMetrics.record("HackleApp", "updatePushSubscriptions(operations)")
        hackleAppCore.updatePushSubscriptions(operations, HackleAppContext.DEFAULT)
    }

    /**
     * Updates SMS subscription status.
     *
     * @param operations a set of [HackleSubscriptionOperations] to apply
     */
    fun updateSmsSubscriptions(operations: HackleSubscriptionOperations) {
        FunctionCallMetrics.record("HackleApp", "updateSmsSubscriptions(operations)")
        hackleAppCore.updateSmsSubscriptions(operations, HackleAppContext.DEFAULT)
    }

    /**
     * Updates KakaoTalk subscription status.
     *
     * @param operations a set of [HackleSubscriptionOperations] to apply
     */
    fun updateKakaoSubscriptions(operations: HackleSubscriptionOperations) {
        FunctionCallMetrics.record("HackleApp", "updateKakaoSubscriptions(operations)")
        hackleAppCore.updateKakaoSubscriptions(operations, HackleAppContext.DEFAULT)
    }

    /**
     * Resets the current user.
     *
     * When reset user, the deviceId is set to hackleDeviceId
     * and id, userId, properties are set to null
     *
     * @param callback an optional callback to be executed when the operation is complete
     */
    @JvmOverloads
    fun resetUser(callback: Runnable? = null) {
        FunctionCallMetrics.record("HackleApp", "resetUser()", async = true)
        hackleAppCore.resetUser(callback)
    }

    /**
     * Sets the phone number for the current user.
     *
     * @param phoneNumber the phone number to set
     * @param callback an optional callback to be executed when the operation is complete
     */
    @JvmOverloads
    fun setPhoneNumber(phoneNumber: String, callback: Runnable? = null) {
        FunctionCallMetrics.record("HackleApp", "setPhoneNumber(phoneNumber)", async = true)
        hackleAppCore.setPhoneNumber(phoneNumber, HackleAppContext.DEFAULT, callback)
    }

    /**
     * Removes the phone number from the current user.
     *
     * @param callback an optional callback to be executed when the operation is complete
     */
    @JvmOverloads
    fun unsetPhoneNumber(callback: Runnable? = null) {
        FunctionCallMetrics.record("HackleApp", "unsetPhoneNumber()", async = true)
        hackleAppCore.unsetPhoneNumber(HackleAppContext.DEFAULT, callback)
    }

    /**
     * Decide the variation to expose to the user for experiment.
     *
     * @param experimentKey the unique key of the experiment
     *
     * @return the decided [Variation] for the user, or [Variation.CONTROL] if the experiment cannot be decided
     */
    fun variation(experimentKey: Long): Variation {
        FunctionCallMetrics.record("HackleApp", "variation(experimentKey)")
        return hackleAppCore.variationDetail(experimentKey, HackleAppContext.DEFAULT).variation
    }

    /**
     * Decide the variation to expose to the user for experiment and returns an object that
     * describes the way the variation was decided.
     *
     * @param experimentKey the unique key for the experiment
     *
     * @return a [Decision] object
     */
    fun variationDetail(experimentKey: Long): Decision {
        FunctionCallMetrics.record("HackleApp", "variationDetail(experimentKey)")
        return hackleAppCore.variationDetail(experimentKey, HackleAppContext.DEFAULT)
    }

    /**
     * Decide the variations for all experiments and returns a map of decision results.
     *
     * @return a map where key is experimentKey and value is [Decision] result
     */
    fun allVariationDetails(): Map<Long, Decision> {
        FunctionCallMetrics.record("HackleApp", "allVariationDetails()")
        return hackleAppCore.allVariationDetails(HackleAppContext.DEFAULT)
    }

    /**
     * Decide whether the feature is turned on to the user.
     *
     * @param featureKey the unique key for the feature
     *
     * @return True if the feature is on, False if the feature is off
     *
     * @since 2.0.0
     */
    fun isFeatureOn(featureKey: Long): Boolean {
        FunctionCallMetrics.record("HackleApp", "isFeatureOn(featureKey)")
        return hackleAppCore.featureFlagDetail(featureKey, HackleAppContext.DEFAULT).isOn
    }

    /**
     * Decide whether the feature is turned on to the user and returns an object that
     * describes the way the flag was decided.
     *
     * @param featureKey the unique key for the feature
     *
     * @return a [FeatureFlagDecision] object
     */
    fun featureFlagDetail(featureKey: Long): FeatureFlagDecision {
        FunctionCallMetrics.record("HackleApp", "featureFlagDetail(featureKey)")
        return hackleAppCore.featureFlagDetail(featureKey, HackleAppContext.DEFAULT)
    }


    /**
     * Records the event that occurred by the user.
     *
     * @param eventKey the unique key of the event that occurred. MUST NOT be null
     */
    fun track(eventKey: String) {
        FunctionCallMetrics.record("HackleApp", "track(eventKey)")
        hackleAppCore.track(Event.of(eventKey), HackleAppContext.DEFAULT)
    }

    /**
     * Records the event that occurred by the user.
     *
     * @param event  the [Event] that occurred. MUST NOT be null
     */
    fun track(event: Event) {
        FunctionCallMetrics.record("HackleApp", "track(event)")
        hackleAppCore.track(event, HackleAppContext.DEFAULT)
    }


    /**
     * Returns an instance of Hackle Remote Config.
     *
     * @return a [HackleRemoteConfig] instance
     */
    fun remoteConfig(): HackleRemoteConfig {
        return HackleRemoteConfigImpl(hackleAppCore)
    }

    /**
     * Injects the supplied Java object into this WebView.
     *
     * @param webView  Target [WebView]. MUST NOT be null
     * @param webViewConfig the [HackleWebViewConfig] that contains WebView configuration
     */
    @JvmOverloads
    fun setWebViewBridge(webView: WebView, webViewConfig: HackleWebViewConfig = HackleWebViewConfig.DEFAULT) {
        FunctionCallMetrics.record("HackleApp", "setWebViewBridge(webView,webViewConfig)")
        val javascriptInterface = HackleJavascriptInterface(this, webViewConfig)
        javascriptInterface.addTo(webView)
    }

    /**
     * Returns the Hackle invocator instance.
     *
     * @return a [HackleInvocator] instance
     */
    fun invocator(): HackleInvocator {
        return invocator
    }

    /**
     * Sets the in-app message listener.
     *
     * @param listener the listener to set, or null to remove the current listener
     */
    fun setInAppMessageListener(listener: HackleInAppMessageListener?) {
        FunctionCallMetrics.record("HackleApp", "setInAppMessageListener(listener)")
        InAppMessageUi.instance.setListener(listener)
    }

    /**
     * Sets whether the back button should dismiss the in-app message view.
     *
     * When enabled (default), pressing the device's back button will close
     * the currently displayed in-app message. When disabled, back button
     * presses will be ignored by the in-app message view.
     *
     * @param isDismisses true if the back button should dismiss the in-app message,
     *                    false otherwise. Default is true.
     */
    fun setBackButtonDismissesInAppMessageView(isDismisses: Boolean) {
        FunctionCallMetrics.record("HackleApp", "setBackButtonDismissesInAppMessageView(isDismisses)")
        InAppMessageUi.instance.setBackButtonDismisses(isDismisses)
    }

    /**
     * Fetches the latest configuration from the server.
     *
     * @param callback an optional callback to be executed when the operation is complete
     */
    @JvmOverloads
    fun fetch(callback: Runnable? = null) {
        FunctionCallMetrics.record("HackleApp", "fetch()", async = true)
        hackleAppCore.fetch(callback)
    }

    /**
     * Sets the current screen for tracking purposes.
     *
     * @param screen the [Screen] to set as current
     */
    fun setCurrentScreen(screen: Screen) {
        FunctionCallMetrics.record("HackleApp", "setCurrentScreen(screen)")
        hackleAppCore.setCurrentScreen(screen)
    }

    /**
     * Sets whether opt-out tracking is enabled.
     *
     * When opt-out is enabled (true), all event tracking (local storage and network dispatch)
     * will be blocked. When switching from opt-in to opt-out, a best-effort flush of any
     * pending events will be attempted before blocking begins.
     *
     * This setting is not persisted across app restarts.
     * On each launch, the opt-out state is determined solely by [HackleConfig.optOutTracking].
     *
     * @param optOut true to opt out of all event tracking, false to opt back in
     */
    fun setOptOutTracking(optOut: Boolean) {
        FunctionCallMetrics.record("HackleApp", "setOptOutTracking(optOut)")
        hackleAppCore.setOptOutTracking(optOut)
    }

    /**
     * Closes the HackleApp and releases resources.
     */
    override fun close() {
        FunctionCallMetrics.record("HackleApp", "close()")
        hackleAppCore.close()
    }

    internal fun initialize(user: User?, onReady: Runnable) = apply {
        hackleAppCore.initialize(user, onReady)
    }

    // Deprecated
    //<editor-fold desc="Deprecated function">
    /**
     * Decide the variation to expose to the user for experiment.
     *
     * @param experimentKey    the unique key of the experiment
     * @param defaultVariation ignored. [Variation.CONTROL] is always used when the experiment cannot be decided
     *
     * @return the decided [Variation] for the user, or [Variation.CONTROL] if the experiment cannot be decided
     */
    @Deprecated(
        "Use variation(experimentKey) without defaultVariation instead.",
        ReplaceWith("variation(experimentKey)")
    )
    fun variation(experimentKey: Long, defaultVariation: Variation): Variation {
        FunctionCallMetrics.record("HackleApp", "variation(experimentKey,defaultVariation)", deprecated = true)
        return hackleAppCore.variationDetail(experimentKey, HackleAppContext.DEFAULT).variation
    }

    /**
     * Decide the variation to expose to the user for experiment and returns an object that
     * describes the way the variation was decided.
     *
     * @param experimentKey    the unique key for the experiment
     * @param defaultVariation ignored. [Variation.CONTROL] is always used when the experiment cannot be decided
     *
     * @return a [Decision] object
     */
    @Deprecated(
        "Use variationDetail(experimentKey) without defaultVariation instead.",
        ReplaceWith("variationDetail(experimentKey)")
    )
    fun variationDetail(experimentKey: Long, defaultVariation: Variation): Decision {
        FunctionCallMetrics.record("HackleApp", "variationDetail(experimentKey,defaultVariation)", deprecated = true)
        return hackleAppCore.variationDetail(experimentKey, HackleAppContext.DEFAULT)
    }

    /**
     * Sets a single user property.
     *
     * @param key the key of the property
     * @param value the value of the property
     * @param callback an optional callback to be executed when the operation is complete
     */
    @Deprecated(
        "Use updateUserProperties(operations) instead.",
        ReplaceWith(
            "updateUserProperties(PropertyOperations.builder().set(key, value).build(), callback)",
            "io.hackle.sdk.common.PropertyOperations"
        )
    )
    @JvmOverloads
    fun setUserProperty(key: String, value: Any?, callback: Runnable? = null) {
        FunctionCallMetrics.record("HackleApp", "setUserProperty(key,value)", async = true, deprecated = true)
        val operations = PropertyOperations.builder()
            .set(key, value)
            .build()
        hackleAppCore.updateUserProperties(operations, callback)
    }
    //</editor-fold>

    companion object {

        private val log = Logger<HackleApp>()

        private val LOCK = Any()
        private var INSTANCE: HackleApp? = null

        /**
         * Registers activity lifecycle callbacks to track app state changes.
         *
         * @param context the application [Context]
         */
        @JvmStatic
        fun registerActivityLifecycleCallbacks(context: Context) {
            ApplicationLifecycleManager.instance.registerTo(context)
            ActivityLifecycleManager.instance.registerTo(context)
        }

        /**
         * Checks if the given intent is a Hackle push message.
         *
         * @param intent the [Intent] to check
         * @return true if the intent is a Hackle push message, false otherwise
         */
        @JvmStatic
        fun isHacklePushMessage(intent: Intent): Boolean {
            FunctionCallMetrics.record("HackleApp", "isHacklePushMessage(intent)")
            return NotificationHandler.isHackleIntent(intent)
        }

        /**
         * Returns a singleton instance of [HackleApp]
         *
         * @return the singleton [HackleApp] instance
         * @throws IllegalStateException if the HackleApp was not initialized
         */
        @JvmStatic
        fun getInstance(): HackleApp {
            return synchronized(LOCK) {
                checkNotNull(INSTANCE) { "HackleApp is not initialized. Make sure to call HackleApp.initializeApp() first" }
            }
        }

        /**
         * Returns the [HackleApp] instance if initialized, otherwise null.
         */
        internal fun currentInstance(): HackleApp? {
            return synchronized(LOCK) { INSTANCE }
        }

        /**
         * Initializes the HackleApp instance with user.
         *
         * @param context the application [Context]
         * @param sdkKey the SDK key of your Hackle environment
         * @param user the initial [User], can be null
         * @param config the [HackleConfig] that contains the desired configuration
         * @param onReady callback that is called when HackleApp is ready to use
         * @return the initialized [HackleApp] instance
         */
        @JvmOverloads
        @JvmStatic
        fun initializeApp(
            context: Context,
            sdkKey: String,
            user: User?,
            config: HackleConfig = HackleConfig.DEFAULT,
            onReady: Runnable = Runnable { },
        ): HackleApp {
            return initializeAppInternal(context, sdkKey, user, config, onReady)
        }

        /**
         * Initializes the HackleApp instance.
         *
         * @param context the application [Context]
         * @param sdkKey the SDK key of your Hackle environment
         * @param config the [HackleConfig] that contains the desired configuration
         * @param onReady callback that is called when HackleApp is ready to use
         * @return the initialized [HackleApp] instance
         */
        @JvmOverloads
        @JvmStatic
        fun initializeApp(
            context: Context,
            sdkKey: String,
            config: HackleConfig = HackleConfig.DEFAULT,
            onReady: Runnable = Runnable { },
        ): HackleApp {
            return initializeAppInternal(context, sdkKey, null, config, onReady)
        }

        /**
         * Initializes the HackleApp instance.
         *
         * @param context the application [Context]
         * @param sdkKey the SDK key of your Hackle environment
         * @param onReady callback that is called when HackleApp is ready to use
         * @return the initialized [HackleApp] instance
         */
        @JvmStatic
        fun initializeApp(
            context: Context,
            sdkKey: String,
            onReady: Runnable,
        ): HackleApp {
            return initializeAppInternal(context, sdkKey, null, HackleConfig.DEFAULT, onReady)
        }

        private fun initializeAppInternal(
            context: Context,
            sdkKey: String,
            user: User?,
            config: HackleConfig,
            onReady: Runnable,
        ): HackleApp {
            val app = synchronized(LOCK) {
                val instance = INSTANCE
                if (instance != null) {
                    TaskExecutors.runOnBackground { onReady.run() }
                    return instance
                }
                HackleApps
                    .create(context.applicationContext, sdkKey, config)
                    .initialize(user, onReady)
                    .also {
                        ApplicationLifecycleManager.instance.publishStateIfNeeded()
                        ActivityLifecycleManager.instance.publishStateIfNeeded()
                    }
                    .also { INSTANCE = it }
            }
            // Opens the push link tapped before the instance was registered, if any.
            // Posted to the main queue once, without waiting for onReady or for any activity.
            // Because it runs on the main queue, a setDelegate call made on the main thread
            // right after initialization is reflected.
            val urlDispatcher = app.urlDispatcher
            val appContext = context.applicationContext
            TaskExecutors.main().execute {
                val link = PendingNotificationLinkStorage.drain() ?: return@execute
                log.debug { "Dispatch pending landing url" }
                urlDispatcher.open(appContext, link.uri, HackleUrlChannel.PUSH, link.extras)
            }
            return app
        }
    }
}
