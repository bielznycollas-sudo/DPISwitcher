package com.dpiswitcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DpiRulesTest {

    private val shortPx = 1080

    @Test
    fun smallestWidthConversion_isInverse() {
        // 1080 px de lado curto: 384 dp = 450 dpi; maior largura mínima = densidade menor.
        assertEquals(450, DpiRules.densityForSw(shortPx, 384))
        assertEquals(384, DpiRules.swForDensity(shortPx, 450))
        assertEquals(256, DpiRules.densityForSw(shortPx, 675))
        assertTrue(DpiRules.densityForSw(shortPx, 675) < DpiRules.densityForSw(shortPx, 384))
    }

    @Test
    fun parseSw_validRangeOnly() {
        assertEquals(384, DpiRules.parseSw("384", shortPx))
        assertEquals(675, DpiRules.parseSw(" 675 ", shortPx))
        assertNull(DpiRules.parseSw(null, shortPx))
        assertNull(DpiRules.parseSw("abc", shortPx))
        assertNull(DpiRules.parseSw("10", shortPx))
        assertNull(DpiRules.parseSw("99999", shortPx))
    }

    @Test
    fun presets_matchWithTolerance() {
        assertTrue(DpiRules.matchesPreset(384, 384))
        assertTrue(DpiRules.matchesPreset(385, 384))
        assertFalse(DpiRules.matchesPreset(400, 384))
    }

    @Test
    fun fontLevels_perPreset() {
        assertEquals(9, FontScale.LEVEL_FOR_HIGH)
        assertEquals(7, FontScale.LEVEL_FOR_LOW)
        assertEquals(9, FontScale.levelForPreset(675))
        assertEquals(7, FontScale.levelForPreset(384))
        assertNull(FontScale.levelForPreset(500))
        assertEquals("settings put system font_scale 1.50", FontScale.command(9))
    }

    @Test
    fun parseWmDensity_prefersOverride() {
        val out = "Physical density: 420\nOverride density: 384\n"
        assertEquals(384, DpiRules.parseWmDensity(out))
        assertEquals(420, DpiRules.parseWmDensity("Physical density: 420\n"))
        assertNull(DpiRules.parseWmDensity("erro"))
    }

    @Test
    fun parseExecResult_splitsCodeAndOutput() {
        assertEquals(Pair(0, "ok\n"), DpiRules.parseExecResult("0\nok\n"))
        assertEquals(Pair(1, "falhou"), DpiRules.parseExecResult("1\nfalhou"))
        assertEquals(Pair(-1, ""), DpiRules.parseExecResult("lixo"))
    }
}
