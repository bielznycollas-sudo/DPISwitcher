package com.fontwidget

import android.content.Context
import android.content.res.Resources

/** Último valor confirmado e último resultado (para o app e o widget). */
object FontStore {
    private const val PREFS = "font_widget"
    private const val KEY_LEVEL = "verified_level"
    private const val KEY_AT = "verified_at"
    private const val KEY_FB = "feedback"
    private const val KEY_FB_AT = "feedback_at"
    private const val VERIFIED_TTL_MS = 15_000L
    private const val FEEDBACK_TTL_MS = 60_000L

    private fun prefs(c: Context) =
        c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun remember(context: Context, level: Int) {
        prefs(context).edit()
            .putInt(KEY_LEVEL, level)
            .putLong(KEY_AT, System.currentTimeMillis())
            .apply()
    }

    /** Nível atual: o recém-confirmado, ou o deduzido da configuração do sistema. */
    fun currentLevel(context: Context): Int {
        val p = prefs(context)
        val at = p.getLong(KEY_AT, 0L)
        if (at != 0L && System.currentTimeMillis() - at < VERIFIED_TTL_MS) {
            val v = p.getInt(KEY_LEVEL, -1)
            if (v > 0) return v
        }
        return FontScale.levelForScale(Resources.getSystem().configuration.fontScale)
    }

    fun saveFeedback(context: Context, message: String) {
        prefs(context).edit()
            .putString(KEY_FB, message)
            .putLong(KEY_FB_AT, System.currentTimeMillis())
            .apply()
    }

    fun recentFeedback(context: Context): String? {
        val p = prefs(context)
        val at = p.getLong(KEY_FB_AT, 0L)
        if (at == 0L || System.currentTimeMillis() - at > FEEDBACK_TTL_MS) return null
        return p.getString(KEY_FB, null)
    }
}
