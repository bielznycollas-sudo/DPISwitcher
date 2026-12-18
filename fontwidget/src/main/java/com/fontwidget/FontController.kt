package com.fontwidget

import android.content.Context
import kotlin.math.abs

/** Único ponto que altera o tamanho da fonte do sistema (`settings put system font_scale`) via Shizuku. */
object FontController {

    sealed class Result {
        data class Success(val level: Int, val scale: Float) : Result()
        data class Failure(val message: String) : Result()
    }

    // Orçamento curto: o clique no widget roda dentro de goAsync() (~10 s).
    private const val BINDER_WAIT_MS = 2500L
    private const val SERVICE_WAIT_MS = 4500L

    /** Sobe ([delta] = +1) ou desce ([delta] = -1) um nível. Bloqueante: fora da thread principal. */
    @Synchronized
    fun step(context: Context, delta: Int): Result {
        val app = context.applicationContext
        val target = FontStore.currentLevel(app) + delta
        val result = when {
            target < 1 -> Result.Failure(app.getString(R.string.msg_at_min))
            target > FontScale.MAX_LEVEL -> Result.Failure(app.getString(R.string.msg_at_max))
            else -> apply(app, target)
        }
        return finish(app, result)
    }

    private fun finish(app: Context, result: Result): Result {
        FontStore.saveFeedback(app, message(app, result))
        FontWidgetProvider.refreshAll(app)
        return result
    }

    fun message(context: Context, result: Result): String = when (result) {
        is Result.Success -> context.getString(
            R.string.msg_ok, result.level, FontScale.MAX_LEVEL, FontScale.format(result.scale)
        )
        is Result.Failure -> result.message
    }

    private fun apply(app: Context, level: Int): Result {
        try {
            if (!ShizukuClient.isInstalled(app) && !ShizukuClient.awaitBinder(500)) {
                return Result.Failure(app.getString(R.string.err_not_installed))
            }
            if (!ShizukuClient.awaitBinder(BINDER_WAIT_MS)) {
                return Result.Failure(app.getString(R.string.err_not_running))
            }

            // A autorização só é pedida quando uma alteração realmente precisa dela.
            when (ShizukuClient.status(app)) {
                ShizukuClient.Status.READY -> Unit
                ShizukuClient.Status.NEEDS_PERMISSION -> {
                    ShizukuClient.requestPermission()
                    return Result.Failure(app.getString(R.string.err_permission_requested))
                }
                ShizukuClient.Status.PERMISSION_BLOCKED ->
                    return Result.Failure(app.getString(R.string.err_permission_blocked))
                ShizukuClient.Status.NOT_RUNNING ->
                    return Result.Failure(app.getString(R.string.err_not_running))
                ShizukuClient.Status.NOT_INSTALLED ->
                    return Result.Failure(app.getString(R.string.err_not_installed))
            }

            val service = ShizukuClient.getService(SERVICE_WAIT_MS)
                ?: return Result.Failure(app.getString(R.string.err_service))

            val wanted = FontScale.scaleForLevel(level)
            var readBack: Float? = null
            var lastOutput = ""
            for (attempt in 1..3) {
                val put = ShizukuClient.exec(service, FontScale.command(level))
                    ?: return Result.Failure(app.getString(R.string.err_service))
                lastOutput = put.output.trim()
                if (put.exitCode != 0) {
                    return Result.Failure(app.getString(R.string.err_command, lastOutput))
                }
                Thread.sleep(400L)
                // Lê de volta para confirmar que o sistema realmente guardou o valor.
                readBack = ShizukuClient.exec(service, "settings get system font_scale")
                    ?.output?.trim()?.toFloatOrNull()
                if (readBack != null && abs(readBack - wanted) <= 0.011f) break
            }
            if (readBack == null || abs(readBack - wanted) > 0.011f) {
                return Result.Failure(
                    app.getString(R.string.err_not_stored, FontScale.format(wanted), readBack?.toString() ?: "?", lastOutput)
                )
            }
            FontStore.remember(app, level)
            return Result.Success(level, readBack)
        } catch (t: Throwable) {
            return Result.Failure(app.getString(R.string.err_command, t.message.orEmpty()))
        }
    }
}
