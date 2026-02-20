package pro.dailycode.konnex.data.checker

import pro.dailycode.konnex.KonneXLogger
import pro.dailycode.konnex.data.config.HttpCheckConfig
import pro.dailycode.konnex.data.config.RetryPolicy
import pro.dailycode.konnex.data.engine.createHttpClient
import pro.dailycode.konnex.domain.model.ConnectionQuality
import pro.dailycode.konnex.domain.model.ConnectivityStatus
import pro.dailycode.konnex.domain.model.DisconnectionReason
import pro.dailycode.konnex.domain.model.NetworkTransport
import io.ktor.client.*
import io.ktor.client.network.sockets.*
import io.ktor.client.plugins.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.TimeSource

internal class HttpConnectivityChecker(
    private val config: HttpCheckConfig,
    private val logger: KonneXLogger = KonneXLogger.None,
    private val httpClient: HttpClient = createHttpClient(),
) {
    private var lastSuccessfulCheck: Pair<Instant, ConnectivityStatus.Connected>? = null

    suspend fun checkOnce(): ConnectivityStatus {
        // Check cache first
        val cached = lastSuccessfulCheck
        if (cached != null && Clock.System.now() - cached.first < config.cacheDuration) {
            logger.debug("Returning cached connectivity status")
            return cached.second
        }

        logger.debug("Performing HTTP connectivity check")

        for (url in config.urls) {
            val result = checkUrlWithRetry(url)
            if (result is ConnectivityStatus.Connected) {
                lastSuccessfulCheck = Clock.System.now() to result
                return result
            } else if (result is ConnectivityStatus.Disconnected) {
                // Continue to next URL
                logger.debug("URL $url failed, trying next URL if available")
            }
        }

        logger.error("All HTTP connectivity checks failed")
        return ConnectivityStatus.Disconnected(
            reason = DisconnectionReason.HttpCheckFailed(
                statusCode = null,
                url = config.urls.firstOrNull() ?: "unknown",
            )
        )
    }

    private suspend fun checkUrlWithRetry(url: String): ConnectivityStatus {
        return when (val policy = config.retryPolicy) {
            is RetryPolicy.None -> checkUrl(url)
            is RetryPolicy.FixedDelay -> retryWithPolicy(url, policy.maxAttempts) { attempt ->
                policy.delayFor(attempt)
            }
            is RetryPolicy.ExponentialBackoff -> retryWithPolicy(url, policy.maxAttempts) { attempt ->
                policy.delayFor(attempt)
            }
        }
    }

    private suspend fun retryWithPolicy(
        url: String,
        maxAttempts: Int,
        delayProvider: (Int) -> Duration
    ): ConnectivityStatus {
        var lastError: Throwable? = null

        repeat(maxAttempts) { attempt ->
            val result = checkUrl(url)

            if (result is ConnectivityStatus.Connected) {
                if (attempt > 0) {
                    logger.debug("HTTP check succeeded on attempt ${attempt + 1}")
                }
                return result
            }

            // Store error for potential logging
            if (result is ConnectivityStatus.Disconnected) {
                lastError = Exception("HTTP check failed: ${result.reason}")
            }

            // Don't delay after the last attempt
            if (attempt < maxAttempts - 1) {
                val delayDuration = delayProvider(attempt)
                logger.debug("Retrying HTTP check after $delayDuration (attempt ${attempt + 1}/$maxAttempts)")
                delay(delayDuration)
            }
        }

        logger.error("HTTP check failed after $maxAttempts attempts", lastError)
        return ConnectivityStatus.Disconnected(
            reason = DisconnectionReason.HttpCheckFailed(
                statusCode = null,
                url = url,
            )
        )
    }

    private suspend fun checkUrl(url: String): ConnectivityStatus {
        try {
            val mark = TimeSource.Monotonic.markNow()
            val response = httpClient.get(url) {
                timeout {
                    requestTimeoutMillis = config.timeout.inWholeMilliseconds
                    connectTimeoutMillis = config.timeout.inWholeMilliseconds
                }
            }
            val elapsed = mark.elapsedNow()

            if (response.status.value in config.successStatusCodes) {
                val quality = when {
                    elapsed < config.timeout / 5 -> ConnectionQuality.Excellent
                    elapsed < config.timeout / 3 -> ConnectionQuality.Good
                    elapsed < config.timeout / 2 -> ConnectionQuality.Fair
                    else -> ConnectionQuality.Poor
                }

                logger.debug("HTTP check succeeded for $url in $elapsed (quality: $quality)")

                return ConnectivityStatus.Connected(
                    transport = NetworkTransport.Unknown,
                    quality = quality,
                    httpReachable = true,
                )
            } else {
                logger.error("HTTP check returned unexpected status ${response.status.value} for $url")
                return ConnectivityStatus.Disconnected(
                    reason = DisconnectionReason.HttpCheckFailed(
                        statusCode = response.status.value,
                        url = url,
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpRequestTimeoutException) {
            logger.error("HTTP check timed out for $url", e)
            return ConnectivityStatus.Disconnected(
                reason = DisconnectionReason.Timeout(
                    url = url,
                    timeoutMillis = config.timeout.inWholeMilliseconds,
                )
            )
        } catch (e: ConnectTimeoutException) {
            logger.error("Connection timeout for $url", e)
            return ConnectivityStatus.Disconnected(
                reason = DisconnectionReason.Timeout(
                    url = url,
                    timeoutMillis = config.timeout.inWholeMilliseconds,
                )
            )
        } catch (e: SocketTimeoutException) {
            logger.error("Socket timeout for $url", e)
            return ConnectivityStatus.Disconnected(
                reason = DisconnectionReason.Timeout(
                    url = url,
                    timeoutMillis = config.timeout.inWholeMilliseconds,
                )
            )
        } catch (e: Exception) {
            logger.error("HTTP check failed for $url", e)
            return ConnectivityStatus.Disconnected(
                reason = DisconnectionReason.NoInternet
            )
        }
    }

    fun observe(): Flow<ConnectivityStatus> = flow {
        while (true) {
            emit(checkOnce())
            delay(config.interval)
        }
    }.distinctUntilChanged().conflate()

    fun close() {
        httpClient.close()
    }
}
