package com.dpiswitcher

import java.util.Locale

/**
 * Níveis do controle "Tamanho da fonte" (9 posições, do menor ao maior, como na tela de
 * Configurações → Tela → Tamanho e estilo da fonte).
 *
 * ATENÇÃO: o número de níveis (9) vem da tela do aparelho; os VALORES de font_scale abaixo
 * são uma estimativa. Se algum nível ficar diferente do slider da Samsung, ajuste só esta lista.
 */
object FontScale {
    val SCALES = floatArrayOf(0.80f, 0.85f, 0.90f, 1.00f, 1.10f, 1.15f, 1.20f, 1.30f, 1.50f)

    /** Níveis contados a partir de 1 (1 = menor, 9 = maior). */
    val MAX_LEVEL = SCALES.size
    val LEVEL_FOR_HIGH = MAX_LEVEL          // 675 dp: fonte no máximo
    const val LEVEL_FOR_LOW = 7             // 384 dp: 7º nível

    /** Nível de fonte associado a uma predefinição, ou null (valor personalizado não mexe na fonte). */
    fun levelForPreset(sw: Int): Int? = when (sw) {
        DpiRules.PRESET_HIGH -> LEVEL_FOR_HIGH
        DpiRules.PRESET_LOW -> LEVEL_FOR_LOW
        else -> null
    }

    fun scaleForLevel(level: Int): Float = SCALES[(level - 1).coerceIn(0, SCALES.size - 1)]

    fun command(level: Int): String =
        "settings put system font_scale " + String.format(Locale.US, "%.2f", scaleForLevel(level))
}
