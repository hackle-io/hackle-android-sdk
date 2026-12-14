package io.hackle.android.internal.invocator.invocation.handlers

import io.hackle.android.internal.HackleAppCore
import io.hackle.android.internal.context.HackleAppContext
import io.hackle.android.internal.invocator.*
import io.hackle.android.internal.invocator.invocation.InvocationHandler
import io.hackle.android.internal.invocator.invocation.InvocationRequest
import io.hackle.android.internal.invocator.invocation.InvocationResponse
import io.hackle.android.internal.invocator.model.DecisionDto
import io.hackle.android.internal.invocator.model.FeatureFlagDecisionDto
import io.hackle.android.internal.invocator.model.toDto
import io.hackle.android.internal.monitoring.metric.FunctionCallMetrics
import io.hackle.android.internal.monitoring.metric.FunctionVisibility
import io.hackle.sdk.common.decision.Decision
import io.hackle.sdk.common.decision.FeatureFlagDecision
import io.hackle.sdk.core.model.ValueType

// AB_TEST

internal abstract class AbTestInvocationHandler<R>(
    private val className: String,
    private val core: HackleAppCore,
) : InvocationHandler<R> {
    override fun invoke(request: InvocationRequest): InvocationResponse<R> {
        FunctionCallMetrics.record(className, "invoke(request)", visibility = FunctionVisibility.INTERNAL)
        val p = request.parameters
        val experimentKey = checkParameterNotNull(p.experimentKey(), "experimentKey")
        val context = HackleAppContext.create(request.browserProperties)
        val decision = core.variationDetail(experimentKey, context)
        return InvocationResponse.success(transform(decision))
    }

    protected abstract fun transform(decision: Decision): R
}

internal class VariationInvocationHandler(core: HackleAppCore) :
    AbTestInvocationHandler<String>("VariationInvocationHandler", core) {
    override fun transform(decision: Decision): String = decision.variation.name
}

internal class VariationDetailInvocationHandler(core: HackleAppCore) :
    AbTestInvocationHandler<DecisionDto>("VariationDetailInvocationHandler", core) {
    override fun transform(decision: Decision): DecisionDto = decision.toDto()
}

// FEATURE_FLAG

internal abstract class FeatureFlagInvocationHandler<R>(
    private val className: String,
    private val core: HackleAppCore,
) : InvocationHandler<R> {
    override fun invoke(request: InvocationRequest): InvocationResponse<R> {
        FunctionCallMetrics.record(className, "invoke(request)", visibility = FunctionVisibility.INTERNAL)
        val p = request.parameters
        val featureKey = checkParameterNotNull(p.featureKey(), "featureKey")
        val context = HackleAppContext.create(request.browserProperties)
        val decision = core.featureFlagDetail(featureKey, context)
        return InvocationResponse.success(transform(decision))
    }

    protected abstract fun transform(decision: FeatureFlagDecision): R
}

internal class IsFeatureOnInvocationHandler(core: HackleAppCore) :
    FeatureFlagInvocationHandler<Boolean>("IsFeatureOnInvocationHandler", core) {
    override fun transform(decision: FeatureFlagDecision): Boolean = decision.isOn
}

internal class FeatureFlagDetailInvocationHandler(core: HackleAppCore) :
    FeatureFlagInvocationHandler<FeatureFlagDecisionDto>("FeatureFlagDetailInvocationHandler", core) {
    override fun transform(decision: FeatureFlagDecision): FeatureFlagDecisionDto = decision.toDto()
}

// REMOTE_CONFIG

internal class RemoteConfigInvocationHandler(private val core: HackleAppCore) : InvocationHandler<Any> {
    override fun invoke(request: InvocationRequest): InvocationResponse<Any> {
        FunctionCallMetrics.record("RemoteConfigInvocationHandler", "invoke(request)", visibility = FunctionVisibility.INTERNAL)
        val p = request.parameters
        val key = checkParameterNotNull(p.key(), "key")
        val context = HackleAppContext.create(request.browserProperties)
        val data: Any = when (checkParameterNotNull(p.valueType(), "valueType")) {
            "string" -> {
                val defaultValue = checkParameterNotNull(p.defaultStringValue(), "defaultValue")
                core.remoteConfig(key, ValueType.STRING, defaultValue, context).value
            }

            "number" -> {
                val defaultValue = checkParameterNotNull(p.defaultNumberValue(), "defaultValue")
                core.remoteConfig(key, ValueType.NUMBER, defaultValue, context).value.toDouble()
            }

            "boolean" -> {
                val defaultValue = checkParameterNotNull(p.defaultBooleanValue(), "defaultValue")
                core.remoteConfig(key, ValueType.BOOLEAN, defaultValue, context).value
            }

            else -> {
                throw IllegalArgumentException("Valid parameter must be provided.")
            }
        }
        return InvocationResponse.success(data)
    }
}
