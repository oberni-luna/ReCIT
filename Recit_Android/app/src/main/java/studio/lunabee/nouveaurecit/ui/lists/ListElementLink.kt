package studio.lunabee.nouveaurecit.ui.lists

import studio.lunabee.nouveaurecit.data.db.EntityListEntity
import studio.lunabee.nouveaurecit.data.model.EntityListType
import studio.lunabee.nouveaurecit.ui.navigation.DeepLink

/**
 * `EntityListItem.shareLink(in:sentBy:)`: what « Partager » sends for the element [elementId] of this list — its book,
 * [uri], in a list of works, else the list opened on it. An element or a list inventaire.io has not created yet keeps
 * the list's link, which has no URL, so that nothing is offered. [sender] is my username, `null` while unknown.
 */
internal fun EntityListEntity.elementLink(elementId: String, uri: String, sender: String?): DeepLink {
    val elementLink: DeepLink = DeepLink.EntityList(id, elementId)
    return if (type == EntityListType.Work && elementLink.url != null) DeepLink.entity(uri, sender) else elementLink
}
