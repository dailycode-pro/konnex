package pro.dailycode.konnex.data.config

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Defines a retry policy for HTTP connectivity checks.
 *
 * A retry policy specifies how many times to retry a failed HTTP request
 * and how long to wait between retries.
 *
 * @since 1.1.0
 */
public sealed class RetryPolicy {

    /**
     * No retries - fail immediately on first error.
     *
     * @since 1.1.0
     */
    public data object None : RetryPolicy()

    /**
     * Fixed delay retry policy - wait a constant duration between retries.
     *
     * @property maxAttempts Maximum number of attempts (including the initial attempt).
     * @property delay Fixed delay between retries.
     * @since 1.1.0
     */
    public data class FixedDelay(
        val maxAttempts: Int = 3,
        val delay: Duration = 1.seconds,
    ) : RetryPolicy() {
        init {
            require(maxAttempts > 0) { "maxAttempts must be positive" }
            require(delay > Duration.ZERO) { "delay must be positive" }
        }

        /**
         * Calculates the delay for the given attempt number.
         *
         * @param attempt The attempt number (0-based).
         * @return The delay before the next retry.
         */
        internal fun delayFor(attempt: Int): Duration = delay
    }

    /**
     * Exponential backoff retry policy - delay increases exponentially.
     *
     * Delay formula: `initialDelay * (multiplier ^ attempt)`
     *
     * @property maxAttempts Maximum number of attempts (including the initial attempt).
     * @property initialDelay Initial delay before the first retry.
     * @property multiplier Multiplier for exponential backoff (default 2.0).
     * @property maxDelay Maximum delay cap.
     * @since 1.1.0
     */
    public data class ExponentialBackoff(
        val maxAttempts: Int = 3,
        val initialDelay: Duration = 500.milliseconds,
        val multiplier: Double = 2.0,
        val maxDelay: Duration = 10.seconds,
    ) : RetryPolicy() {
        init {
            require(maxAttempts > 0) { "maxAttempts must be positive" }
            require(initialDelay > Duration.ZERO) { "initialDelay must be positive" }
            require(multiplier > 1.0) { "multiplier must be greater than 1.0" }
            require(maxDelay >= initialDelay) { "maxDelay must be >= initialDelay" }
        }

        /**
         * Calculates the delay for the given attempt number using exponential backoff.
         *
         * @param attempt The attempt number (0-based).
         * @return The delay before the next retry.
         */
        internal fun delayFor(attempt: Int): Duration {
            val computedDelay = initialDelay * multiplier.pow(attempt)
            return minOf(computedDelay, maxDelay)
        }

        private fun Double.pow(exponent: Int): Double {
            var result = 1.0
            repeat(exponent) { result *= this }
            return result
        }

        private operator fun Duration.times(factor: Double): Duration {
            return (this.inWholeMilliseconds * factor).toLong().milliseconds
        }
    }

    public companion object {
        /**
         * Default retry policy: exponential backoff with 3 attempts.
         */
        public val Default: RetryPolicy = ExponentialBackoff()
    }
}
