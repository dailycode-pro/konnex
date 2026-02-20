package pro.dailycode.konnex.data.checker

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import pro.dailycode.konnex.PlatformContext
import pro.dailycode.konnex.data.config.PlatformCheckConfig
import pro.dailycode.konnex.domain.model.Bandwidth
import pro.dailycode.konnex.domain.model.ConnectionQuality
import pro.dailycode.konnex.domain.model.ConnectivityStatus
import pro.dailycode.konnex.domain.model.DisconnectionReason
import pro.dailycode.konnex.domain.model.NetworkTransport
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

internal actual class PlatformConnectivityChecker actual constructor(
    private val context: PlatformContext,
    private val config: PlatformCheckConfig,
) {
    private val connectivityManager: ConnectivityManager
        get() = context.context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    actual fun observeConnectivity(): Flow<ConnectivityStatus> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(queryCurrentStatus())
            }

            override fun onLost(network: Network) {
                // Don't blindly report Disconnected — another network (e.g. WiFi)
                // may still be active when cellular is lost, and vice versa.
                trySend(queryCurrentStatus())
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities,
            ) {
                trySend(mapCapabilities(networkCapabilities))
            }
        }

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        connectivityManager.registerNetworkCallback(request, callback)
        trySend(queryCurrentStatus())

        awaitClose {
            connectivityManager.unregisterNetworkCallback(callback)
        }
    }.distinctUntilChanged()

    actual fun currentStatus(): ConnectivityStatus = queryCurrentStatus()

    actual fun close() {
        // No persistent resources to clean up
    }

    private fun queryCurrentStatus(): ConnectivityStatus {
        val network = connectivityManager.activeNetwork
            ?: return ConnectivityStatus.Disconnected(reason = DisconnectionReason.NoNetwork)
        val capabilities = connectivityManager.getNetworkCapabilities(network)
            ?: return ConnectivityStatus.Disconnected(reason = DisconnectionReason.NoNetwork)

        if (!capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
            return ConnectivityStatus.Disconnected(reason = DisconnectionReason.NoInternet)
        }

        return mapCapabilities(capabilities)
    }

    private fun mapCapabilities(capabilities: NetworkCapabilities): ConnectivityStatus {
        val transport = when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkTransport.WiFi
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkTransport.Cellular
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkTransport.Ethernet
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> NetworkTransport.VPN
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> NetworkTransport.Bluetooth
            else -> NetworkTransport.Other
        }

        val quality = when {
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) &&
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) -> ConnectionQuality.Excellent
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) -> ConnectionQuality.Good
            else -> ConnectionQuality.Unknown
        }

        val bandwidth = try {
            val downstreamKbps = capabilities.linkDownstreamBandwidthKbps
            val upstreamKbps = capabilities.linkUpstreamBandwidthKbps
            if (downstreamKbps > 0 || upstreamKbps > 0) {
                Bandwidth(
                    downstreamKbps = downstreamKbps.takeIf { it > 0 },
                    upstreamKbps = upstreamKbps.takeIf { it > 0 },
                )
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }

        return ConnectivityStatus.Connected(
            transport = if (config.detectTransportType) transport else NetworkTransport.Unknown,
            quality = quality,
            bandwidth = bandwidth,
        )
    }
}
