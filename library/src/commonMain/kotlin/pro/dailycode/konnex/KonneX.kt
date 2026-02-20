package pro.dailycode.konnex

import pro.dailycode.konnex.data.repository.ConnectivityRepositoryImpl
import pro.dailycode.konnex.domain.model.ConnectivityStatus
import pro.dailycode.konnex.domain.repository.ConnectivityRepository
import kotlinx.coroutines.flow.StateFlow

/**
 * Main entry point for checking internet connectivity.
 *
 * KonneX provides a unified API for monitoring network connectivity across Android, iOS, and JVM platforms.
 * It supports multiple detection strategies and provides detailed connectivity information including
 * transport type, connection quality, and bandwidth estimates.
 *
 * ## Basic Usage
 *
 * ```kotlin
 * // Create instance with default settings
 * val konneX = KonneX(PlatformContext(context))
 *
 * // Observe connectivity changes
 * konneX.statusFlow.collect { status ->
 *     when (status) {
 *         is ConnectivityStatus.Connected -> println("Connected via ${status.transport}")
 *         is ConnectivityStatus.Disconnected -> println("Disconnected: ${status.reason}")
 *         is ConnectivityStatus.Determining -> println("Checking...")
 *     }
 * }
 *
 * // One-shot check
 * val currentStatus = konneX.checkNow()
 *
 * // Clean up when done
 * konneX.close()
 * ```
 *
 * ## Advanced Configuration
 *
 * ```kotlin
 * val konneX = KonneX(PlatformContext(context)) {
 *     strategy = ConnectivityStrategy.Combined
 *     logger = KonneXLogger.Console
 *
 *     httpCheck {
 *         timeout = 5.seconds
 *         interval = 30.seconds
 *         retryPolicy = RetryPolicy.ExponentialBackoff(maxAttempts = 3)
 *         cacheDuration = 10.seconds
 *         urls = listOf("https://www.google.com/generate_204")
 *     }
 *
 *     platformCheck {
 *         detectTransportType = true
 *         pollingInterval = 5.seconds
 *     }
 * }
 * ```
 *
 * ## Extension Functions
 *
 * ```kotlin
 * // Simple boolean connectivity check
 * konneX.isConnectedFlow().collect { isConnected ->
 *     println("Connected: $isConnected")
 * }
 *
 * // Wait for connection
 * val connected = konneX.awaitConnected()
 *
 * // Check for WiFi
 * konneX.isOnWifi().collect { isWifi ->
 *     if (isWifi) downloadLargeFile()
 * }
 *
 * // Get current status immediately
 * val status = konneX.currentStatus
 * ```
 *
 * @see KonneXScope
 * @see ConnectivityStatus
 * @see ConnectivityStrategy
 * @since 1.0.0
 */
public class KonneX private constructor(
    private val repository: ConnectivityRepository,
) : AutoCloseable {

    /**
     * A [StateFlow] that provides the current [ConnectivityStatus] and emits changes.
     *
     * The flow is hot and cached — new collectors immediately receive the current connectivity status.
     * Emissions are distinct until changed and shared across multiple collectors.
     *
     * Example:
     * ```kotlin
     * konneX.statusFlow.collect { status ->
     *     when (status) {
     *         is ConnectivityStatus.Connected -> {
     *             println("Quality: ${status.quality}")
     *             println("Transport: ${status.transport}")
     *             status.bandwidth?.let {
     *                 println("Download: ${it.downstreamKbps} kbps")
     *             }
     *         }
     *         is ConnectivityStatus.Disconnected -> {
     *             when (status.reason) {
     *                 is DisconnectionReason.NoNetwork -> println("No network available")
     *                 is DisconnectionReason.NoInternet -> println("No internet access")
     *                 is DisconnectionReason.HttpCheckFailed -> println("HTTP check failed")
     *                 else -> println("Unknown reason")
     *             }
     *         }
     *         is ConnectivityStatus.Determining -> println("Checking connectivity...")
     *     }
     * }
     * ```
     *
     * @since 1.1.0
     */
    public val statusFlow: StateFlow<ConnectivityStatus> = repository.connectivityState

    /**
     * Performs a one-shot connectivity check and returns the current status.
     *
     * This method does not emit to [statusFlow]. Use this when you need an immediate
     * connectivity check without setting up a flow collector.
     *
     * Example:
     * ```kotlin
     * suspend fun uploadFile() {
     *     val status = konneX.checkNow()
     *     if (status.isConnected) {
     *         // Proceed with upload
     *     }
     * }
     * ```
     *
     * @return The current [ConnectivityStatus].
     */
    public suspend fun checkNow(): ConnectivityStatus = repository.checkNow()

    /**
     * Releases all platform resources held by this instance.
     *
     * After calling this method, the instance should not be used.
     * This method cancels all active network callbacks and HTTP clients.
     *
     * Example:
     * ```kotlin
     * class MyViewModel : ViewModel() {
     *     private val konneX = KonneX(context)
     *
     *     override fun onCleared() {
     *         konneX.close()
     *         super.onCleared()
     *     }
     * }
     * ```
     */
    override fun close() {
        repository.close()
    }

    public companion object {
        /**
         * Creates a new [KonneX] instance with the given platform context and configuration.
         *
         * @param context Platform-specific context. On Android, use `PlatformContext(androidContext)`.
         * @param block Optional DSL configuration block.
         * @return A configured [KonneX] instance.
         */
        public operator fun invoke(
            context: PlatformContext,
            block: KonneXScope.() -> Unit = {},
        ): KonneX {
            val scope = KonneXScope().apply(block)
            val config = scope.build()
            val repository = ConnectivityRepositoryImpl(context, config)
            return KonneX(repository)
        }
    }
}
