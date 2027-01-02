package studio.lunabee.nouveaurecit.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import studio.lunabee.nouveaurecit.data.book.EditionLanguageFilter
import studio.lunabee.nouveaurecit.ui.search.LocalSearchKind

/**
 * `Features/EntityBrowser/NavigationDestination.swift`: every screen a tab can push. One sealed
 * hierarchy, one `entryProvider` ([appEntries]) — adding a destination is a case here and a branch
 * there, as on iOS.
 *
 * Keys are `@Serializable` so each tab's back stack survives process death.
 */
@Serializable
sealed interface Destination : NavKey {
    /** The tab roots. */
    @Serializable data object InventoryRoot : Destination
    @Serializable data object ListsRoot : Destination
    @Serializable data object NetworkRoot : Destination
    @Serializable data object SearchRoot : Destination

    /** The profile sheet's root (feature 0038). */
    @Serializable data object ProfileRoot : Destination

    @Serializable data class Author(val uri: String) : Destination

    /** A work: one edition opens the book, several open the edition picker. */
    @Serializable data class Work(val uri: String) : Destination

    /** « Les comparer », from « Éditions »: the duplicates among the work's editions in [language], a pair at a time. */
    @Serializable data class EditionDuplicates(val workUri: String, val language: EditionLanguageFilter) : Destination

    /**
     * One book. [senderUsername] is who sent the Ex-libris link it is opened by, when the link names them: carried by
     * the push, so that the same book opened any other way has no « Partagé par » card.
     */
    @Serializable data class Book(val anchor: BookAnchor, val senderUsername: String? = null) : Destination

    /**
     * « Modifier l'édition » (issue 0144), for the edition the store keeps under [uri] — `isbn:…` for one
     * opened from its ISBN: the form reads the canonical one from the server, and writes back under this one.
     */
    @Serializable data class EditEdition(val uri: String) : Destination

    @Serializable data class User(val id: String) : Destination

    /**
     * A list, on its « Livres » page. [focusUri] is the work it arrives on when opened from « Dans les listes »
     * on the book screen (`NavigationDestination.entityList(id:focusURI:)`): it opens on its first book, then
     * moves to that one and rings its cover.
     */
    @Serializable data class EntityList(val id: String, val focusUri: String? = null) : Destination

    @Serializable data class Shelf(val id: String) : Destination

    /** « Tout voir » from one of Recherche's sections over what the phone holds ([kind]), for [query]. */
    @Serializable data class LocalSearchResults(val query: String, val kind: LocalSearchKind) : Destination

    /** « Tout voir » from Activité's Nouveautés: every book my friends have, newest first. */
    @Serializable data object FriendsLatestBooks : Destination

    @Serializable data object AddFriends : Destination

    @Serializable data object Invitations : Destination

    /** A group, mine or found by search (feature 0046). */
    @Serializable data class Group(val id: String) : Destination

    @Serializable data class GroupMembers(val id: String) : Destination

    @Serializable data object FindGroups : Destination

    @Serializable data class InviteToGroup(val id: String) : Destination

    /** Every Échange of mine, from the Profil. */
    @Serializable data object AllTransactions : Destination

    @Serializable data class Transaction(val id: String) : Destination

    @Serializable data object DeleteAccount : Destination

    /** « Modifier le profil » (feature 0055): its position page is a state of the form, not a destination. */
    @Serializable data object EditProfile : Destination

    /** « Compte et connexion » (feature 0055), and the address and the password, each on a screen of its own. */
    @Serializable data object AccountSettings : Destination

    @Serializable data object ChangeEmail : Destination

    @Serializable data object ChangePassword : Destination

    /** « Notifications par e-mail » (feature 0055). */
    @Serializable data object NotificationSettings : Destination

    @Serializable data object AboutInventaire : Destination

    /** The same screen, naming who sent the link that opens it when it is a Fiche livre; any other as it is. */
    fun sentBy(username: String?): Destination = if (this is Book) copy(senderUsername = username) else this
}

/** `Features/Book/BookAnchor.swift`: what a book screen is opened from. */
@Serializable
sealed interface BookAnchor {
    @Serializable data class Edition(val uri: String) : BookAnchor

    @Serializable data class Item(val itemId: String) : BookAnchor

    /** A work from search: the screen resolves its best edition, header already filled. */
    @Serializable data class BestEditionOfWork(val uri: String, val title: String, val imageUrl: String?) : BookAnchor
}
