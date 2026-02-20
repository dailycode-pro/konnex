package pro.dailycode.konnex.data.engine

import io.ktor.client.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.plugins.*

internal actual fun createHttpClient(): HttpClient = HttpClient(OkHttp) {
    install(HttpTimeout)
    engine {
        config {
            followRedirects(true)
            retryOnConnectionFailure(false)
        }
    }
}
