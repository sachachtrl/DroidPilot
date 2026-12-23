package io.github.sachachtrl.droidpilot.integrations.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import io.github.sachachtrl.droidpilot.core.Reading
import io.github.sachachtrl.droidpilot.core.UnavailableReason
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku

enum class ShizukuState {
    NOT_INSTALLED,
    NOT_RUNNING,
    UNSUPPORTED_VERSION,
    PERMISSION_REQUIRED,

    /** The user refused for good; only the Shizuku app can change that. */
    PERMISSION_DENIED,
    READY,
}

/** Optional access to Shizuku. DroidPilot must keep working in every state. */
class ShizukuAccess(context: Context) {
    private val context = context.applicationContext
    private val service = Shizuku.UserServiceArgs(
        ComponentName(this.context, DiagnosticsService::class.java),
    )
        .daemon(false)
        .processNameSuffix("diagnostics")
        .version(
            this.context.packageManager.getPackageInfo(this.context.packageName, 0)
                .longVersionCode.toInt(),
        )
    private val mutex = Mutex()

    private val _state = MutableStateFlow(readState())
    val state = _state.asStateFlow()

    init {
        Shizuku.addBinderReceivedListenerSticky(::refresh)
        Shizuku.addBinderDeadListener(::refresh)
        Shizuku.addRequestPermissionResultListener { _, _ -> refresh() }
    }

    fun refresh() {
        _state.value = readState()
    }

    /** Shizuku shows its own confirmation dialog. */
    fun requestPermission() {
        if (readState() == ShizukuState.PERMISSION_REQUIRED) Shizuku.requestPermission(0)
        refresh()
    }

    internal fun unavailability(): Reading.Unavailable? =
        if (readState() == ShizukuState.READY) {
            null
        } else {
            Reading.Unavailable(UnavailableReason.RESTRICTED)
        }

    /** Starts the privileged service for a single read, then stops it. */
    internal suspend fun read(block: (IDiagnosticsService) -> String): String = mutex.withLock {
        // The user can revoke access at any time, so it is checked before every operation.
        if (readState() != ShizukuState.READY) throw SecurityException("Shizuku")
        val connection = Connection()
        try {
            Shizuku.bindUserService(service, connection)
            val binder = withTimeoutOrNull(START_TIMEOUT_MILLIS) { connection.binder.await() }
                ?: throw IOException("Shizuku did not start the diagnostics service")
            block(IDiagnosticsService.Stub.asInterface(binder))
        } finally {
            // Fails only if Shizuku itself stopped, in which case the service is gone as well.
            runCatching { Shizuku.unbindUserService(service, connection, true) }
        }
    }

    private fun readState(): ShizukuState = try {
        when {
            !Shizuku.pingBinder() ->
                if (isInstalled()) ShizukuState.NOT_RUNNING else ShizukuState.NOT_INSTALLED
            Shizuku.isPreV11() -> ShizukuState.UNSUPPORTED_VERSION
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> ShizukuState.READY
            Shizuku.shouldShowRequestPermissionRationale() -> ShizukuState.PERMISSION_DENIED
            else -> ShizukuState.PERMISSION_REQUIRED
        }
    } catch (_: RuntimeException) {
        ShizukuState.NOT_RUNNING // Shizuku stopped between two calls.
    }

    private fun isInstalled(): Boolean = try {
        context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    private class Connection : ServiceConnection {
        val binder = CompletableDeferred<IBinder>()

        override fun onServiceConnected(name: ComponentName, service: IBinder) {
            binder.complete(service)
        }

        override fun onServiceDisconnected(name: ComponentName) = Unit
    }

    private companion object {
        const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        const val START_TIMEOUT_MILLIS = 15_000L
    }
}
