@file:JvmName("AndroidComposeExtensionsKt")

package pro.dailycode.konnex

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

@Composable
internal actual fun rememberPlatformContext(): PlatformContext {
    return PlatformContext(LocalContext.current)
}
