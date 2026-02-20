package pro.dailycode.konnex.domain.repository

import pro.dailycode.konnex.domain.model.ConnectivityStatus
import kotlinx.coroutines.flow.StateFlow

internal interface ConnectivityRepository {
    val connectivityState: StateFlow<ConnectivityStatus>
    suspend fun checkNow(): ConnectivityStatus
    fun close()
}
