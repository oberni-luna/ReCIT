package studio.lunabee.nouveaurecit.ui.search

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import studio.lunabee.nouveaurecit.data.SyncStatus
import studio.lunabee.nouveaurecit.data.db.ItemRow
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.groups.ReaderGroup
import studio.lunabee.nouveaurecit.ui.book.InventoryItemRowWithActions
import studio.lunabee.nouveaurecit.ui.lists.ListRow
import studio.lunabee.nouveaurecit.ui.lists.ListRowModel
import studio.lunabee.nouveaurecit.ui.navigation.BookAnchor
import studio.lunabee.nouveaurecit.ui.navigation.Destination
import studio.lunabee.nouveaurecit.ui.network.FirstSyncState
import studio.lunabee.nouveaurecit.ui.network.ReaderCell
import studio.lunabee.nouveaurecit.ui.network.groups.GroupRow

/** A copy Recherche found, naming its owner when it is a friend's. */
@Composable
internal fun SearchBookRow(row: ItemRow, myUserId: String?, onPush: (Destination) -> Unit) {
    InventoryItemRowWithActions(
        row = row,
        showsOwner = row.item.ownerId != myUserId,
        onClick = { onPush(Destination.Book(BookAnchor.Item(row.item.id))) },
        onPush = onPush,
    )
}

/** `SearchListRow`: a list as the Listes tab draws it, on the [background] of where it sits. */
@Composable
internal fun SearchListRow(row: ListRowModel, background: Color, onPush: (Destination) -> Unit) {
    ListRow(row = row, background = background, onClick = { onPush(Destination.EntityList(row.id)) })
}

/** `SearchFriendRow`: a friend as Réseau draws them, their first inventory sync included. */
@Composable
internal fun SearchFriendRow(user: UserEntity, progress: SyncStatus.Progress?, onPush: (Destination) -> Unit) {
    ReaderCell(
        user = user,
        syncState = FirstSyncState.of(user.lastInventorySync, progress),
        onClick = { onPush(Destination.User(user.id)) },
    )
}

/** `SearchGroupRow`: a group of mine as Réseau draws it, its role tag and its red dot included. */
@Composable
internal fun SearchGroupRow(group: ReaderGroup, myUserId: String?, onPush: (Destination) -> Unit) {
    GroupRow(
        group = group,
        role = group.role(of = myUserId),
        onClick = { onPush(Destination.Group(group.id)) },
        pendingCount = group.requestsToReview(by = myUserId),
    )
}
