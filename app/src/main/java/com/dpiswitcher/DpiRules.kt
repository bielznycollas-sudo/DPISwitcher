package com.dpiswitcher

/** Lógica pura (sem Android) para validar entradas e interpretar a saída do shell. */
object DpiRules {
    const val MIN_DPI = 72
    const val MAX_DPI = 1000
    const val PRESET_LOW = 384
    const val PRESET_HIGH = 675

    /** Converte o texto digitado em DPI válida, ou null se vazio/inválido/fora do intervalo. */
    fun parseInput(text: String?): Int? {
        val value = text?.trim()?.toIntOrNull() ?: return null
        return if (value in MIN_DPI..MAX_DPI) value else null
    }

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
