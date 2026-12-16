package com.dpiswitcher

import android.content.Context

/**
 * Único ponto que altera a densidade do sistema (`wm density`) através do Shizuku.
 * Usado pelo app e pelo widget. Chamadas bloqueantes: sempre fora da thread principal.
 */
object DpiController {

    sealed class Result {
        data class Success(val dpi: Int) : Result()
        data class Failure(val reason: Reason, val detail: String? = null) : Result()
    }

    enum class Reason {
        NOT_INSTALLED,
        NOT_RUNNING,
        PERMISSION_REQUESTED,
        PERMISSION_BLOCKED,
        SERVICE_UNAVAILABLE,
        COMMAND_FAILED,
        INVALID_VALUE
    }

    // Orçamento curto: o clique no widget roda dentro de goAsync() (~10 s).
    private const val BINDER_WAIT_MS = 2500L
    private const val SERVICE_WAIT_MS = 4500L

    @Synchronized
    fun setDpi(context: Context, dpi: Int, restoring: Boolean = false): Result {
        val app = context.applicationContext
        val result = try {
            applyInternal(app, dpi)
        } catch (t: Throwable) {
            Result.Failure(Reason.SERVICE_UNAVAILABLE, t.message)
        }
        DpiStore.saveFeedback(app, result is Result.Success, message(app, result, restoring))
        DpiWidgetProvider.refreshAll(app)
        return result
    }

    fun restoreOriginal(context: Context): Result =
        setDpi(context, DpiStore.original(context), restoring = true)

    private fun applyInternal(app: Context, dpi: Int): Result {
        if (dpi < DpiRules.MIN_DPI || dpi > DpiRules.MAX_DPI) {
            return Result.Failure(Reason.INVALID_VALUE)
        }
        if (!ShizukuClient.isInstalled(app) && !ShizukuClient.awaitBinder(500)) {
            return Result.Failure(Reason.NOT_INSTALLED)
        }
        if (!ShizukuClient.awaitBinder(BINDER_WAIT_MS)) {
            return Result.Failure(Reason.NOT_RUNNING)
        }

        // A autorização só é pedida aqui, quando uma alteração realmente precisa dela.
        when (ShizukuClient.status(app)) {
            ShizukuClient.Status.READY -> Unit
            ShizukuClient.Status.NEEDS_PERMISSION -> {
                ShizukuClient.requestPermission()
                return Result.Failure(Reason.PERMISSION_REQUESTED)
            }
            ShizukuClient.Status.PERMISSION_BLOCKED -> return Result.Failure(Reason.PERMISSION_BLOCKED)
            ShizukuClient.Status.NOT_RUNNING -> return Result.Failure(Reason.NOT_RUNNING)
            ShizukuClient.Status.NOT_INSTALLED -> return Result.Failure(Reason.NOT_INSTALLED)
        }

        val service = ShizukuClient.getService(SERVICE_WAIT_MS)
            ?: return Result.Failure(Reason.SERVICE_UNAVAILABLE)

        val set = ShizukuClient.exec(service, "wm density $dpi")
            ?: return Result.Failure(Reason.SERVICE_UNAVAILABLE)
        if (set.exitCode != 0) {
            return Result.Failure(Reason.COMMAND_FAILED, set.output.trim())
        }

        // Confirma lendo de volta o valor efetivo no sistema.
        val effective = ShizukuClient.exec(service, "wm density")
            ?.let { DpiRules.parseWmDensity(it.output) }
        if (effective != null && effective != dpi) {
            return Result.Failure(Reason.COMMAND_FAILED, "efetivo=$effective, pedido=$dpi")
        }

        DpiStore.rememberVerified(app, dpi)
        return Result.Success(dpi)
    }

    fun message(context: Context, result: Result, restoring: Boolean = false): String = when (result) {
        is Result.Success ->
            if (restoring) context.getString(R.string.msg_restored, result.dpi)
            else context.getString(R.string.msg_applied, result.dpi)
        is Result.Failure -> when (result.reason) {
            Reason.NOT_INSTALLED -> context.getString(R.string.err_not_installed)
            Reason.NOT_RUNNING -> context.getString(R.string.err_not_running)
            Reason.PERMISSION_REQUESTED -> context.getString(R.string.err_permission_requested)
            Reason.PERMISSION_BLOCKED -> context.getString(R.string.err_permission_blocked)
            Reason.SERVICE_UNAVAILABLE -> context.getString(R.string.err_service)
            Reason.COMMAND_FAILED -> context.getString(R.string.err_command, result.detail.orEmpty())
            Reason.INVALID_VALUE -> context.getString(R.string.err_invalid, DpiRules.MIN_DPI, DpiRules.MAX_DPI)
        }
    }
}
