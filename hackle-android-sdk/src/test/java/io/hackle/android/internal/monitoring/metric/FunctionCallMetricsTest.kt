package io.hackle.android.internal.monitoring.metric

import io.hackle.android.support.attachFunctionCallRegistry
import io.hackle.android.support.functionCallCount
import io.hackle.sdk.core.internal.metrics.cumulative.CumulativeMetricRegistry
import org.junit.Before
import org.junit.Test
import strikt.api.expectThat
import strikt.assertions.isEqualTo
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class FunctionCallMetricsTest {

    private lateinit var registry: CumulativeMetricRegistry

    @Before
    fun before() {
        registry = attachFunctionCallRegistry()
    }

    @Test
    fun `record increments counter with five tags`() {
        FunctionCallMetrics.record("HackleApp", "variation(experimentKey)")

        val tags = mapOf(
            "class" to "HackleApp",
            "function" to "variation(experimentKey)",
            "visibility" to "public",
            "async" to "false",
            "deprecated" to "false"
        )
        expectThat(registry.counter("function.call", tags).count()).isEqualTo(1)
    }

    @Test
    fun `record deprecated as string true`() {
        FunctionCallMetrics.record("HackleApp", "setUserProperty(key,value)", deprecated = true)

        expectThat(registry.functionCallCount("HackleApp", "setUserProperty(key,value)", deprecated = "true")).isEqualTo(1)
        expectThat(registry.functionCallCount("HackleApp", "setUserProperty(key,value)")).isEqualTo(0)
    }

    @Test
    fun `record async as string true and as a separate counter`() {
        FunctionCallMetrics.record("HackleApp", "setUser(user)")
        FunctionCallMetrics.record("HackleApp", "setUser(user)", async = true)
        FunctionCallMetrics.record("HackleApp", "setUser(user)", async = true)

        expectThat(registry.functionCallCount("HackleApp", "setUser(user)")).isEqualTo(1)
        expectThat(registry.functionCallCount("HackleApp", "setUser(user)", async = "true")).isEqualTo(2)
    }

    @Test
    fun `record visibility as its value`() {
        FunctionCallMetrics.record("TrackInvocationHandler", "invoke(request)", visibility = FunctionVisibility.INTERNAL)

        expectThat(registry.functionCallCount("TrackInvocationHandler", "invoke(request)", visibility = "internal")).isEqualTo(1)
        expectThat(registry.functionCallCount("TrackInvocationHandler", "invoke(request)")).isEqualTo(0)
    }

    @Test
    fun `record concurrent calls are all counted`() {
        val executor = Executors.newFixedThreadPool(8)
        val latch = CountDownLatch(1000)
        repeat(1000) {
            executor.execute {
                FunctionCallMetrics.record("HackleApp", "track(eventKey)")
                latch.countDown()
            }
        }
        latch.await(10, TimeUnit.SECONDS)
        executor.shutdown()

        expectThat(registry.functionCallCount("HackleApp", "track(eventKey)")).isEqualTo(1000)
    }
}
