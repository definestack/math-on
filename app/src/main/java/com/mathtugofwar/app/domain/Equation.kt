package com.mathtugofwar.app.domain

/** The arithmetic operators an [Equation] can use. */
enum class Operator { ADD, SUBTRACT, MULTIPLY, DIVIDE }

/**
 * A single math equation to present to a player.
 *
 * Most tiers produce a one-step equation (`operand1 operator1 operand2`).
 * Forest-tier equations may chain a second step
 * (`(operand1 operator1 operand2) operator2 operand3`), in which case
 * [operator2] and [operand3] are both non-null.
 */
data class Equation(
    val operand1: Int,
    val operator1: Operator,
    val operand2: Int,
    val operator2: Operator? = null,
    val operand3: Int? = null,
    val answer: Int,
)
