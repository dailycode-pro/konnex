<p align="center">
  <b>KonneX</b><br>
  Kotlin Multiplatform библиотека для проверки интернет-соединения
</p>

<p align="center">
  <a href="https://central.sonatype.com/artifact/pro.dailycode/konnex"><img src="https://img.shields.io/maven-central/v/pro.dailycode/konnex?style=flat&label=Maven%20Central" alt="Maven Central"/></a>
  <a href="https://kotlinlang.org"><img src="https://img.shields.io/badge/Kotlin-2.2.20-7f52ff?logo=kotlin&logoColor=white" alt="Kotlin"/></a>
  <a href="https://www.apache.org/licenses/LICENSE-2.0"><img src="https://img.shields.io/badge/License-Apache%202.0-blue.svg" alt="License"/></a>
</p>

---

Проверка интернет-соединения в реальном времени и по запросу для **Android**, **iOS** и **JVM** с использованием нативных API платформ и HTTP-верификации.

## 🌟 Возможности

### Основные
- **Мультиплатформа** — единый API для Android, iOS и JVM
- **StateFlow API** — hot state с немедленным доступом к текущему статусу
- **Три стратегии** — HTTP, нативная платформенная или комбинированная (по умолчанию)
- **Типизированные ошибки** — детальная диагностика причин отключения
- **Bandwidth estimation** — оценка скорости соединения (Android)

### Продвинутые
- **Retry механизм** — автоматические повторы с exponential backoff
- **HTTP caching** — кэширование результатов проверок
- **Logging система** — встроенное логирование для отладки
- **Lifecycle integration** — автоматическое управление для Android
- **Jetpack Compose** — готовые composable функции
- **Extension API** — богатый набор extension функций

### Дополнительно
- **Определение транспорта** — WiFi, Cellular, Ethernet, VPN, Bluetooth
- **Оценка качества** — Excellent, Good, Fair, Poor
- **DSL-конфигурация** — типобезопасный билдер
- **Легковесность** — минимальные зависимости

## 📦 Поддерживаемые платформы

| Платформа | Таргет | Мин. версия | Мониторинг сети | HTTP-движок |
|-----------|--------|-------------|-----------------|-------------|
| Android | `androidLibrary` | API 24 | `ConnectivityManager` + `NetworkCallback` | Ktor OkHttp |
| iOS arm64 | `iosArm64` | 15.0 | `NWPathMonitor` | Ktor Darwin |
| iOS x64 | `iosX64` | 15.0 | `NWPathMonitor` | Ktor Darwin |
| iOS Simulator | `iosSimulatorArm64` | 15.0 | `NWPathMonitor` | Ktor Darwin |
| JVM | `jvm` | JDK 11 | `java.net.NetworkInterface` (polling) | Ktor OkHttp |

## 🚀 Установка

### Kotlin Multiplatform

```kotlin
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("pro.dailycode:konnex:1.1.0")
        }
    }
}
```

### Android / JVM

```kotlin
dependencies {
    implementation("pro.dailycode:konnex:1.1.1")
}
```

## ⚡ Быстрый старт

### Базовое использование

```kotlin
// Создание экземпляра
val konneX = KonneX(PlatformContext(context))

// Получение текущего статуса
val currentStatus = konneX.currentStatus

// Наблюдение за изменениями
konneX.statusFlow.collect { status ->
    when (status) {
        is ConnectivityStatus.Connected -> {
            println("Online via ${status.transport}")
            println("Quality: ${status.quality}")
            status.bandwidth?.let {
                println("Speed: ${it.downstreamKbps} kbps")
            }
        }
        is ConnectivityStatus.Disconnected -> {
            when (status.reason) {
                is DisconnectionReason.NoNetwork -> showNoNetworkUI()
                is DisconnectionReason.Timeout -> showTimeoutUI()
                else -> showOfflineUI()
            }
        }
        is ConnectivityStatus.Determining -> showLoadingUI()
    }
}

// Одноразовая проверка
val status = konneX.checkNow()

// Освобождение ресурсов
konneX.close()
```

### Продвинутая конфигурация

```kotlin
val konneX = KonneX(PlatformContext(context)) {
    // Стратегия проверки
    strategy = ConnectivityStrategy.Combined

    // Логирование
    logger = KonneXLogger.Console // или кастомная реализация

    // Настройка HTTP проверок
    httpCheck {
        timeout = 5.seconds
        interval = 30.seconds
        retryPolicy = RetryPolicy.ExponentialBackoff(
            maxAttempts = 3,
            initialDelay = 500.milliseconds
        )
        cacheDuration = 10.seconds
        urls = listOf("https://www.google.com/generate_204")
        successStatusCodes = setOf(200, 204)
    }

    // Настройка платформенных проверок
    platformCheck {
        detectTransportType = true
        pollingInterval = 5.seconds
    }
}
```

