package pro.dailycode.konnex.data.engine

import io.ktor.client.*
import io.ktor.client.engine.darwin.*
import io.ktor.client.plugins.*

internal actual fun createHttpClient(): HttpClient = HttpClient(Darwin) {
    install(HttpTimeout)
    engine {
        configureRequest {
            setAllowsCellularAccess(true)
        }
    }
}
