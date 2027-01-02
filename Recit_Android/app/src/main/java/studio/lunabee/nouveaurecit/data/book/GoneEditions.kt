package studio.lunabee.nouveaurecit.data.book

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import studio.lunabee.nouveaurecit.data.db.EditionEntity

/**
 * The uri of each edition shown that the store no longer holds, once per departure. The receiver names an edition only
 * once it is stored, and `null` while none is shown.
 */
fun Flow<String?>.goneEditions(observe: (String) -> Flow<EditionEntity?>): Flow<String> = flatMapLatest { uri ->
    if (uri == null) {
        emptyFlow()
    } else {
        observe(uri).map { it == null }.distinctUntilChanged().filter { isGone -> isGone }.map { uri }
    }
}
