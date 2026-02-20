package pro.dailycode.konnex

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import pro.dailycode.konnex.domain.model.ConnectivityStatus

/**
 * Observes connectivity changes within the lifecycle of the given [LifecycleOwner].
 *
 * The [KonneX] instance will be automatically closed when the lifecycle is destroyed.
 * Collections are automatically cancelled when the lifecycle falls below the STARTED state.
 *
 * Example usage in an Activity:
 * ```kotlin
 * class MainActivity : AppCompatActivity() {
 *     private lateinit var konneX: KonneX
 *
 *     override fun onCreate(savedInstanceState: Bundle?) {
 *         super.onCreate(savedInstanceState)
 *
 *         konneX = KonneX(PlatformContext(this))
 *         konneX.bindToLifecycle(this) { status ->
 *             when (status) {
 *                 is ConnectivityStatus.Connected -> showOnlineUI()
 *                 is ConnectivityStatus.Disconnected -> showOfflineUI()
 *                 else -> {}
 *             }
 *         }
 *     }
 * }
 * ```
 *
 * Example usage in a Fragment:
 * ```kotlin
 * class MyFragment : Fragment() {
 *     private lateinit var konneX: KonneX
 *
 *     override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
 *         super.onViewCreated(view, savedInstanceState)
 *
 *         konneX = KonneX(PlatformContext(requireContext()))
 *         konneX.bindToLifecycle(viewLifecycleOwner) { status ->
 *             updateUI(status)
 *         }
 *     }
 * }
 * ```
 *
 * @param owner The [LifecycleOwner] to bind to (e.g., Activity, Fragment).
 * @param onStatusChange Callback invoked for each connectivity status change.
 * @since 1.1.0
 */
public fun KonneX.bindToLifecycle(
    owner: LifecycleOwner,
    onStatusChange: (ConnectivityStatus) -> Unit
) {
    // Observe connectivity in the lifecycle scope
    statusFlow
        .onEach(onStatusChange)
        .launchIn(owner.lifecycleScope)

    // Automatically close when lifecycle is destroyed
    owner.lifecycle.addObserver(object : DefaultLifecycleObserver {
        override fun onDestroy(owner: LifecycleOwner) {
            close()
            owner.lifecycle.removeObserver(this)
        }
    })
}

/**
 * Observes connectivity changes within the lifecycle of the given [LifecycleOwner],
 * but only while the lifecycle is at least STARTED.
 *
 * The [KonneX] instance will be automatically closed when the lifecycle is destroyed.
 *
 * This is useful when you want to avoid processing connectivity changes while the
 * UI is not visible (e.g., when the app is in the background).
 *
 * Example:
 * ```kotlin
 * konneX.bindToLifecycleWhileStarted(this) { status ->
 *     // This will only be called when the Activity/Fragment is started
 *     updateUI(status)
 * }
 * ```
 *
 * @param owner The [LifecycleOwner] to bind to.
 * @param onStatusChange Callback invoked for each connectivity status change while started.
 * @since 1.1.0
 */
public fun KonneX.bindToLifecycleWhileStarted(
    owner: LifecycleOwner,
    onStatusChange: (ConnectivityStatus) -> Unit
) {
    var wasStarted = false

    owner.lifecycle.addObserver(object : DefaultLifecycleObserver {
        override fun onStart(owner: LifecycleOwner) {
            if (!wasStarted) {
                wasStarted = true
                statusFlow
                    .onEach(onStatusChange)
                    .launchIn(owner.lifecycleScope)
            }
        }

        override fun onDestroy(owner: LifecycleOwner) {
            close()
            owner.lifecycle.removeObserver(this)
        }
    })
}
