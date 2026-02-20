package pro.dailycode.konnex.domain.model

/**
 * Represents the current internet connectivity status.
 *
 * Use [isConnected] and [isDisconnected] for quick boolean checks,
 * or pattern-match using `when` for detailed handling.
 *
 * @since 1.0.0
 */
public sealed class ConnectivityStatus {

    /**
     * The device is connected to the internet.
     *
     * @property transport The type of network transport (WiFi, Cellular, etc.).
     * @property quality The estimated connection quality.
     * @property httpReachable Whether an HTTP reachability check succeeded, or `null` if not performed.
     * @property bandwidth Estimated network bandwidth, or `null` if unavailable.
     * @since 1.0.0
     */
    public data class Connected(
        val transport: NetworkTransport = NetworkTransport.Unknown,
        val quality: ConnectionQuality = ConnectionQuality.Unknown,
        val httpReachable: Boolean? = null,
        val bandwidth: Bandwidth? = null,
    ) : ConnectivityStatus()

    /**
     * The device is not connected to the internet.
     *
     * @property reason Detailed reason for disconnection.
     * @since 1.0.0
     */
    public data class Disconnected(
        val reason: DisconnectionReason = DisconnectionReason.Unknown(),
    ) : ConnectivityStatus()

    /**
     * The connectivity status is currently being determined.
     *
     * @since 1.0.0
     */
    public data object Determining : ConnectivityStatus()

    /** Returns `true` if this status is [Connected]. */
    public val isConnected: Boolean
        get() = this is Connected

    /** Returns `true` if this status is [Disconnected]. */
    public val isDisconnected: Boolean
        get() = this is Disconnected
}
