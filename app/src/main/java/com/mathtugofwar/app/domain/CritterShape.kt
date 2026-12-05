package com.mathtugofwar.app.domain

import androidx.compose.ui.graphics.Color

/** The shape of a critter's ears. */
enum class EarShape {
    POINTY_BLACK_TIPS,
    LONG_FLOPPY_PINK_INNER,
    ROUND,
    SMALL_ROUND,
    LARGE_ROUND_FLUFFY,
    NONE,
}

/** The shape of a critter's tail, when it has a visible one. */
enum class TailShape {
    BUSHY,
    COTTON_BALL,
    STUBBY,
    RINGED,
}

/** The style a critter's eyes are drawn in. [STAR] is used for the result screen's winner. */
enum class EyeStyle {
    NORMAL,
    STAR,
}

/** A small, named visual detail that makes a critter recognizable as its species. */
sealed class FeatureSpec {
    data class MuzzlePatch(val color: Color) : FeatureSpec()
    data object BuckTeeth : FeatureSpec()
    data object EyeMask : FeatureSpec()
    data class BackStripes(val count: Int) : FeatureSpec()
    data object PuffedCheeks : FeatureSpec()
    data object BigNose : FeatureSpec()
    data class BellyPatch(val color: Color) : FeatureSpec()
    data class Beak(val color: Color) : FeatureSpec()
}

/**
 * The fixed geometry and coloring describing how one [Animal] should be drawn.
 *
 * [bodyColor] is a per-species constant and is never derived from a team's color: kids wanted
 * species identity preserved regardless of which team a critter is assigned to. A team's color
 * only ever appears in [neckerchiefColor].
 */
data class CritterShape(
    val bodyColor: Color,
    val earShape: EarShape,
    val tailShape: TailShape?,
    val neckerchiefColor: Color,
    val features: List<FeatureSpec>,
    val eyeStyle: EyeStyle = EyeStyle.NORMAL,
)

private val TAN_MUZZLE = Color(0xFFD2B48C)
private val ORANGE_BEAK = Color(0xFFFF8C00)

/** Builds the fixed [CritterShape] for [animal], wearing a neckerchief in [teamColor]. */
fun critterShapeFor(animal: Animal, teamColor: Color): CritterShape = when (animal) {
    Animal.FOX -> CritterShape(
        bodyColor = Color(0xFFE8702B),
        earShape = EarShape.POINTY_BLACK_TIPS,
        tailShape = TailShape.BUSHY,
        neckerchiefColor = teamColor,
        features = listOf(FeatureSpec.MuzzlePatch(Color.White)),
    )

    Animal.BUNNY -> CritterShape(
        bodyColor = Color(0xFFC9A876),
        earShape = EarShape.LONG_FLOPPY_PINK_INNER,
        tailShape = TailShape.COTTON_BALL,
        neckerchiefColor = teamColor,
        features = listOf(FeatureSpec.BuckTeeth),
    )

    Animal.BEAR -> CritterShape(
        bodyColor = Color(0xFF8A5A3C),
        earShape = EarShape.ROUND,
        tailShape = TailShape.STUBBY,
        neckerchiefColor = teamColor,
        features = listOf(FeatureSpec.MuzzlePatch(TAN_MUZZLE)),
    )

    Animal.RACCOON -> CritterShape(
        bodyColor = Color(0xFF8A8678),
        earShape = EarShape.SMALL_ROUND,
        tailShape = TailShape.RINGED,
        neckerchiefColor = teamColor,
        features = listOf(FeatureSpec.EyeMask),
    )

    Animal.CHIPMUNK -> CritterShape(
        bodyColor = Color(0xFFCF9A5C),
        earShape = EarShape.SMALL_ROUND,
        tailShape = TailShape.BUSHY,
        neckerchiefColor = teamColor,
        features = listOf(FeatureSpec.BackStripes(count = 2), FeatureSpec.PuffedCheeks),
    )

    Animal.KOALA -> CritterShape(
        bodyColor = Color(0xFF9A9A9A),
        earShape = EarShape.LARGE_ROUND_FLUFFY,
        tailShape = null,
        neckerchiefColor = teamColor,
        features = listOf(FeatureSpec.BigNose),
    )

    Animal.PENGUIN -> CritterShape(
        bodyColor = Color(0xFF2A2A2A),
        earShape = EarShape.NONE,
        tailShape = null,
        neckerchiefColor = teamColor,
        features = listOf(FeatureSpec.BellyPatch(Color.White), FeatureSpec.Beak(ORANGE_BEAK)),
    )
}
