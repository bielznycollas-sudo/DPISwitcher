package com.fontwidget

import org.junit.Assert.assertEquals
import org.junit.Test

class FontScaleTest {

    @Test
    fun levelForScale_picksNearest() {
        assertEquals(1, FontScale.levelForScale(0.5f))
        assertEquals(4, FontScale.levelForScale(1.0f))
        assertEquals(7, FontScale.levelForScale(1.2f))
        assertEquals(9, FontScale.levelForScale(2.0f))
    }

    @Test
    fun scaleForLevel_isClamped() {
        assertEquals(0.80f, FontScale.scaleForLevel(0), 0.0001f)
        assertEquals(1.50f, FontScale.scaleForLevel(99), 0.0001f)
        assertEquals(9, FontScale.MAX_LEVEL)
    }

    @Test
    fun command_usesDotDecimal() {
        assertEquals("settings put system font_scale 1.20", FontScale.command(7))
    }

    @Test
    fun parseExecResult_splitsCodeAndOutput() {
        assertEquals(Pair(0, "1.2\n"), FontScale.parseExecResult("0\n1.2\n"))
        assertEquals(Pair(-1, ""), FontScale.parseExecResult("lixo"))
    }
}
