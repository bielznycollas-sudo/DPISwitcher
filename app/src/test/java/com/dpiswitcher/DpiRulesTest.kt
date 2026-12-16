package com.dpiswitcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DpiRulesTest {

    @Test
    fun parseInput_acceptsValidRange() {
        assertEquals(384, DpiRules.parseInput("384"))
        assertEquals(675, DpiRules.parseInput(" 675 "))
        assertEquals(72, DpiRules.parseInput("72"))
        assertEquals(1000, DpiRules.parseInput("1000"))
    }

    @Test
    fun parseInput_rejectsInvalid() {
        assertNull(DpiRules.parseInput(null))
        assertNull(DpiRules.parseInput(""))
        assertNull(DpiRules.parseInput("abc"))
        assertNull(DpiRules.parseInput("71"))
        assertNull(DpiRules.parseInput("1001"))
        assertNull(DpiRules.parseInput("-5"))
    }

    @Test
    fun parseWmDensity_prefersOverride() {
        val out = "Physical density: 420\nOverride density: 384\n"
        assertEquals(384, DpiRules.parseWmDensity(out))
    }

    @Test
    fun parseWmDensity_fallsBackToPhysical() {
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
