package com.dpiswitcher

import android.content.Context
import android.content.res.Resources

/** Persistência local (SharedPreferences) da DPI original, última DPI verificada e feedback. */
object DpiStore {
    private const val PREFS = "dpi_switcher"
    private const val KEY_ORIGINAL = "original_dpi"
    private const val KEY_VERIFIED = "verified_dpi"
    private const val KEY_VERIFIED_AT = "verified_at"
    private const val KEY_FB_OK = "feedback_ok"
    private const val KEY_FB_MSG = "feedback_msg"
    private const val KEY_FB_AT = "feedback_at"

    // O valor confirmado pelo `wm` vale por alguns segundos, até a configuração
    // do sistema propagar para este processo.
    private const val VERIFIED_TTL_MS = 15_000L
    private const val FEEDBACK_TTL_MS = 30_000L

    data class Feedback(val ok: Boolean, val message: String)

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Densidade atual segundo o sistema. */
    fun systemDpi(): Int = Resources.getSystem().displayMetrics.densityDpi

    /** Primeira execução: grava a densidade original. Nunca sobrescreve depois. */
    fun ensureOriginalSaved(context: Context) {
        synchronized(this) {
            val p = prefs(context)
            if (!p.contains(KEY_ORIGINAL)) {
                p.edit().putInt(KEY_ORIGINAL, systemDpi()).apply()
            }
        }
    }

    fun original(context: Context): Int = prefs(context).getInt(KEY_ORIGINAL, systemDpi())

    fun rememberVerified(context: Context, dpi: Int) {
        prefs(context).edit()
            .putInt(KEY_VERIFIED, dpi)
            .putLong(KEY_VERIFIED_AT, System.currentTimeMillis())
            .apply()
    }

    /** DPI a exibir: valor recém-confirmado, ou a densidade atual do sistema. */
    fun currentDpi(context: Context): Int {
        val p = prefs(context)
        val at = p.getLong(KEY_VERIFIED_AT, 0L)
        if (at != 0L && System.currentTimeMillis() - at < VERIFIED_TTL_MS) {
            val v = p.getInt(KEY_VERIFIED, -1)
            if (v > 0) return v
        }
        return systemDpi()
    }

    fun saveFeedback(context: Context, ok: Boolean, message: String) {
        prefs(context).edit()
            .putBoolean(KEY_FB_OK, ok)
            .putString(KEY_FB_MSG, message)
            .putLong(KEY_FB_AT, System.currentTimeMillis())
            .apply()
    }

    /** Último resultado, se for recente (a tela é recriada quando a densidade muda). */
    fun recentFeedback(context: Context): Feedback? {
        val p = prefs(context)
        val at = p.getLong(KEY_FB_AT, 0L)
        val msg = p.getString(KEY_FB_MSG, null) ?: return null
        if (at == 0L || System.currentTimeMillis() - at > FEEDBACK_TTL_MS) return null
        return Feedback(p.getBoolean(KEY_FB_OK, false), msg)
    }
}
