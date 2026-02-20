package pro.dailycode.konnex.data.checker

import pro.dailycode.konnex.PlatformContext
import pro.dailycode.konnex.data.config.PlatformCheckConfig
import pro.dailycode.konnex.domain.model.ConnectionQuality
import pro.dailycode.konnex.domain.model.ConnectivityStatus
import pro.dailycode.konnex.domain.model.DisconnectionReason
import pro.dailycode.konnex.domain.model.NetworkTransport
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import java.net.NetworkInterface

internal actual class PlatformConnectivityChecker actual constructor(
    private val context: PlatformContext,
    private val config: PlatformCheckConfig,
) {

    actual fun observeConnectivity(): Flow<ConnectivityStatus> = flow {
        while (true) {
            emit(queryNetworkStatus())
            delay(config.pollingInterval)
        }
    }.distinctUntilChanged()

    actual fun currentStatus(): ConnectivityStatus = queryNetworkStatus()

    actual fun close() {
        // No persistent resources to clean up
    }

    private fun queryNetworkStatus(): ConnectivityStatus {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            val activeInterface = interfaces.firstOrNull { ni ->
                ni.isUp && !ni.isLoopback && ni.inetAddresses.hasMoreElements()
            }

            if (activeInterface != null) {
                val transport = if (config.detectTransportType) {
                    when {
                        activeInterface.name.startsWith("wlan") ||
                            activeInterface.name.startsWith("en") -> NetworkTransport.WiFi
                        activeInterface.name.startsWith("eth") -> NetworkTransport.Ethernet
                        activeInterface.name.startsWith("rmnet") ||
                            activeInterface.name.startsWith("pdp") -> NetworkTransport.Cellular
                        activeInterface.name.startsWith("tun") ||
                            activeInterface.name.startsWith("tap") -> NetworkTransport.VPN
                        else -> NetworkTransport.Other
                    }
                } else {
                    NetworkTransport.Unknown
                }

                ConnectivityStatus.Connected(
                    transport = transport,
                    quality = ConnectionQuality.Unknown,
                )
            } else {
                ConnectivityStatus.Disconnected(reason = DisconnectionReason.NoNetwork)
            }
        } catch (e: Exception) {
            ConnectivityStatus.Disconnected(reason = DisconnectionReason.Unknown(e.message))
        }
    }
}
