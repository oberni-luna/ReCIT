package studio.lunabee.nouveaurecit.ui.network.activity

import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.network.NetworkFeaturedPeriod

/** `ActivityFeatured`: À la une — the work, the friends who hold it and the days it is counted over. */
data class ActivityFeatured(
    val entity: ActivityEntity,
    /** The friends who hold it, the one who added it last first. */
    val holders: List<UserEntity>,
    /** The days À la une counts. */
    val period: NetworkFeaturedPeriod,
)
