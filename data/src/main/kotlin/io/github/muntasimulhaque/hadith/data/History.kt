package io.github.muntasimulhaque.hadith.data

import io.github.muntasimulhaque.hadith.core.Reference

/** How many of the reader's last places the app keeps. */
const val HISTORY_CAP = 20

/**
 * The reader's recent places, newest first: the reference they just settled
 * on, then the rest, with a re-read moved to the front and the oldest dropped
 * at the cap. The current first item is returned untouched, so an offset save
 * on the same page does not rewrite the list (owner decision, 0.7).
 */
fun historyAfter(
    current: List<Reference>,
    reference: Reference,
    cap: Int = HISTORY_CAP,
): List<Reference> {
    if (current.firstOrNull() == reference) return current
    return (listOf(reference) + current.filter { it != reference }).take(cap.coerceAtLeast(1))
}
