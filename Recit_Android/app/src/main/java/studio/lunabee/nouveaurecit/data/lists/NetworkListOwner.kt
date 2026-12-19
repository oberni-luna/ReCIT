package studio.lunabee.nouveaurecit.data.lists

import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.groups.ReaderGroup
import java.text.Collator

/**
 * `NetworkListOwner`: whom a list of « Dans mon réseau » is shown under — the friend who made it, or, when its
 * maker is not my friend, the group I share with them.
 */
sealed interface NetworkListOwner {
    /** What heads the list's row before the count: the friend's username, or the group's name. */
    val name: String

    data class Friend(val user: UserEntity) : NetworkListOwner {
        override val name: String get() = user.username
    }

    data class Group(val group: ReaderGroup) : NetworkListOwner {
        override val name: String get() = group.name
    }

    companion object {
        /**
         * `EntityList.sharedGroup`: the first of [groups], by name, whose admins or members include [creatorId].
         * inventaire.io sends a list seen through a group without its `group:` key, so the group is the one I
         * share with the maker.
         */
        fun sharedGroup(creatorId: String, groups: List<ReaderGroup>): ReaderGroup? {
            val collator: Collator = Collator.getInstance()
            return groups
                .filter { it.role(of = creatorId)?.belongs == true }
                .minWithOrNull { lhs, rhs -> collator.compare(lhs.name, rhs.name).takeIf { it != 0 } ?: lhs.id.compareTo(rhs.id) }
        }
    }
}
