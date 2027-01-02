package studio.lunabee.nouveaurecit.ui.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import studio.lunabee.nouveaurecit.ui.book.AuthorScreen
import studio.lunabee.nouveaurecit.ui.book.BookScreen
import studio.lunabee.nouveaurecit.ui.book.WorkScreen
import studio.lunabee.nouveaurecit.ui.book.duplicates.EditionDuplicatesScreen
import studio.lunabee.nouveaurecit.ui.editedition.EditEditionScreen
import studio.lunabee.nouveaurecit.ui.inventory.InventoryScreen
import studio.lunabee.nouveaurecit.ui.inventory.ShelfScreen
import studio.lunabee.nouveaurecit.ui.lists.EntityListScreen
import studio.lunabee.nouveaurecit.ui.lists.ListsScreen
import studio.lunabee.nouveaurecit.ui.network.AddFriendsScreen
import studio.lunabee.nouveaurecit.ui.network.InvitationsScreen
import studio.lunabee.nouveaurecit.ui.network.NetworkScreen
import studio.lunabee.nouveaurecit.ui.network.UserScreen
import studio.lunabee.nouveaurecit.ui.network.groups.FindGroupsScreen
import studio.lunabee.nouveaurecit.ui.network.groups.GroupMembersScreen
import studio.lunabee.nouveaurecit.ui.network.groups.GroupScreen
import studio.lunabee.nouveaurecit.ui.network.groups.InviteToGroupScreen
import studio.lunabee.nouveaurecit.ui.profile.AboutInventaireScreen
import studio.lunabee.nouveaurecit.ui.profile.DeleteAccountScreen
import studio.lunabee.nouveaurecit.ui.profile.ProfileScreen
import studio.lunabee.nouveaurecit.ui.profile.account.AccountSettingsScreen
import studio.lunabee.nouveaurecit.ui.profile.account.ChangeEmailScreen
import studio.lunabee.nouveaurecit.ui.profile.account.ChangePasswordScreen
import studio.lunabee.nouveaurecit.ui.profile.account.NotificationSettingsScreen
import studio.lunabee.nouveaurecit.ui.profile.edit.EditProfileScreen
import studio.lunabee.nouveaurecit.ui.search.FriendsLatestBooksScreen
import studio.lunabee.nouveaurecit.ui.search.LocalSearchResultsScreen
import studio.lunabee.nouveaurecit.ui.search.SearchScreen
import studio.lunabee.nouveaurecit.ui.transactions.AllTransactionsScreen
import studio.lunabee.nouveaurecit.ui.transactions.TransactionScreen

/**
 * `viewForDestination(_:)`: the one place a [Destination] becomes a screen. Every tab's
 * `NavDisplay` uses it, so any screen can be pushed from any tab.
 */
fun EntryProviderScope<NavKey>.appEntries(navigator: Navigator) {
    entry<Destination.InventoryRoot> { InventoryScreen(navigator) }
    entry<Destination.ListsRoot> { ListsScreen(navigator) }
    entry<Destination.NetworkRoot> { NetworkScreen(navigator) }
    entry<Destination.SearchRoot> { SearchScreen(navigator) }
    entry<Destination.ProfileRoot> { ProfileScreen(navigator) }
    entry<Destination.Author> { AuthorScreen(it, navigator) }
    entry<Destination.Work> { WorkScreen(it, navigator) }
    entry<Destination.EditionDuplicates> { EditionDuplicatesScreen(it, navigator) }
    entry<Destination.Book> { BookScreen(it, navigator) }
    entry<Destination.EditEdition> { EditEditionScreen(it, navigator) }
    entry<Destination.User> { UserScreen(it, navigator) }
    entry<Destination.EntityList> { EntityListScreen(it, navigator) }
    entry<Destination.Shelf> { ShelfScreen(it, navigator) }
    entry<Destination.LocalSearchResults> { LocalSearchResultsScreen(it, navigator) }
    entry<Destination.FriendsLatestBooks> { FriendsLatestBooksScreen(navigator) }
    entry<Destination.AddFriends> { AddFriendsScreen(navigator) }
    entry<Destination.Invitations> { InvitationsScreen(navigator) }
    entry<Destination.Group> { GroupScreen(it, navigator) }
    entry<Destination.GroupMembers> { GroupMembersScreen(it, navigator) }
    entry<Destination.FindGroups> { FindGroupsScreen(navigator) }
    entry<Destination.InviteToGroup> { InviteToGroupScreen(it, navigator) }
    entry<Destination.AllTransactions> { AllTransactionsScreen(navigator) }
    entry<Destination.Transaction> { TransactionScreen(it, navigator) }
    entry<Destination.DeleteAccount> { DeleteAccountScreen(navigator) }
    entry<Destination.AboutInventaire> { AboutInventaireScreen(navigator) }
    entry<Destination.EditProfile> { EditProfileScreen(navigator) }
    entry<Destination.AccountSettings> { AccountSettingsScreen(navigator) }
    entry<Destination.ChangeEmail> { ChangeEmailScreen(navigator) }
    entry<Destination.ChangePassword> { ChangePasswordScreen(navigator) }
    entry<Destination.NotificationSettings> { NotificationSettingsScreen(navigator) }
}
