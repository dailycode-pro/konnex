package pro.dailycode.konnex.data.repository

import pro.dailycode.konnex.PlatformContext
import pro.dailycode.konnex.data.checker.HttpConnectivityChecker
import pro.dailycode.konnex.data.checker.PlatformConnectivityChecker
import pro.dailycode.konnex.ConnectivityStrategy
import pro.dailycode.konnex.data.config.ConnectivityConfig
import pro.dailycode.konnex.domain.model.ConnectivityStatus
import pro.dailycode.konnex.domain.repository.ConnectivityRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class ConnectivityRepositoryImpl(
    private val context: PlatformContext,
    private val config: ConnectivityConfig,
) : ConnectivityRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val httpChecker: HttpConnectivityChecker? by lazy {
        when (config.strategy) {
            ConnectivityStrategy.HttpOnly, ConnectivityStrategy.Combined ->
                HttpConnectivityChecker(config.httpCheckConfig, config.logger)
            ConnectivityStrategy.PlatformOnly -> null
        }
    }

    private val platformChecker: PlatformConnectivityChecker? by lazy {
        when (config.strategy) {
            ConnectivityStrategy.PlatformOnly, ConnectivityStrategy.Combined ->
                PlatformConnectivityChecker(context, config.platformCheckConfig)
            ConnectivityStrategy.HttpOnly -> null
        }
    }

    private fun observeConnectivity(): Flow<ConnectivityStatus> = when (config.strategy) {
        ConnectivityStrategy.HttpOnly -> httpChecker!!.observe()
        ConnectivityStrategy.PlatformOnly -> platformChecker!!.observeConnectivity()
        ConnectivityStrategy.Combined -> platformChecker!!.observeConnectivity()
            .debounce(500.milliseconds)
            .flatMapLatest { platformStatus ->
                config.logger.debug("Platform connectivity status changed: $platformStatus")
                when (platformStatus) {
                    is ConnectivityStatus.Connected -> {
                        httpChecker!!.observe().flatMapLatest { httpStatus ->
                            val merged = when (httpStatus) {
                                is ConnectivityStatus.Connected -> platformStatus.copy(
                                    httpReachable = true,
                                    quality = httpStatus.quality,
                                )
                                is ConnectivityStatus.Disconnected -> platformStatus.copy(
                                    httpReachable = false,
                                )
                                is ConnectivityStatus.Determining -> platformStatus
                            }
                            config.logger.debug("Merged connectivity status: $merged")
                            flowOf(merged)
                        }
                    }
                    is ConnectivityStatus.Disconnected -> {
                        config.logger.debug("Platform disconnected, skipping HTTP check")
                        flowOf(platformStatus)
                    }
                    is ConnectivityStatus.Determining -> flowOf(platformStatus)
                }
            }.distinctUntilChanged()
    }

    override val connectivityState: StateFlow<ConnectivityStatus> = observeConnectivity()
        .stateIn(
            scope = scope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ConnectivityStatus.Determining
        )

    override suspend fun checkNow(): ConnectivityStatus = when (config.strategy) {
        ConnectivityStrategy.HttpOnly -> httpChecker!!.checkOnce()
        ConnectivityStrategy.PlatformOnly -> platformChecker!!.currentStatus()
        ConnectivityStrategy.Combined -> {
            val platformStatus = platformChecker!!.currentStatus()
            if (platformStatus is ConnectivityStatus.Connected) {
                val httpStatus = httpChecker!!.checkOnce()
                when (httpStatus) {
                    is ConnectivityStatus.Connected -> platformStatus.copy(
                        httpReachable = true,
                        quality = httpStatus.quality,
                    )
                    is ConnectivityStatus.Disconnected -> platformStatus.copy(
                        httpReachable = false,
                    )
                    is ConnectivityStatus.Determining -> platformStatus
                }
            } else {
                platformStatus
            }
        }
    }

    override fun close() {
        config.logger.debug("Closing ConnectivityRepository")
        scope.cancel()
        httpChecker?.close()
        platformChecker?.close()
    }
}
