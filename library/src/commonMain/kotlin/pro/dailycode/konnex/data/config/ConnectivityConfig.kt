package pro.dailycode.konnex.data.config

import pro.dailycode.konnex.ConnectivityStrategy
import pro.dailycode.konnex.KonneXLogger

internal data class ConnectivityConfig(
    val strategy: ConnectivityStrategy = ConnectivityStrategy.Combined,
    val httpCheckConfig: HttpCheckConfig = HttpCheckConfig(),
    val platformCheckConfig: PlatformCheckConfig = PlatformCheckConfig(),
    val logger: KonneXLogger = KonneXLogger.None,
)
