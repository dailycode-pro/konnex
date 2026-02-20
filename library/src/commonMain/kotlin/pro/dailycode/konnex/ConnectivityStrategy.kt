package pro.dailycode.konnex

/**
 * Defines the strategy used to determine internet connectivity.
 *
 * @since 1.0.0
 */
public enum class ConnectivityStrategy {
    /**
     * Checks connectivity by making HTTP requests to configurable URLs.
     * Most reliable, but slower and uses network traffic.
     */
    HttpOnly,

    /**
     * Uses platform-native APIs (ConnectivityManager, NWPathMonitor, etc.).
     * Fast and battery-efficient, but may report "connected" when there is no actual internet.
     */
    PlatformOnly,

    /**
     * Combines platform detection for fast initial response with HTTP verification
     * for reliability. This is the default strategy.
     */
    Combined,
}
