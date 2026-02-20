package pro.dailycode.konnex.data.checker

import pro.dailycode.konnex.PlatformContext
import pro.dailycode.konnex.data.config.PlatformCheckConfig
import pro.dailycode.konnex.domain.model.ConnectionQuality
import pro.dailycode.konnex.domain.model.ConnectivityStatus
import pro.dailycode.konnex.domain.model.DisconnectionReason
import pro.dailycode.konnex.domain.model.NetworkTransport
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import platform.Network.*

internal actual class PlatformConnectivityChecker actual constructor(
    private val context: PlatformContext,
    private val config: PlatformCheckConfig,
) {
    private var monitor: nw_path_monitor_t? = null

    actual fun observeConnectivity(): Flow<ConnectivityStatus> = callbackFlow {
        val pathMonitor = nw_path_monitor_create()
        monitor = pathMonitor

        nw_path_monitor_set_update_handler(pathMonitor) { path ->
            val status = mapPath(path)
            trySend(status)
        }

        nw_path_monitor_set_queue(
            pathMonitor,
            platform.darwin.dispatch_get_main_queue(),
        )
        nw_path_monitor_start(pathMonitor)

        awaitClose {
            nw_path_monitor_cancel(pathMonitor)
            monitor = null
        }
    }.distinctUntilChanged()

    actual fun currentStatus(): ConnectivityStatus {
        // On iOS, we rely on the monitor; return Determining if not yet observed
        return ConnectivityStatus.Determining
    }

    actual fun close() {
        monitor?.let { nw_path_monitor_cancel(it) }
        monitor = null
    }

    private fun mapPath(path: nw_path_t): ConnectivityStatus {
        val status = nw_path_get_status(path)

        return when (status) {
            nw_path_status_satisfied, nw_path_status_satisfiable -> {
                val transport = if (config.detectTransportType) {
                    when {
                        nw_path_uses_interface_type(path, nw_interface_type_wifi) -> NetworkTransport.WiFi
                        nw_path_uses_interface_type(path, nw_interface_type_cellular) -> NetworkTransport.Cellular
                        nw_path_uses_interface_type(path, nw_interface_type_wired) -> NetworkTransport.Ethernet
                        else -> NetworkTransport.Other
                    }
                } else {
                    NetworkTransport.Unknown
                }

                val quality = if (nw_path_is_expensive(path)) {
                    ConnectionQuality.Fair
                } else {
                    ConnectionQuality.Good
                }

                ConnectivityStatus.Connected(
                    transport = transport,
                    quality = quality,
                )
            }
            else -> ConnectivityStatus.Disconnected(reason = DisconnectionReason.NoNetwork)
        }
    }
}
