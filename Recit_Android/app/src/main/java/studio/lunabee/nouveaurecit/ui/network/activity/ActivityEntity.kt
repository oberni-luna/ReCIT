package studio.lunabee.nouveaurecit.ui.network.activity

import studio.lunabee.nouveaurecit.data.network.NetworkPopularityEntry
import studio.lunabee.nouveaurecit.data.network.NetworkPopularityKind
import studio.lunabee.nouveaurecit.ui.navigation.BookAnchor
import studio.lunabee.nouveaurecit.ui.navigation.Destination

/** `ActivityEntity`: a work or an author of Activité, scored and named — what À la une and the palmarès draw. */
data class ActivityEntity(
    val kind: NetworkPopularityKind,
    val entry: NetworkPopularityEntry,
    /** Its place in the palmarès, from 1. */
    val rank: Int,
    val title: String,
    /** A work's subtitle, else its authors; nothing for an author. */
    val subtitle: String?,
    val imageUrl: String?,
    /**
     * The cover the spine is painted from: a friend's latest copy of the work, else the work's own; for an author,
     * that of their best ranked work.
     */
    val spineImageUrl: String?,
) {
    /** A work opens its Fiche livre, as from Recherche; an author the Auteur·ice screen. */
    val destination: Destination
        get() = when (kind) {
            NetworkPopularityKind.Works -> Destination.Book(BookAnchor.BestEditionOfWork(entry.uri, title, imageUrl))
            NetworkPopularityKind.Authors -> Destination.Author(entry.uri)
        }
}
