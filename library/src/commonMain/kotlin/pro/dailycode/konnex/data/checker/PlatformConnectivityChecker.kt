package pro.dailycode.konnex.data.checker

import pro.dailycode.konnex.PlatformContext
import pro.dailycode.konnex.data.config.PlatformCheckConfig
import pro.dailycode.konnex.domain.model.ConnectivityStatus
import kotlinx.coroutines.flow.Flow

internal expect class PlatformConnectivityChecker(
    context: PlatformContext,
    config: PlatformCheckConfig,
) {
    fun observeConnectivity(): Flow<ConnectivityStatus>
    fun currentStatus(): ConnectivityStatus
    fun close()
}
