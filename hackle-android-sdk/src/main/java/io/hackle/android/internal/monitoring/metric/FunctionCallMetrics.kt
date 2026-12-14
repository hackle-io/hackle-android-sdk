package io.hackle.android.internal.monitoring.metric

import io.hackle.sdk.core.internal.metrics.Metrics

internal enum class FunctionVisibility(val value: String) {
    PUBLIC("public"),
    INTERNAL("internal")
}

internal object FunctionCallMetrics {

    fun record(
        className: String,
        function: String,
        visibility: FunctionVisibility = FunctionVisibility.PUBLIC,
        async: Boolean = false,
        deprecated: Boolean = false,
    ) {
        val tags = hashMapOf(
            "class" to className,
            "function" to function,
            "visibility" to visibility.value,
            "async" to async.toString(),
            "deprecated" to deprecated.toString()
        )
        Metrics.counter("function.call", tags).increment()
    }
}
