package pro.dailycode.konnex.domain.model

/**
 * Represents estimated network bandwidth in kilobits per second (kbps).
 *
 * Bandwidth estimation can be obtained from platform-specific APIs
 * (e.g., NetworkCapabilities on Android) or by measuring HTTP request latency.
 *
 * @property downstreamKbps Estimated download bandwidth in kbps, or null if unknown.
 * @property upstreamKbps Estimated upload bandwidth in kbps, or null if unknown.
 * @since 1.1.0
 */
public data class Bandwidth(
    val downstreamKbps: Int?,
    val upstreamKbps: Int?,
) {
    /**
     * Returns true if both downstream and upstream bandwidth are available.
     */
    public val isAvailable: Boolean
        get() = downstreamKbps != null || upstreamKbps != null

    public companion object {
        /**
         * Creates a Bandwidth instance with unknown values.
         */
        public val Unknown: Bandwidth = Bandwidth(
            downstreamKbps = null,
            upstreamKbps = null,
        )
    }
}