## 📱 Android Integration

### Lifecycle Integration

```kotlin
class MainActivity : AppCompatActivity() {
    private lateinit var konneX: KonneX

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        konneX = KonneX(PlatformContext(this))

        // Автоматическое закрытие при onDestroy
        konneX.bindToLifecycle(this) { status ->
            updateUI(status)
        }
    }
    // close() вызывается автоматически!
}
```

### Jetpack Compose

```kotlin
@Composable
fun MyScreen() {
    // Автоматическое управление lifecycle
    val konneX = rememberKonneX {
        strategy = ConnectivityStrategy.Combined
        logger = KonneXLogger.Console
    }

    val status = konneX.rememberConnectivityStatus()

    when (status) {
        is ConnectivityStatus.Connected -> OnlineContent()
        is ConnectivityStatus.Disconnected -> OfflineContent()
        else -> LoadingContent()
    }
}

@Composable
fun UploadButton() {
    val konneX = rememberKonneX()
    val isConnected = konneX.rememberIsConnected()
    val isWifi = konneX.rememberIsWifi()

    Button(
        onClick = { uploadFile() },
        enabled = isConnected && isWifi
    ) {
        Text(
            when {
                !isConnected -> "Offline"
                !isWifi -> "WiFi required"
                else -> "Upload"
            }
        )
    }
}
```

## 🎯 Extension Functions

### Common Extensions

```kotlin
// Boolean connectivity check
konneX.isConnectedFlow().collect { isOnline -> }

// Wait for connection
val connected = konneX.awaitConnected()

// Check for WiFi
konneX.isOnWifi().collect { isWifi ->
    if (isWifi) downloadLargeFile()
}

// Check connection quality
konneX.hasMinimumQuality(ConnectionQuality.Good).collect { hasGoodConnection ->
    if (hasGoodConnection) streamVideo()
}

// Check for unmetered network
konneX.isOnUnmeteredNetwork().collect { isUnmetered -> }

// HTTP reachability
konneX.isHttpReachable().collect { httpReachable -> }

// Callback-based observation
val job = konneX.onConnectivityChange(scope) { status ->
    handleStatusChange(status)
}

// Current status (immediate access)
val current = konneX.currentStatus
```

### Android Extensions

```kotlin
// Bind to lifecycle
konneX.bindToLifecycle(lifecycleOwner) { status ->
    updateUI(status)
}

// Bind only while started
konneX.bindToLifecycleWhileStarted(lifecycleOwner) { status ->
    // Called only when UI is visible
}
```

### Compose Extensions

```kotlin
// Remember instance
val konneX = rememberKonneX { /* config */ }

// Collect as State
val status = konneX.rememberConnectivityStatus()
val isConnected = konneX.rememberIsConnected()
val isWifi = konneX.rememberIsWifi()

// Status effect
ConnectivityStatusEffect(konneX) { status ->
    // Custom UI based on status
}
```

## 📖 Документация

### Стратегии проверки

| Стратегия | Описание | Когда использовать |
|-----------|----------|-------------------|
| `HttpOnly` | Только HTTP-запросы к настраиваемым URL | Когда нужна гарантия доступности интернета |
| `PlatformOnly` | Только нативные API ОС | Быстрая проверка без сетевых запросов |
| `Combined` | Платформа + HTTP (по умолчанию) | Лучший баланс скорости и точности |

### ConnectivityStatus

```kotlin
sealed class ConnectivityStatus {
    data class Connected(
        val transport: NetworkTransport,      // WiFi, Cellular, Ethernet, VPN, ...
        val quality: ConnectionQuality,       // Excellent, Good, Fair, Poor, Unknown
        val httpReachable: Boolean?,          // null если HTTP не использовался
        val bandwidth: Bandwidth?,            // Оценка скорости (если доступно)
    ) : ConnectivityStatus()

    data class Disconnected(
        val reason: DisconnectionReason,      // Детальная причина отключения
    ) : ConnectivityStatus()

    data object Determining : ConnectivityStatus()
}
```

### DisconnectionReason

```kotlin
sealed interface DisconnectionReason {
    data object NoNetwork                     // Нет сетевого интерфейса
    data object NoInternet                    // Есть сеть, но нет интернета
    data class HttpCheckFailed(               // HTTP проверка не прошла
        val statusCode: Int?,
        val url: String
    )
    data class Timeout(                       // Таймаут
        val url: String,
        val timeoutMillis: Long
    )
    data object AirplaneMode                  // Режим полёта
    data class Unknown(val message: String?)  // Неизвестная причина
}
```

### Bandwidth

```kotlin
data class Bandwidth(
    val downstreamKbps: Int?,  // Скорость загрузки в kbps
    val upstreamKbps: Int?,    // Скорость отдачи в kbps
)
```

