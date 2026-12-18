package com.fontwidget

import java.util.Locale
import kotlin.math.abs

/**
 * Os 9 níveis do controle "Tamanho da fonte" (1 = menor, 9 = maior).
 * O número de níveis vem do aparelho; os valores de font_scale são uma estimativa:
 * se algum nível ficar diferente do controle da Samsung, ajuste só esta lista.
 */
object FontScale {
    val SCALES = floatArrayOf(0.80f, 0.85f, 0.90f, 1.00f, 1.10f, 1.15f, 1.20f, 1.30f, 1.50f)
    val MAX_LEVEL = SCALES.size

    fun scaleForLevel(level: Int): Float = SCALES[(level - 1).coerceIn(0, SCALES.size - 1)]

    /** Nível cujo valor é o mais próximo de [scale]. */
    fun levelForScale(scale: Float): Int {
        var best = 0
        for (i in SCALES.indices) {
            if (abs(SCALES[i] - scale) < abs(SCALES[best] - scale)) best = i
        }
        return best + 1
    }

    fun format(scale: Float): String = String.format(Locale.US, "%.2f", scale)

    fun command(level: Int): String = "settings put system font_scale " + format(scaleForLevel(level))

    /** Separa o retorno "<exitCode>\n<saída>" do UserService. */
    fun parseExecResult(raw: String): Pair<Int, String> {
        val nl = raw.indexOf('\n')
        if (nl < 0) return Pair(raw.trim().toIntOrNull() ?: -1, "")
        val code = raw.substring(0, nl).trim().toIntOrNull() ?: -1
        return Pair(code, raw.substring(nl + 1))
    }
}
