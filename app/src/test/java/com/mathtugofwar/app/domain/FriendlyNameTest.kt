package com.mathtugofwar.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class FriendlyNameTest {

    @Test
    fun `a friendly name is a capitalized animal and a two-digit number`() {
        val random = Random(42)
        repeat(200) {
            val name = friendlyDeviceName(random)
            val match = Regex("""([A-Z][a-z]+) (\d{2})""").matchEntire(name)
            assertTrue("unexpected name \"$name\"", match != null)
            val animal = match!!.groupValues[1]
            assertTrue("not an app animal: $animal", Animal.entries.any { it.name == animal.uppercase() })
        }
    }

    @Test
    fun `names vary enough that two same-model phones are very unlikely to collide`() {
        val random = Random(7)
        val names = List(200) { friendlyDeviceName(random) }.toSet()
        // 7 animals x 90 numbers = 630 combinations; 200 draws should land on well over 100.
        assertTrue("only ${names.size} distinct names", names.size > 100)
    }

    @Test
    fun `the same seed gives the same name`() {
        assertEquals(friendlyDeviceName(Random(1)), friendlyDeviceName(Random(1)))
    }
}
