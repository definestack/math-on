package com.mathtugofwar.app.domain

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class CritterShapeTest {

    @Test
    fun `all seven animals produce a shape`() {
        Animal.entries.forEach { animal ->
            val shape = critterShapeFor(animal, teamColor = Color.Red)
            assertNotNull(shape)
        }
    }

    @Test
    fun `team color only ever changes the neckerchief, never the body`() {
        Animal.entries.forEach { animal ->
            val greenTeam = critterShapeFor(animal, teamColor = Color(0xFF3E7D44))
            val amberTeam = critterShapeFor(animal, teamColor = Color(0xFFD99A2B))
            assertEquals(greenTeam.bodyColor, amberTeam.bodyColor)
            assertEquals(Color(0xFF3E7D44), greenTeam.neckerchiefColor)
            assertEquals(Color(0xFFD99A2B), amberTeam.neckerchiefColor)
        }
    }

    @Test
    fun `fox body color is fixed regardless of team color`() {
        val shape = critterShapeFor(Animal.FOX, teamColor = Color.Blue)
        assertEquals(Color(0xFFE8702B), shape.bodyColor)
    }

    @Test
    fun `bunny body color is fixed regardless of team color`() {
        val shape = critterShapeFor(Animal.BUNNY, teamColor = Color.Blue)
        assertEquals(Color(0xFFC9A876), shape.bodyColor)
    }

    @Test
    fun `bear body color is fixed regardless of team color`() {
        val shape = critterShapeFor(Animal.BEAR, teamColor = Color.Blue)
        assertEquals(Color(0xFF8A5A3C), shape.bodyColor)
    }

    @Test
    fun `raccoon body color is fixed regardless of team color`() {
        val shape = critterShapeFor(Animal.RACCOON, teamColor = Color.Blue)
        assertEquals(Color(0xFF8A8678), shape.bodyColor)
    }

    @Test
    fun `chipmunk body color is fixed regardless of team color`() {
        val shape = critterShapeFor(Animal.CHIPMUNK, teamColor = Color.Blue)
        assertEquals(Color(0xFFCF9A5C), shape.bodyColor)
    }

    @Test
    fun `koala body color is fixed regardless of team color`() {
        val shape = critterShapeFor(Animal.KOALA, teamColor = Color.Blue)
        assertEquals(Color(0xFF9A9A9A), shape.bodyColor)
    }

    @Test
    fun `penguin body color is fixed regardless of team color`() {
        val shape = critterShapeFor(Animal.PENGUIN, teamColor = Color.Blue)
        assertEquals(Color(0xFF2A2A2A), shape.bodyColor)
    }
}
