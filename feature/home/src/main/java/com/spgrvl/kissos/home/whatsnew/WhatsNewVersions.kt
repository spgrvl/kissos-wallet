package com.spgrvl.kissos.home.whatsnew

/**
 * Which versions' release notes to show after Kissos starts, newest first.
 *
 * @param available version codes that have release notes in the app
 * @param lastSeen the version whose notes the user last saw, or null if Kissos hasn't recorded one yet
 * @param current this Kissos's version code
 * @param updated whether this install was updated from an older version, rather than freshly installed
 */
internal fun whatsNewVersions(available: Collection<Int>, lastSeen: Int?, current: Int, updated: Boolean): List<Int> {
    val older = available.filter { it <= current }.sortedDescending()
    return when {
        lastSeen != null -> older.filter { it > lastSeen }
        // A fresh install has nothing new to show
        !updated -> emptyList()
        // Updated from a version that didn't record what the user saw: show only the latest notes
        else -> older.take(1)
    }
}
