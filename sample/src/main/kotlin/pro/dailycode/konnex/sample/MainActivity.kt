package pro.dailycode.konnex.sample

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pro.dailycode.konnex.KonneX
import pro.dailycode.konnex.ConnectivityStrategy
import pro.dailycode.konnex.PlatformContext
import pro.dailycode.konnex.awaitConnected
import pro.dailycode.konnex.domain.model.ConnectivityStatus
import pro.dailycode.konnex.httpOnly
import pro.dailycode.konnex.isConnectedFlow
import pro.dailycode.konnex.isOnWifi
import pro.dailycode.konnex.platformOnly
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

class MainActivity : ComponentActivity() {

    private var konneX: KonneX? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        konneX = KonneX(PlatformContext(this)) {
            strategy = ConnectivityStrategy.Combined
            httpCheck {
                timeout = 5.seconds
                interval = 15.seconds
            }
            platformCheck {
                detectTransportType = true
            }
        }

        setContent {
            MaterialTheme {
                KonneXScreen(
                    konneX = konneX!!,
                    platformContext = PlatformContext(this@MainActivity),
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        konneX?.close()
    }
}

@Composable
fun KonneXScreen(konneX: KonneX, platformContext: PlatformContext) {
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<ConnectivityStatus>(ConnectivityStatus.Determining) }
    var isObserving by remember { mutableStateOf(false) }
    var isConnected by remember { mutableStateOf<Boolean?>(null) }
    var isOnWifi by remember { mutableStateOf<Boolean?>(null) }
    var awaitResult by remember { mutableStateOf<String?>(null) }
    var factoryResult by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isObserving) {
        if (isObserving) {
            konneX.statusFlow.collect { status = it }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "KonneX Demo",
                style = MaterialTheme.typography.headlineMedium,
            )

            // --- Status Card ---
            SectionTitle("Status")
            StatusCard(status)

            // --- Core API ---
            SectionTitle("Core API")

            Button(onClick = {
                scope.launch { status = konneX.checkNow() }
            }) {
                Text("checkNow()")
            }

            Button(onClick = { isObserving = !isObserving }) {
                Text(if (isObserving) "Stop statusFlow" else "Start statusFlow")
            }

            // --- Extension: isConnectedFlow ---
            SectionTitle("Extensions")

            Button(onClick = {
                scope.launch {
                    konneX.isConnectedFlow().collect { isConnected = it }
                }
            }) {
                Text("isConnectedFlow()")
            }
            isConnected?.let {
                Text("isConnected: $it", style = MaterialTheme.typography.bodyMedium)
            }

            // --- Extension: isOnWifi ---
            Button(onClick = {
                scope.launch {
                    konneX.isOnWifi().collect { isOnWifi = it }
                }
            }) {
                Text("isOnWifi()")
            }
            isOnWifi?.let {
                Text("isOnWifi: $it", style = MaterialTheme.typography.bodyMedium)
            }

            // --- Extension: awaitConnected ---
            Button(onClick = {
                awaitResult = "Waiting..."
                scope.launch {
                    val connected = konneX.awaitConnected()
                    awaitResult = "Connected! Transport: ${connected.transport}"
                }
            }) {
                Text("awaitConnected()")
            }
            awaitResult?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium)
            }

            // --- Factory Functions ---
            SectionTitle("Factory Functions")

            Button(onClick = {
                scope.launch {
                    val httpCheck = httpOnly(platformContext) {
                        httpCheck { timeout = 3.seconds }
                    }
                    val result = httpCheck.checkNow()
                    factoryResult = "httpOnly: $result"
                    httpCheck.close()
                }
            }) {
                Text("httpOnly()")
            }

            Button(onClick = {
                scope.launch {
                    val platCheck = platformOnly(platformContext)
                    val result = platCheck.checkNow()
                    factoryResult = "platformOnly: $result"
                    platCheck.close()
                }
            }) {
                Text("platformOnly()")
            }

            factoryResult?.let {
                Text(it, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun SectionTitle(title: String) {
    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
fun StatusCard(status: ConnectivityStatus) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = when (status) {
                is ConnectivityStatus.Connected -> MaterialTheme.colorScheme.primaryContainer
                is ConnectivityStatus.Disconnected -> MaterialTheme.colorScheme.errorContainer
                is ConnectivityStatus.Determining -> MaterialTheme.colorScheme.surfaceVariant
            },
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = when (status) {
                    is ConnectivityStatus.Connected -> "Connected"
                    is ConnectivityStatus.Disconnected -> "Disconnected"
                    is ConnectivityStatus.Determining -> "Determining..."
                },
                style = MaterialTheme.typography.titleLarge,
            )

            when (status) {
                is ConnectivityStatus.Connected -> {
                    Text("Transport: ${status.transport}")
                    Text("Quality: ${status.quality}")
                    status.httpReachable?.let {
                        Text("HTTP Reachable: $it")
                    }
                }
                is ConnectivityStatus.Disconnected -> {
                    status.reason?.let { Text("Reason: $it") }
                }
                is ConnectivityStatus.Determining -> {
                    Text("Checking connectivity...")
                }
            }
        }
    }
}
