package io.hackle.android.internal.remoteconfig

import io.hackle.android.internal.HackleAppCore
import io.hackle.android.support.attachFunctionCallRegistry
import io.hackle.android.support.functionCallCount
import io.hackle.sdk.common.decision.DecisionReason
import io.hackle.sdk.common.decision.RemoteConfigDecision
import io.hackle.sdk.core.internal.metrics.cumulative.CumulativeMetricRegistry
import io.hackle.sdk.core.model.ValueType
import io.mockk.every
import io.mockk.mockk
import org.junit.Before
import org.junit.Test
import strikt.api.expectThat
import strikt.assertions.isEqualTo

class HackleRemoteConfigFunctionCallTest {

    private lateinit var registry: CumulativeMetricRegistry
    private lateinit var sut: HackleRemoteConfigImpl

    @Before
    fun before() {
        val core = mockk<HackleAppCore>()
        every { core.remoteConfig<Any>(any(), ValueType.STRING, any(), any()) } returns
            RemoteConfigDecision.of("v", DecisionReason.DEFAULT_RULE)
        every { core.remoteConfig<Any>(any(), ValueType.NUMBER, any(), any()) } returns
            RemoteConfigDecision.of(42, DecisionReason.DEFAULT_RULE)
        every { core.remoteConfig<Any>(any(), ValueType.BOOLEAN, any(), any()) } returns
            RemoteConfigDecision.of(true, DecisionReason.DEFAULT_RULE)
        sut = HackleRemoteConfigImpl(core)
        registry = attachFunctionCallRegistry()
    }

    private fun count(function: String): Long {
        return registry.functionCallCount("HackleRemoteConfig", function)
    }

    @Test
    fun `getString`() {
        sut.getString("k", "d")
        expectThat(count("getString(key,defaultValue)")).isEqualTo(1)
    }

    @Test
    fun `getInt`() {
        sut.getInt("k", 0)
        expectThat(count("getInt(key,defaultValue)")).isEqualTo(1)
    }

    @Test
    fun `getLong`() {
        sut.getLong("k", 0L)
        expectThat(count("getLong(key,defaultValue)")).isEqualTo(1)
    }

    @Test
    fun `getDouble`() {
        sut.getDouble("k", 0.0)
        expectThat(count("getDouble(key,defaultValue)")).isEqualTo(1)
    }

    @Test
    fun `getBoolean`() {
        sut.getBoolean("k", false)
        expectThat(count("getBoolean(key,defaultValue)")).isEqualTo(1)
    }
}
