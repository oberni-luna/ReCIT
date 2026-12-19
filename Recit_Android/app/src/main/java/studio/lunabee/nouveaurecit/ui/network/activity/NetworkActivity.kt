package studio.lunabee.nouveaurecit.ui.network.activity

import studio.lunabee.nouveaurecit.data.db.ItemRow
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.network.NetworkFeaturedPeriod

/**
 * What Activité draws, section by section, read once per store change from [NetworkActivityFeed]; each list empty
 * hides its section.
 */
data class NetworkActivity(
    /** À la une, `null` when nothing circulates enough. */
    val featured: ActivityEntity? = null,
    /** The friends who hold it, the one who added it last first. */
    val featuredHolders: List<UserEntity> = emptyList(),
    /** The days À la une counts, with it. */
    val featuredPeriod: NetworkFeaturedPeriod? = null,
    /** Nouveautés: my friends' latest copies, as many as the row shows. */
    val latestBooks: List<ItemRow> = emptyList(),
    /** « Tout voir » after Nouveautés: there are more than the row shows. */
    val hasMoreLatestBooks: Boolean = false,
    val podiumWorks: List<ActivityEntity> = emptyList(),
    val podiumAuthors: List<ActivityEntity> = emptyList(),
    /** Listes récentes: the newest lists of my network, as many as the grid shows. */
    val recentLists: List<ActivityListCardModel> = emptyList(),
    /** « Tout voir » after Listes récentes. */
    val hasMoreLists: Boolean = false,
)
