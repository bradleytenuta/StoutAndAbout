package com.bradleytenuta.stoutandabout.geofencing

import com.bradleytenuta.stoutandabout.domain.Pub

/**
 * Upbeat, classic Mickey-Mouse style copy spoken by Mr Stout.
 */
object MrStoutCopy {
    fun pubEntryMessage(newlyEnteredPubs: List<Pub>): String? {
        if (newlyEnteredPubs.isEmpty()) return null
        return when (newlyEnteredPubs.size) {
            1 -> "Oh boy! You made it to ${newlyEnteredPubs.first().displayName}!"
            2 -> "Oh boy! You made it to ${newlyEnteredPubs[0].displayName} & ${newlyEnteredPubs[1].displayName}!"
            else -> {
                val names = newlyEnteredPubs.joinToString(", ") { it.displayName }
                "Oh boy! You made it to $names!"
            }
        }
    }
}
