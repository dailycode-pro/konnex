package pro.dailycode.konnex.domain.model

/**
 * Represents the reason why a device is disconnected from the internet.
 *
 * This sealed interface provides detailed diagnostic information about connectivity failures,
 * allowing applications to respond appropriately to different types of disconnection scenarios.
 *
 * @since 1.1.0
 */
public sealed interface DisconnectionReason {

    /**
     * No network interface is available (e.g., WiFi and cellular are both off).
     *
     * @since 1.1.0
     */
    public data object NoNetwork : DisconnectionReason

    /**
     * Network interface is available, but there is no internet connectivity.
     *
     * This typically indicates that the device is connected to a local network
     * but cannot reach the internet (e.g., router has no WAN connection).
     *
     * @since 1.1.0
     */
    public data object NoInternet : DisconnectionReason

    /**
     * HTTP reachability check failed with a specific status code.
     *
     * @property statusCode The HTTP status code received, or null if no response was received.
     * @property url The URL that was checked.
     * @since 1.1.0
     */
    public data class HttpCheckFailed(
        val statusCode: Int?,
        val url: String,
    ) : DisconnectionReason

    /**
     * HTTP reachability check timed out.
     *
     * @property url The URL that was checked.
     * @property timeoutMillis The timeout duration in milliseconds.
     * @since 1.1.0
     */
    public data class Timeout(
        val url: String,
        val timeoutMillis: Long,
    ) : DisconnectionReason

    /**
     * Device is in airplane mode.
     *
     * @since 1.1.0
     */
    public data object AirplaneMode : DisconnectionReason

    /**
     * An unknown or unspecified disconnection reason.
     *
     * @property message Optional human-readable description.
     * @since 1.1.0
     */
    public data class Unknown(
        val message: String? = null,
    ) : DisconnectionReason
}
