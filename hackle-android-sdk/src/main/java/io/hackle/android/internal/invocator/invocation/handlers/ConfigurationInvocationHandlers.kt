package io.hackle.android.internal.invocator.invocation.handlers

import io.hackle.android.internal.HackleAppCore
import io.hackle.android.internal.invocator.checkParameterNotNull
import io.hackle.android.internal.invocator.invocation.InvocationHandler
import io.hackle.android.internal.invocator.invocation.InvocationRequest
import io.hackle.android.internal.invocator.invocation.InvocationResponse
import io.hackle.android.internal.monitoring.metric.FunctionCallMetrics
import io.hackle.android.internal.monitoring.metric.FunctionVisibility
import io.hackle.android.internal.invocator.optOut

// OptOutTracking

internal class SetOptOutTrackingInvocationHandler(private val core: HackleAppCore) : InvocationHandler<Unit> {
    override fun invoke(request: InvocationRequest): InvocationResponse<Unit> {
        FunctionCallMetrics.record("SetOptOutTrackingInvocationHandler", "invoke(request)", visibility = FunctionVisibility.INTERNAL)
        val optOut = checkParameterNotNull(request.parameters.optOut(), "optOut")
        core.setOptOutTracking(optOut)
        return InvocationResponse.success()
    }
}

internal class IsOptOutTrackingInvocationHandler(private val core: HackleAppCore) : InvocationHandler<Boolean> {
    override fun invoke(request: InvocationRequest): InvocationResponse<Boolean> {
        FunctionCallMetrics.record("IsOptOutTrackingInvocationHandler", "invoke(request)", visibility = FunctionVisibility.INTERNAL)
        return InvocationResponse.success(core.isOptOutTracking)
    }
}
