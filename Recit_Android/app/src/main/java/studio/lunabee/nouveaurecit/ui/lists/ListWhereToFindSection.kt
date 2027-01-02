package studio.lunabee.nouveaurecit.ui.lists

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.book.Bookshop
import studio.lunabee.nouveaurecit.designsystem.CornerRadius
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.SectionHeader
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.ui.book.FriendItemRow
import studio.lunabee.nouveaurecit.ui.common.ExternalLinkRow

/**
 * `ListWhereToFindSection` (iOS feature 0090): « Où trouver ce livre ? » under the work a list has
 * selected — my friends' copies of it, in any edition, then a search for it on Recyclivre and on Chez mon
 * libraire, in one card. Read from the store alone.
 */
@Composable
internal fun ListWhereToFindSection(whereToFind: WhereToFind, onOpenFriend: (userId: String) -> Unit, onRequest: (itemId: String) -> Unit) {
    Column {
        SectionHeader(title = stringResource(R.string.list_where_to_find_header))
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.medium)
                .clip(RoundedCornerShape(CornerRadius.rounded))
                .background(RecitTheme.colors.backgroundGroupedCell),
        ) {
            whereToFind.copies?.let { copies ->
                copies.friendsCopies.forEach { copy ->
                    key(copy.item.id) {
                        FriendItemRow(
                            row = copy,
                            isRequestOffered = copies.requestRule.isRequestOffered(copy.item.editionUri),
                            onOpenFriend = { onOpenFriend(copy.item.ownerId) },
                            onRequest = { onRequest(copy.item.id) },
                        )
                        RowDivider()
                    }
                }
            }
            Bookshop.entries.forEachIndexed { index, bookshop ->
                if (index > 0) RowDivider()
                ExternalLinkRow(
                    title = stringResource(bookshop.linkTitle),
                    subtitle = stringResource(bookshop.linkSubtitle),
                    logo = bookshop.logo,
                    url = bookshop.searchUrl(whereToFind.title, whereToFind.firstAuthor),
                )
            }
        }
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(Modifier.padding(start = Spacing.medium), color = RecitTheme.colors.borderDefault)
}
