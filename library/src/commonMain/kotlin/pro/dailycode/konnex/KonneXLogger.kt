package pro.dailycode.konnex

/**
 * Logger interface for KonneX library diagnostics.
 *
 * Implement this interface to receive debug information and error reports
 * from the connectivity checking process. By default, logging is disabled.
 *
 * Example implementation:
 * ```kotlin
 * class ConsoleLogger : KonneXLogger {
 *     override fun debug(message: String) {
 *         println("[DEBUG] $message")
 *     }
 *
 *     override fun error(message: String, throwable: Throwable?) {
 *         println("[ERROR] $message")
 *         throwable?.printStackTrace()
 *     }
 * }
 * ```
 *
 * @since 1.1.0
 */
public interface KonneXLogger {

    /**
     * Logs a debug message.
     *
     * @param message The debug message to log.
     */
    public fun debug(message: String)

    /**
     * Logs an error message with an optional throwable.
     *
     * @param message The error message to log.
     * @param throwable The exception that caused the error, or null.
     */
    public fun error(message: String, throwable: Throwable? = null)

    public companion object {
        /**
         * A no-op logger that discards all log messages.
         * This is the default logger used by KonneX.
         */
        public val None: KonneXLogger = object : KonneXLogger {
            override fun debug(message: String) {}
            override fun error(message: String, throwable: Throwable?) {}
        }

        /**
         * A simple logger that prints to standard output.
         * Useful for debugging during development.
         */
        public val Console: KonneXLogger = object : KonneXLogger {
            override fun debug(message: String) {
                println("[KonneX] DEBUG: $message")
            }

            override fun error(message: String, throwable: Throwable?) {
                println("[KonneX] ERROR: $message")
                throwable?.printStackTrace()
            }
        }
    }
}
