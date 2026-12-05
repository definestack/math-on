package com.mathtugofwar.app.domain

import kotlin.random.Random

/**
 * Generates [Equation]s whose shape and number ranges are scaled to a
 * [DifficultyTier].
 */
class EquationGenerator(private val random: Random = Random.Default) {

    /**
     * Produces the next equation for [tier].
     *
     * If [recentHistory] is non-empty and the freshly generated equation is
     * identical to the last entry in [recentHistory], a single replacement
     * equation is generated so the same equation doesn't appear twice in a
     * row.
     */
    fun next(tier: DifficultyTier, recentHistory: List<Equation> = emptyList()): Equation {
        val equation = generate(tier)
        return if (recentHistory.isNotEmpty() && equation == recentHistory.last()) {
            generate(tier)
        } else {
            equation
        }
    }

    private fun generate(tier: DifficultyTier): Equation = when (tier) {
        DifficultyTier.SPROUT -> generateAddSubtract(max = 10)
        DifficultyTier.SAPLING -> generateAddSubtract(max = 100)
        DifficultyTier.TIMBER -> generateMultiplyDivide()
        DifficultyTier.FOREST -> generateForest()
    }

    /** Sprout/Sapling shape: add or subtract, never leaving `0..max`. */
    private fun generateAddSubtract(max: Int): Equation {
        val operand1 = randomInt(0, max)
        return if (random.nextBoolean()) {
            val operand2 = randomInt(0, max - operand1)
            Equation(operand1, Operator.ADD, operand2, answer = operand1 + operand2)
        } else {
            val operand2 = randomInt(0, operand1)
            Equation(operand1, Operator.SUBTRACT, operand2, answer = operand1 - operand2)
        }
    }

    /** Timber shape: multiply or divide, both bounded to the 1..12 times table. */
    private fun generateMultiplyDivide(): Equation {
        return if (random.nextBoolean()) {
            val operand1 = randomInt(1, 12)
            val operand2 = randomInt(1, 12)
            Equation(operand1, Operator.MULTIPLY, operand2, answer = operand1 * operand2)
        } else {
            val divisor = randomInt(1, 12)
            val quotient = randomInt(1, 12)
            Equation(divisor * quotient, Operator.DIVIDE, divisor, answer = quotient)
        }
    }

    /**
     * Forest shape: any operator at Sapling (add/subtract) or Timber
     * (multiply/divide) sized ranges, optionally chained with a second
     * add/subtract step. Every value along the way stays non-negative.
     */
    private fun generateForest(): Equation {
        val first = when (Operator.entries.random(random)) {
            Operator.ADD -> {
                val operand1 = randomInt(0, 100)
                val operand2 = randomInt(0, 100 - operand1)
                Triple(operand1, Operator.ADD, operand2) to (operand1 + operand2)
            }
            Operator.SUBTRACT -> {
                val operand1 = randomInt(0, 100)
                val operand2 = randomInt(0, operand1)
                Triple(operand1, Operator.SUBTRACT, operand2) to (operand1 - operand2)
            }
            Operator.MULTIPLY -> {
                val operand1 = randomInt(1, 12)
                val operand2 = randomInt(1, 12)
                Triple(operand1, Operator.MULTIPLY, operand2) to (operand1 * operand2)
            }
            Operator.DIVIDE -> {
                val divisor = randomInt(1, 12)
                val quotient = randomInt(1, 12)
                Triple(divisor * quotient, Operator.DIVIDE, divisor) to quotient
            }
        }
        val (operand1, operator1, operand2) = first.first
        val intermediate = first.second

        // A second step is never chained onto a division: the exact-division
        // invariant is checked against the equation's final `answer`, so
        // division must remain the equation's only (and therefore last) step.
        val second = if (operator1 == Operator.DIVIDE) null else maybeSecondStep(intermediate)
        return Equation(
            operand1 = operand1,
            operator1 = operator1,
            operand2 = operand2,
            operator2 = second?.first,
            operand3 = second?.second,
            answer = second?.third ?: intermediate,
        )
    }

    /**
     * With ~50% probability, chains an ADD/SUBTRACT second step onto
     * [intermediate]. Re-rolls the operator/operand pair until the final
     * result stays non-negative.
     */
    private fun maybeSecondStep(intermediate: Int): Triple<Operator, Int, Int>? {
        if (!random.nextBoolean()) return null
        while (true) {
            val operator2 = if (random.nextBoolean()) Operator.ADD else Operator.SUBTRACT
            val operand3 = randomInt(1, 20)
            val final = if (operator2 == Operator.ADD) intermediate + operand3 else intermediate - operand3
            if (final >= 0) return Triple(operator2, operand3, final)
        }
    }

    /** Inclusive random integer in `[min, max]`. */
    private fun randomInt(min: Int, max: Int): Int = random.nextInt(min, max + 1)
}
