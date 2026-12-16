package com.dpiswitcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import rikka.shizuku.Shizuku
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Camada fina sobre a API do Shizuku: estado, autorização e UserService. Chamadas bloqueantes: use fora da thread principal. */
object ShizukuClient {
    const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    const val PERMISSION_REQUEST_CODE = 4242

    enum class Status { NOT_INSTALLED, NOT_RUNNING, NEEDS_PERMISSION, PERMISSION_BLOCKED, READY }

    data class ExecResult(val exitCode: Int, val output: String)

    @Volatile
    private var service: IUserService? = null

    @Volatile
    private var connectLatch: CountDownLatch? = null

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            service = if (binder != null && binder.pingBinder()) IUserService.Stub.asInterface(binder) else null
            connectLatch?.countDown()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service = null
        }
    }

    private val userServiceArgs: Shizuku.UserServiceArgs by lazy {
        Shizuku.UserServiceArgs(ComponentName(BuildConfig.APPLICATION_ID, UserService::class.java.name))
            .daemon(false)
            .processNameSuffix("shell")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)
    }

    @Suppress("DEPRECATION")
    fun isInstalled(context: Context): Boolean = try {
        context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

    fun launchIntent(context: Context): Intent? =
        context.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE)

    private fun binderAlive(): Boolean = try {
        Shizuku.pingBinder()
    } catch (t: Throwable) {
        false
    }

    /** Espera o binder do Shizuku (necessário quando o processo acabou de nascer, ex.: clique no widget). */
    fun awaitBinder(timeoutMs: Long): Boolean {
        if (binderAlive()) return true
        val latch = CountDownLatch(1)
        val listener = Shizuku.OnBinderReceivedListener { latch.countDown() }
        Shizuku.addBinderReceivedListener(listener)
        try {
            latch.await(timeoutMs, TimeUnit.MILLISECONDS)
        } finally {
            Shizuku.removeBinderReceivedListener(listener)
        }
        return binderAlive()
    }

    fun status(context: Context): Status {
        if (!binderAlive()) {
            return if (isInstalled(context)) Status.NOT_RUNNING else Status.NOT_INSTALLED
        }
        return try {
            when {
                Shizuku.isPreV11() -> Status.NOT_RUNNING
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> Status.READY
                Shizuku.shouldShowRequestPermissionRationale() -> Status.PERMISSION_BLOCKED
                else -> Status.NEEDS_PERMISSION
            }
        } catch (t: Throwable) {
            Status.NOT_RUNNING
        }
    }

    /** Pede a autorização ao Shizuku. O resultado chega por OnRequestPermissionResultListener. */
    fun requestPermission() {
        try {
            Shizuku.requestPermission(PERMISSION_REQUEST_CODE)
        } catch (t: Throwable) {
            // Binder indisponível: o estado será refletido por status().
        }
    }

    /** Conecta (ou reaproveita) o UserService que roda com a identidade do Shizuku. */
    @Synchronized
    fun getService(timeoutMs: Long): IUserService? {
        service?.let { if (it.asBinder().pingBinder()) return it }
        service = null

        val latch = CountDownLatch(1)
        connectLatch = latch
        try {
            try {
                Shizuku.unbindUserService(userServiceArgs, connection, false)
            } catch (ignored: Throwable) {
                // Não estava vinculado.
            }
            Shizuku.bindUserService(userServiceArgs, connection)
        } catch (t: Throwable) {
            return null
        }
        latch.await(timeoutMs, TimeUnit.MILLISECONDS)
        return service
    }

    fun exec(service: IUserService, command: String): ExecResult? = try {
        val (code, out) = DpiRules.parseExecResult(service.exec(command))
        ExecResult(code, out)
    } catch (t: Throwable) {
        null
    }
}
