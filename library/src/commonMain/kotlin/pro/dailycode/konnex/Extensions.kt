package pro.dailycode.konnex

import pro.dailycode.konnex.domain.model.ConnectionQuality
import pro.dailycode.konnex.domain.model.ConnectivityStatus
import pro.dailycode.konnex.domain.model.NetworkTransport
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

/**
 * Returns a [Flow] that emits `true` when connected and `false` when disconnected.
 *
 * @since 1.0.0
 */
public fun KonneX.isConnectedFlow(): Flow<Boolean> =
    statusFlow.map { it.isConnected }

/**
 * Suspends until a [ConnectivityStatus.Connected] status is emitted and returns it.
 *
 * @return The first [ConnectivityStatus.Connected] status.
 * @since 1.0.0
 */
public suspend fun KonneX.awaitConnected(): ConnectivityStatus.Connected =
    statusFlow.filter { it is ConnectivityStatus.Connected }.first() as ConnectivityStatus.Connected

/**
 * Returns a [Flow] that emits `true` when the device is connected via WiFi.
 *
 * @since 1.0.0
 */
public fun KonneX.isOnWifi(): Flow<Boolean> =
    statusFlow.map { status ->
        status is ConnectivityStatus.Connected && status.transport == NetworkTransport.WiFi
    }

/**
 * Creates a [KonneX] instance configured with [ConnectivityStrategy.HttpOnly].
 *
 * @param context Platform-specific context.
 * @param block Optional additional configuration.
 * @return A [KonneX] instance using HTTP-only strategy.
 * @since 1.0.0
 */
public fun httpOnly(
    context: PlatformContext,
    block: KonneXScope.() -> Unit = {},
): KonneX = KonneX(context) {
    strategy = ConnectivityStrategy.HttpOnly
    block()
}

/**
 * Creates a [KonneX] instance configured with [ConnectivityStrategy.PlatformOnly].
 *
 * @param context Platform-specific context.
 * @param block Optional additional configuration.
 * @return A [KonneX] instance using platform-only strategy.
 * @since 1.0.0
 */
public fun platformOnly(
    context: PlatformContext,
    block: KonneXScope.() -> Unit = {},
): KonneX = KonneX(context) {
    strategy = ConnectivityStrategy.PlatformOnly
    block()
}

/**
 * Returns a [Flow] that emits `true` when the connection quality meets or exceeds the minimum requirement.
 *
 * @param minimumQuality The minimum required connection quality.
 * @since 1.1.0
 */
public fun KonneX.hasMinimumQuality(minimumQuality: ConnectionQuality): Flow<Boolean> =
    statusFlow.map { status ->
        if (status !is ConnectivityStatus.Connected) return@map false

        val qualityLevel = when (status.quality) {
            ConnectionQuality.Excellent -> 4
            ConnectionQuality.Good -> 3
            ConnectionQuality.Fair -> 2
            ConnectionQuality.Poor -> 1
            ConnectionQuality.Unknown -> 0
        }

        val requiredLevel = when (minimumQuality) {
            ConnectionQuality.Excellent -> 4
            ConnectionQuality.Good -> 3
            ConnectionQuality.Fair -> 2
            ConnectionQuality.Poor -> 1
            ConnectionQuality.Unknown -> 0
        }

        qualityLevel >= requiredLevel
    }

/**
 * Returns a [Flow] that emits `true` when connected to an unmetered network (typically WiFi or Ethernet).
 *
 * @since 1.1.0
 */
public fun KonneX.isOnUnmeteredNetwork(): Flow<Boolean> =
    statusFlow.map { status ->
        status is ConnectivityStatus.Connected &&
        (status.transport == NetworkTransport.WiFi || status.transport == NetworkTransport.Ethernet)
    }

/**
 * Observes connectivity changes and invokes the callback for each change.
 *
 * @param scope The [CoroutineScope] in which to launch the collector.
 * @param block Callback invoked for each [ConnectivityStatus] change.
 * @return A [Job] that can be cancelled to stop observing.
 * @since 1.1.0
 */
public fun KonneX.onConnectivityChange(
    scope: CoroutineScope,
    block: (ConnectivityStatus) -> Unit
): Job = statusFlow.onEach(block).launchIn(scope)

/**
 * Returns a [Flow] that emits `true` when HTTP reachability is confirmed.
 *
 * @since 1.1.0
 */
public fun KonneX.isHttpReachable(): Flow<Boolean> =
    statusFlow.map { status ->
        status is ConnectivityStatus.Connected && status.httpReachable == true
    }

/**
 * Returns the current connectivity status value.
 *
 * @since 1.1.0
 */
public val KonneX.currentStatus: ConnectivityStatus
    get() = statusFlow.value


public suspend fun KonneX.awaitResolvedStatus(): ConnectivityStatus =
    statusFlow.first { it !is ConnectivityStatus.Determining }