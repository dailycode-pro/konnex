package pro.dailycode.konnex.domain.model

/**
 * The estimated quality of the current network connection.
 *
 * Quality is determined based on HTTP response time or platform capabilities.
 *
 * @since 1.0.0
 */
public enum class ConnectionQuality {
    Excellent,
    Good,
    Fair,
    Poor,
    Unknown,
}
