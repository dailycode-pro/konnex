package pro.dailycode.konnex.data.config

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal data class PlatformCheckConfig(
    val pollingInterval: Duration = 5.seconds,
    val detectTransportType: Boolean = true,
)
