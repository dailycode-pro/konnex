package pro.dailycode.konnex.domain.model

/**
 * The type of network transport the device is using.
 *
 * @since 1.0.0
 */
public enum class NetworkTransport {
    WiFi,
    Cellular,
    Ethernet,
    VPN,
    Bluetooth,
    Other,
    Unknown,
}