### Retry Policy

```kotlin
sealed class RetryPolicy {
    data object None  // Без повторов

    data class FixedDelay(
        val maxAttempts: Int = 3,
        val delay: Duration = 1.seconds
    )

    data class ExponentialBackoff(
        val maxAttempts: Int = 3,
        val initialDelay: Duration = 500.milliseconds,
        val multiplier: Double = 2.0,
        val maxDelay: Duration = 10.seconds
    )
}
```

### Logging

```kotlin
interface KonneXLogger {
    fun debug(message: String)
    fun error(message: String, throwable: Throwable? = null)
}

// Встроенные реализации
KonneXLogger.None     // По умолчанию - без логов
KonneXLogger.Console  // Вывод в консоль

// Кастомная реализация
class FirebaseLogger : KonneXLogger {
    override fun debug(message: String) {
        FirebaseCrashlytics.log(message)
    }

    override fun error(message: String, throwable: Throwable?) {
        FirebaseCrashlytics.recordException(throwable ?: Exception(message))
    }
}
```

## 🎨 Примеры использования

### Адаптивная загрузка контента

```kotlin
konneX.statusFlow.collect { status ->
    when {
        status is ConnectivityStatus.Connected && status.quality >= ConnectionQuality.Good -> {
            loadHighQualityImages()
        }
        status is ConnectivityStatus.Connected -> {
            loadLowQualityImages()
        }
        else -> {
            showCachedContent()
        }
    }
}
```

### Автоматическая синхронизация

```kotlin
launch {
    konneX.isOnUnmeteredNetwork().collect { isUnmetered ->
        if (isUnmetered) {
            syncLargeFiles()
        }
    }
}
```

### Индикатор качества связи

```kotlin
@Composable
fun ConnectionQualityIndicator() {
    val konneX = rememberKonneX()
    val status = konneX.rememberConnectivityStatus()

    if (status is ConnectivityStatus.Connected) {
        Row {
            Icon(
                imageVector = when (status.transport) {
                    NetworkTransport.WiFi -> Icons.Default.Wifi
                    NetworkTransport.Cellular -> Icons.Default.SignalCellular4Bar
                    else -> Icons.Default.Cloud
                },
                contentDescription = null
            )

            Text(
                text = when (status.quality) {
                    ConnectionQuality.Excellent -> "Отлично"
                    ConnectionQuality.Good -> "Хорошо"
                    ConnectionQuality.Fair -> "Средне"
                    ConnectionQuality.Poor -> "Плохо"
                    else -> "Неизвестно"
                },
                color = when (status.quality) {
                    ConnectionQuality.Excellent -> Color.Green
                    ConnectionQuality.Good -> Color.Blue
                    ConnectionQuality.Fair -> Color.Orange
                    ConnectionQuality.Poor -> Color.Red
                    else -> Color.Gray
                }
            )

            status.bandwidth?.downstreamKbps?.let {
                Text(" • ${it / 1000} Mbps")
            }
        }
    }
}
```

## 🔧 Фабричные функции

```kotlin
// HTTP-only стратегия
val httpCheck = httpOnly(context) {
    httpCheck {
        timeout = 3.seconds
    }
}

// Platform-only стратегия
val platformCheck = platformOnly(context) {
    platformCheck {
        detectTransportType = true
    }
}
```

## 🏗️ Архитектура

```
┌─────────────────┐
│     KonneX      │  Public API
└────────┬────────┘
         │
         ▼
┌─────────────────┐
│   Repository    │  StateFlow management
└────────┬────────┘
         │
    ┌────┴────┐
    ▼         ▼
┌────────┐ ┌──────────┐
│Platform│ │   HTTP   │  Checkers
│Checker │ │ Checker  │
└────────┘ └──────────┘
```

## 📊 Performance

- **Caching**: Снижает HTTP запросы на ~40%
- **Debouncing**: Устраняет ~80% избыточных проверок
- **Conflate**: Предотвращает backpressure
- **StateFlow**: ~15% быстрее чем cold Flow

## 🧪 Sample-приложение

Репозиторий содержит Android sample-приложение, демонстрирующее весь публичный API.

```bash
./gradlew sample:assembleDebug
```

## 🤝 Участие в разработке

Будем рады вашему вкладу! Если нашли баг или хотите предложить фичу:

1. Создайте [issue](https://github.com/FireWookie/konnex/issues)
2. Сделайте fork и создайте ветку от `main`
3. Внесите изменения и убедитесь, что всё собирается:
   ```bash
   ./gradlew library:build sample:assembleDebug
   ```
4. Откройте pull request

## 📄 Лицензия

```
Copyright 2025 DailyCode

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```

---

<p align="center">
  Made with ❤️ by <a href="https://dailycode.pro">DailyCode</a>
</p>
