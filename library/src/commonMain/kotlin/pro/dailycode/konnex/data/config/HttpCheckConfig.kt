package pro.dailycode.konnex.data.config

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal data class HttpCheckConfig(
    val urls: List<String> = listOf(
        "https://clients3.google.com/generate_204",
        "https://connectivitycheck.gstatic.com/generate_204",
    ),
    val timeout: Duration = 5.seconds,
    val interval: Duration = 30.seconds,
    val successStatusCodes: Set<Int> = setOf(200, 204),
    val retryPolicy: RetryPolicy = RetryPolicy.Default,
    val cacheDuration: Duration = 5.seconds,
)
