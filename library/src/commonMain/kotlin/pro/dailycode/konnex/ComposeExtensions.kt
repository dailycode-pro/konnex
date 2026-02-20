package pro.dailycode.konnex

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import pro.dailycode.konnex.domain.model.ConnectivityStatus

/**
 * Provides the platform-specific [PlatformContext] within a Composable.
 *
 * On Android, this returns a context wrapping the current Android Context.
 * On other platforms, this returns a no-argument PlatformContext.
 *
 * @since 1.1.0
 */
@Composable
internal expect fun rememberPlatformContext(): PlatformContext

/**
 * Remembers a [KonneX] instance within a Composable, automatically managing its lifecycle.
 *
 * The instance is created when the Composable enters the composition and closed when it leaves.
 * The configuration is stable across recompositions as long as the keys don't change.
 *
 * Basic usage:
 * ```kotlin
 * @Composable
 * fun MyScreen() {
 *     val konneX = rememberKonneX()
 *     val status by konneX.statusFlow.collectAsState()
 *
 *     when (status) {
 *         is ConnectivityStatus.Connected -> Text("Online")
 *         is ConnectivityStatus.Disconnected -> Text("Offline")
 *         else -> Text("Checking...")
 *     }
 * }
 * ```
 *
 * Advanced usage with configuration:
 * ```kotlin
 * @Composable
 * fun MyScreen() {
 *     val konneX = rememberKonneX {
 *         strategy = ConnectivityStrategy.Combined
 *         logger = KonneXLogger.Console
 *         httpCheck {
 *             timeout = 5.seconds
 *         }
 *     }
 *
 *     val isConnected by konneX.isConnectedFlow().collectAsState(initial = false)
 *
 *     if (isConnected) {
 *         OnlineContent()
 *     } else {
 *         OfflineContent()
 *     }
 * }
 * ```
 *
 * @param keys Optional keys that trigger recreation of the KonneX instance when changed.
 * @param block Configuration block for KonneX.
 * @return A [KonneX] instance that will be automatically closed on disposal.
 * @since 1.1.0
 */
@Composable
public fun rememberKonneX(
    vararg keys: Any?,
    block: KonneXScope.() -> Unit = {}
): KonneX {
    val platformContext = rememberPlatformContext()

    val konneX = remember(*keys) {
        KonneX(platformContext, block)
    }

    DisposableEffect(konneX) {
        onDispose {
            konneX.close()
        }
    }

    return konneX
}

/**
 * Returns the current [ConnectivityStatus] as Compose [State].
 *
 * The state will automatically update when connectivity changes, triggering recomposition.
 *
 * Example:
 * ```kotlin
 * @Composable
 * fun ConnectivityIndicator() {
 *     val konneX = rememberKonneX()
 *     val status = konneX.rememberConnectivityStatus()
 *
 *     when (status) {
 *         is ConnectivityStatus.Connected -> {
 *             Icon(Icons.Default.Wifi, contentDescription = "Connected")
 *             Text("${status.transport} - ${status.quality}")
 *         }
 *         is ConnectivityStatus.Disconnected -> {
 *             Icon(Icons.Default.WifiOff, contentDescription = "Disconnected")
 *             Text(status.reason.toString())
 *         }
 *         is ConnectivityStatus.Determining -> {
 *             CircularProgressIndicator()
 *         }
 *     }
 * }
 * ```
 *
 * @return The current connectivity status as Compose State.
 * @since 1.1.0
 */
@Composable
public fun KonneX.rememberConnectivityStatus(): ConnectivityStatus {
    return statusFlow.collectAsState().value
}

/**
 * Returns whether the device is currently connected to the internet as Compose [State].
 *
 * Example:
 * ```kotlin
 * @Composable
 * fun UploadButton() {
 *     val konneX = rememberKonneX()
 *     val isConnected = konneX.rememberIsConnected()
 *
 *     Button(
 *         onClick = { uploadFile() },
 *         enabled = isConnected
 *     ) {
 *         Text(if (isConnected) "Upload" else "Offline")
 *     }
 * }
 * ```
 *
 * @return True if connected, false otherwise.
 * @since 1.1.0
 */
@Composable
public fun KonneX.rememberIsConnected(): Boolean {
    return isConnectedFlow().collectAsState(initial = false).value
}

/**
 * Returns whether the device is connected via WiFi as Compose [State].
 *
 * Example:
 * ```kotlin
 * @Composable
 * fun AutoDownloadSettings() {
 *     val konneX = rememberKonneX()
 *     val isWifi = konneX.rememberIsWifi()
 *
 *     if (isWifi) {
 *         Text("Auto-download enabled on WiFi")
 *         // Start background downloads
 *     } else {
 *         Text("Auto-download disabled on cellular")
 *     }
 * }
 * ```
 *
 * @return True if connected via WiFi, false otherwise.
 * @since 1.1.0
 */
@Composable
public fun KonneX.rememberIsWifi(): Boolean {
    return isOnWifi().collectAsState(initial = false).value
}

/**
 * A simple connectivity status indicator Composable.
 *
 * Displays the current connectivity status with appropriate icons and text.
 * You can customize the appearance by providing your own content lambda.
 *
 * Example with default UI:
 * ```kotlin
 * @Composable
 * fun MyApp() {
 *     Column {
 *         ConnectivityIndicator()
 *         // Your app content
 *     }
 * }
 * ```
 *
 * Example with custom UI:
 * ```kotlin
 * @Composable
 * fun MyApp() {
 *     val konneX = rememberKonneX()
 *
 *     ConnectivityStatusEffect(konneX) { status ->
 *         when (status) {
 *             is ConnectivityStatus.Connected -> {
 *                 Snackbar { Text("Back online!") }
 *             }
 *             is ConnectivityStatus.Disconnected -> {
 *                 Banner { Text("No internet connection") }
 *             }
 *             else -> {}
 *         }
 *     }
 * }
 * ```
 *
 * @param konneX The KonneX instance to observe.
 * @param content Custom content to display based on connectivity status.
 * @since 1.1.0
 */
@Composable
public fun ConnectivityStatusEffect(
    konneX: KonneX,
    content: @Composable (ConnectivityStatus) -> Unit
) {
    val status = konneX.rememberConnectivityStatus()
    content(status)
}
