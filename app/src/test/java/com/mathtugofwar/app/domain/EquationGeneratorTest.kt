package com.mathtugofwar.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EquationGeneratorTest {

    @Test
    fun `sprout equations use add or subtract within 10 with non-negative answers`() {
        val gen = EquationGenerator()
        repeat(500) {
            val eq = gen.next(DifficultyTier.SPROUT)
            assertTrue(eq.operand1 in 0..10 && eq.operand2 in 0..10)
            assertTrue(eq.operator1 == Operator.ADD || eq.operator1 == Operator.SUBTRACT)
            assertTrue(eq.answer in 0..10)
            assertNull(eq.operator2)
        }
    }

    @Test
    fun `sapling subtraction never goes negative and sums stay within 100`() {
        val gen = EquationGenerator()
        repeat(500) {
            val eq = gen.next(DifficultyTier.SAPLING)
            assertTrue(eq.answer in 0..100)
        }
    }

    @Test
    fun `timber division always divides evenly with divisor 1 to 12`() {
        val gen = EquationGenerator()
        repeat(500) {
            val eq = gen.next(DifficultyTier.TIMBER)
            if (eq.operator1 == Operator.DIVIDE) {
                assertTrue(eq.operand2 in 1..12)
                assertEquals(eq.operand1, eq.answer * eq.operand2)
            }
            if (eq.operator1 == Operator.MULTIPLY) {
                assertTrue(eq.operand1 in 1..12 && eq.operand2 in 1..12)
            }
        }
    }

    @Test
    fun `forest equations never go negative, divisions are exact, two-step results are exact integers`() {
        val gen = EquationGenerator()
        repeat(500) {
            val eq = gen.next(DifficultyTier.FOREST)
            assertTrue(eq.answer >= 0)
            if (eq.operator1 == Operator.DIVIDE) {
                assertTrue(eq.operand2 != 0)
                assertEquals(eq.operand1, eq.answer * eq.operand2)
            }
            if (eq.operator2 != null) {
                assertNotNull(eq.operand3)
            }
        }
    }

    @Test
    fun `generator avoids repeating the immediately preceding equation`() {
        val gen = EquationGenerator()
        val first = gen.next(DifficultyTier.SPROUT)
        val second = gen.next(DifficultyTier.SPROUT, recentHistory = listOf(first))
        assertNotEquals(first, second)
    }
}
