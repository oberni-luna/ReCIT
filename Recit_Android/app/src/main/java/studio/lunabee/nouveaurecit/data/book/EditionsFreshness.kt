package studio.lunabee.nouveaurecit.data.book

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds

/**
 * `Work.editionsNeedRefresh(at:)`: « Éditions » reads the editions it holds again once a day, not at every visit —
 * a work can have thousands. Their open merge tasks follow the same lifetime, from a date of their own.
 */
object EditionsFreshness {
    private val lifetime: Duration = 1.days

    /** Both in milliseconds; [refreshedAt] is `null` for a work they were never all read for. */
    fun isStale(refreshedAt: Long?, now: Long): Boolean = refreshedAt == null || (now - refreshedAt).milliseconds > lifetime
}
