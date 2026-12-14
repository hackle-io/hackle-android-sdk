package io.hackle.android.internal.invocator.invocation.handlers

import io.hackle.android.internal.HackleAppCore
import io.hackle.android.internal.invocator.invocation.InvocationHandler
import io.hackle.android.internal.invocator.invocation.InvocationRequest
import io.hackle.android.internal.invocator.invocation.InvocationResponse
import io.hackle.android.internal.monitoring.metric.FunctionCallMetrics
import io.hackle.android.internal.monitoring.metric.FunctionVisibility

// DevTools

internal class ShowUserExplorerInvocationHandler(private val core: HackleAppCore) : InvocationHandler<Unit> {
    override fun invoke(request: InvocationRequest): InvocationResponse<Unit> {
        FunctionCallMetrics.record("ShowUserExplorerInvocationHandler", "invoke(request)", visibility = FunctionVisibility.INTERNAL)
        core.showUserExplorer()
        return InvocationResponse.success()
    }
}

internal class HideUserExplorerInvocationHandler(private val core: HackleAppCore) : InvocationHandler<Unit> {
    override fun invoke(request: InvocationRequest): InvocationResponse<Unit> {
        FunctionCallMetrics.record("HideUserExplorerInvocationHandler", "invoke(request)", visibility = FunctionVisibility.INTERNAL)
        core.hideUserExplorer()
        return InvocationResponse.success()
    }
}
