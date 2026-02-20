@file:JvmName("JvmComposeExtensionsKt")

package pro.dailycode.konnex

import androidx.compose.runtime.Composable

@Composable
internal actual fun rememberPlatformContext(): PlatformContext {
    return PlatformContext()
}
