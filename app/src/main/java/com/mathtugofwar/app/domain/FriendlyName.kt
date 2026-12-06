package com.mathtugofwar.app.domain

import kotlin.random.Random

/**
 * A short, kid-friendly name for this phone during pairing, like "Fox 42": one of the app's
 * critters plus a number from 10 to 99, picked fresh on each launch.
 *
 * It is what the other phone sees in its discovered-devices list and in the host's "Connection
 * request" dialog, and the lobby shows it as "You are: ...". Unlike the phone's model name, two
 * siblings' identical phones get different names, so a player can tell their friend's phone apart
 * from a stranger's before tapping Connect.
 */
fun friendlyDeviceName(random: Random = Random.Default): String {
    val animal = Animal.entries[random.nextInt(Animal.entries.size)]
    val number = random.nextInt(10, 100)
    return "${animal.name.lowercase().replaceFirstChar { it.uppercase() }} $number"
}
