// SPEC §6's first run, written once so the in-memory constructor (P2.2) and migration 1 (P2.4)
// cannot drift into two different seeded states (plan §8.3). Roadmap P2.1.

package com.danielneira.setronomo.data

import com.danielneira.setronomo.domain.Measure

/** The one setlist a first run starts with. */
const val SEED_SETLIST_NAME = "Example list"

/** A seeded song: the three captured values plus the position it is appended at. */
data class SeedSong(val name: String, val bpm: Int, val measure: Measure, val position: Int)

/**
 * Three different measures, so the measure path is exercised before any edit. The seed carries no
 * duration: that is the optional column's own first case (R21, P2.8).
 */
val SEED_SONGS: List<SeedSong> = listOf(
    SeedSong(name = "Song 1", bpm = 120, measure = Measure.FOUR_FOUR, position = 1),
    SeedSong(name = "Song 2", bpm = 100, measure = Measure.THREE_FOUR, position = 2),
    SeedSong(name = "Song 3", bpm = 90, measure = Measure.SIX_EIGHT, position = 3),
)
