package studio.lunabee.nouveaurecit.ui.common.emptystate

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import studio.lunabee.nouveaurecit.data.UserRepository
import studio.lunabee.nouveaurecit.ui.common.LocalAppContainer

/** What the store knows of an owner: their username, `null` when it does not hold them. */
private data class StoredOwner(val username: String?)

/**
 * iOS `ReadOnlyPaintedEmptyState`: the painted empty state of an étagère or a list someone else made — the same
 * painting and title as on mine, no button, and a sentence naming its maker. Nothing until the store has said who.
 */
@Composable
internal fun ReadOnlyPaintedEmptyState(
    painting: EmptyStatePainting,
    title: String,
    collection: ReadOnlyEmptyCollection,
    ownerId: String?,
    modifier: Modifier = Modifier,
) {
    val users: UserRepository = LocalAppContainer.current.users
    val owners: Flow<StoredOwner> = remember(users, ownerId) {
        ownerId?.let { id -> users.observeUser(id).map { StoredOwner(it?.username) } } ?: flowOf(StoredOwner(null))
    }
    val owner: StoredOwner? by owners.collectAsStateWithLifecycle(initialValue = null)
    val known: StoredOwner = owner ?: return
    PaintedEmptyStatePage(modifier) {
        PaintedEmptyState(
            painting = painting,
            title = title,
            message = stringResource(collection.message(known.username), *listOfNotNull(known.username).toTypedArray()),
        )
    }
}
