package com.dpiswitcher

import android.content.Context

/**
 * Único ponto que altera a densidade do sistema (`wm density`) e, nas predefinições,
 * o tamanho da fonte (`settings put system font_scale`) através do Shizuku.
 * Usado pelo app e pelo widget. Chamadas bloqueantes: sempre fora da thread principal.
 */
object DpiController {

    sealed class Result {
        /** [density] é a densidade (dpi) efetivamente aplicada. */
        data class Success(val density: Int, val fontScale: Float? = null) : Result()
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

    /**
     * Aplica uma largura mínima (dp). Para as predefinições 384/675 também ajusta o tamanho
     * da fonte; para valores personalizados a fonte não é alterada.
     */
    @Synchronized
    fun setSmallestWidth(context: Context, sw: Int): Result {
        val app = context.applicationContext
        val shortPx = ScreenInfo.shortSidePx(app)
        val result = if (sw !in DpiRules.swRange(shortPx)) {
            Result.Failure(Reason.INVALID_VALUE)
        } else {
            run(app, DpiRules.densityForSw(shortPx, sw), FontScale.levelForPreset(sw))
        }
        return finish(app, result, restoring = false)
    }

    /** Restaura a densidade original salva na primeira execução. */
    @Synchronized
    fun restoreOriginal(context: Context): Result {
        val app = context.applicationContext
        return finish(app, run(app, DpiStore.original(app), null), restoring = true)
    }

    private fun run(app: Context, density: Int, fontLevel: Int?): Result =
        try {
            applyInternal(app, density, fontLevel)
        } catch (t: Throwable) {
            Result.Failure(Reason.SERVICE_UNAVAILABLE, t.message)
        }

    private fun finish(app: Context, result: Result, restoring: Boolean): Result {
        DpiStore.saveFeedback(app, result is Result.Success, message(app, result, restoring))
        DpiWidgetProvider.refreshAll(app)
        return result
    }

    private fun applyInternal(app: Context, density: Int, fontLevel: Int?): Result {
        if (density < DpiRules.MIN_DPI || density > DpiRules.MAX_DPI) {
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

        val set = ShizukuClient.exec(service, "wm density $density")
            ?: return Result.Failure(Reason.SERVICE_UNAVAILABLE)
        if (set.exitCode != 0) {
            return Result.Failure(Reason.COMMAND_FAILED, set.output.trim())
        }

        // Confirma lendo de volta o valor efetivo no sistema.
        val effective = ShizukuClient.exec(service, "wm density")
            ?.let { DpiRules.parseWmDensity(it.output) }
        if (effective != null && effective != density) {
            return Result.Failure(Reason.COMMAND_FAILED, "efetivo=$effective, pedido=$density")
        }
        DpiStore.rememberVerified(app, density)

        if (fontLevel != null) {
            val wanted = FontScale.scaleForLevel(fontLevel)
            var readBack: Float? = null
            var lastOutput = ""
            // A troca de densidade reconfigura o sistema; espera um pouco e grava de novo
            // se o valor não ficar (até 3 tentativas).
            for (attempt in 1..3) {
                Thread.sleep(if (attempt == 1) 600L else 900L)
                val put = ShizukuClient.exec(service, FontScale.command(fontLevel))
                    ?: return Result.Failure(Reason.SERVICE_UNAVAILABLE)
                lastOutput = put.output.trim()
                if (put.exitCode != 0) {
                    return Result.Failure(Reason.COMMAND_FAILED, "fonte: $lastOutput")
                }
                Thread.sleep(300L)
                // Lê de volta para confirmar que o sistema realmente guardou o valor.
                readBack = ShizukuClient.exec(service, "settings get system font_scale")
                    ?.output?.trim()?.toFloatOrNull()
                if (readBack != null && kotlin.math.abs(readBack - wanted) <= 0.011f) break
            }
            if (readBack == null || kotlin.math.abs(readBack - wanted) > 0.011f) {
                return Result.Failure(
                    Reason.COMMAND_FAILED,
                    "fonte: pedido $wanted, lido $readBack. $lastOutput"
                )
            }
            return Result.Success(density, readBack)
        }
        return Result.Success(density)
    }

    fun message(context: Context, result: Result, restoring: Boolean = false): String = when (result) {
        is Result.Success -> {
            val sw = ScreenInfo.swForDensity(context, result.density)
            if (restoring) context.getString(R.string.msg_restored, sw)
            else if (result.fontScale != null) {
                context.getString(R.string.msg_applied_font, sw, String.format(java.util.Locale.US, "%.2f", result.fontScale))
            } else context.getString(R.string.msg_applied, sw)
        }
        is Result.Failure -> when (result.reason) {
            Reason.NOT_INSTALLED -> context.getString(R.string.err_not_installed)
            Reason.NOT_RUNNING -> context.getString(R.string.err_not_running)
            Reason.PERMISSION_REQUESTED -> context.getString(R.string.err_permission_requested)
            Reason.PERMISSION_BLOCKED -> context.getString(R.string.err_permission_blocked)
            Reason.SERVICE_UNAVAILABLE -> context.getString(R.string.err_service)
            Reason.COMMAND_FAILED -> context.getString(R.string.err_command, result.detail.orEmpty())
            Reason.INVALID_VALUE -> {
                val range = DpiRules.swRange(ScreenInfo.shortSidePx(context))
                context.getString(R.string.err_invalid, range.first, range.last)
            }
        }
    }
}
