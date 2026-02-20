package pro.dailycode.konnex

import pro.dailycode.konnex.data.config.ConnectivityConfig
import pro.dailycode.konnex.data.config.HttpCheckConfig
import pro.dailycode.konnex.data.config.PlatformCheckConfig
import kotlin.time.Duration

/**
 * DSL scope for configuring a [KonneX] instance.
 *
 * ```kotlin
 * KonneX(context) {
 *     strategy = ConnectivityStrategy.Combined
 *     logger = KonneXLogger.Console
 *     httpCheck {
 *         timeout = 5.seconds
 *         interval = 15.seconds
 *         retryPolicy = RetryPolicy.ExponentialBackoff(maxAttempts = 3)
 *     }
 *     platformCheck {
 *         detectTransportType = true
 *     }
 * }
 * ```
 *
 * @see KonneX
 * @since 1.0.0
 */
@KonneXDsl
public class KonneXScope {

    /** The connectivity checking strategy. Defaults to [ConnectivityStrategy.Combined]. */
    public var strategy: ConnectivityStrategy = ConnectivityStrategy.Combined

    /** Logger for diagnostic messages. Defaults to [KonneXLogger.None]. */
    public var logger: KonneXLogger = KonneXLogger.None

    private var httpCheckConfig: HttpCheckConfig = HttpCheckConfig()
    private var platformCheckConfig: PlatformCheckConfig = PlatformCheckConfig()

    /**
     * Configures the HTTP reachability check.
     *
     * @param block Configuration block for HTTP check settings.
     */
    public fun httpCheck(block: HttpCheckScope.() -> Unit) {
        httpCheckConfig = HttpCheckScope(httpCheckConfig).apply(block).build()
    }

    /**
     * Configures the platform-native connectivity check.
     *
     * @param block Configuration block for platform check settings.
     */
    public fun platformCheck(block: PlatformCheckScope.() -> Unit) {
        platformCheckConfig = PlatformCheckScope(platformCheckConfig).apply(block).build()
    }

    internal fun build() = ConnectivityConfig(
        strategy = strategy,
        httpCheckConfig = httpCheckConfig,
        platformCheckConfig = platformCheckConfig,
        logger = logger,
    )
}

/**
 * DSL scope for configuring HTTP reachability checks.
 *
 * @see KonneXScope.httpCheck
 * @since 1.0.0
 */
@KonneXDsl
public class HttpCheckScope internal constructor(config: HttpCheckConfig) {

    /** URLs to check for reachability. Tried in order; first success wins. */
    public var urls: List<String> = config.urls

    /** Timeout for each HTTP request. */
    public var timeout: Duration = config.timeout

    /** Interval between periodic HTTP checks. */
    public var interval: Duration = config.interval

    /** HTTP status codes considered as successful connectivity confirmation. */
    public var successStatusCodes: Set<Int> = config.successStatusCodes

    /** Retry policy for failed HTTP requests. */
    public var retryPolicy: pro.dailycode.konnex.data.config.RetryPolicy = config.retryPolicy

    /** Duration for caching successful HTTP check results. */
    public var cacheDuration: Duration = config.cacheDuration

    internal fun build() = HttpCheckConfig(
        urls = urls,
        timeout = timeout,
        interval = interval,
        successStatusCodes = successStatusCodes,
        retryPolicy = retryPolicy,
        cacheDuration = cacheDuration,
    )
}

/**
 * DSL scope for configuring platform-native connectivity checks.
 *
 * @see KonneXScope.platformCheck
 * @since 1.0.0
 */
@KonneXDsl
public class PlatformCheckScope internal constructor(config: PlatformCheckConfig) {

    /** Polling interval for platforms that use polling (JVM, Linux). */
    public var pollingInterval: Duration = config.pollingInterval

    /** Whether to detect the specific network transport type (WiFi, Cellular, etc.). */
    public var detectTransportType: Boolean = config.detectTransportType

    internal fun build() = PlatformCheckConfig(
        pollingInterval = pollingInterval,
        detectTransportType = detectTransportType,
    )
}
