package com.dpiswitcher

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Lógica pura (sem Android).
 *
 * Os valores que o usuário vê (384, 675...) são a LARGURA MÍNIMA em dp ("smallest width"):
 *   sw = menorLadoEmPixels * 160 / densidade
 * Quanto maior a largura mínima, menores ficam os elementos.
 */
object DpiRules {
    const val MIN_DPI = 72
    const val MAX_DPI = 1000

    /** Predefinições (largura mínima em dp). */
    const val PRESET_LOW = 384   // padrão do aparelho
    const val PRESET_HIGH = 675  // modo "PC": elementos menores

    /** Tolerância ao comparar a largura mínima atual com uma predefinição (arredondamento da densidade). */
    private const val MATCH_TOLERANCE = 1

    fun densityForSw(shortSidePx: Int, sw: Int): Int =
        (shortSidePx * 160.0 / sw).roundToInt()

    fun swForDensity(shortSidePx: Int, density: Int): Int =
        (shortSidePx * 160.0 / density).roundToInt()

    /** Intervalo de larguras mínimas cuja densidade resultante fica entre MIN_DPI e MAX_DPI. */
    fun swRange(shortSidePx: Int): IntRange {
        val lo = ceil(shortSidePx * 160.0 / MAX_DPI).toInt()
        val hi = floor(shortSidePx * 160.0 / MIN_DPI).toInt()
        return lo..hi
    }

    /** Converte o texto digitado em largura mínima válida, ou null. */
    fun parseSw(text: String?, shortSidePx: Int): Int? {
        val value = text?.trim()?.toIntOrNull() ?: return null
        return if (value in swRange(shortSidePx)) value else null
    }

    fun matchesPreset(currentSw: Int, presetSw: Int): Boolean =
        kotlin.math.abs(currentSw - presetSw) <= MATCH_TOLERANCE

    /**
     * Interpreta a saída de `wm density`:
     *   Physical density: 420
     *   Override density: 384
     * Retorna a densidade efetiva (override, se existir; senão a física).
     */
    fun parseWmDensity(output: String): Int? {
        val override = Regex("Override density:\\s*(\\d+)").find(output)?.groupValues?.get(1)?.toIntOrNull()
        val physical = Regex("Physical density:\\s*(\\d+)").find(output)?.groupValues?.get(1)?.toIntOrNull()
        return override ?: physical
    }

    /** Separa o retorno "<exitCode>\n<saída>" do UserService. */
    fun parseExecResult(raw: String): Pair<Int, String> {
        val nl = raw.indexOf('\n')
        if (nl < 0) return Pair(raw.trim().toIntOrNull() ?: -1, "")
        val code = raw.substring(0, nl).trim().toIntOrNull() ?: -1
        return Pair(code, raw.substring(nl + 1))
    }
}
