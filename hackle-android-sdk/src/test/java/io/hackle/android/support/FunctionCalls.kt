package io.hackle.android.support

import io.hackle.sdk.core.internal.metrics.Metrics
import io.hackle.sdk.core.internal.metrics.cumulative.CumulativeMetricRegistry

/**
 * Attaches a new registry that counts only the function calls recorded after this call.
 */
internal fun attachFunctionCallRegistry(): CumulativeMetricRegistry {
    val registry = CumulativeMetricRegistry()
    Metrics.addRegistry(registry)
    return registry
}

internal fun CumulativeMetricRegistry.functionCallCount(
    className: String,
    function: String,
    visibility: String = "public",
    async: String = "false",
    deprecated: String = "false",
): Long {
    val tags = mapOf(
        "class" to className,
        "function" to function,
        "visibility" to visibility,
        "async" to async,
        "deprecated" to deprecated
    )
    return counter("function.call", tags).count()
}
