package studio.lunabee.nouveaurecit.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.ShelfPalette
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.designsystem.shelfPaper

/**
 * `SearchFriendsInvitationTag`: for a reader with no friend yet, a paper tag — the empty shelf's and
 * the empty Lists tab's paper — that takes them to Réseau, the one place a friend can be found.
 */
@Composable
internal fun SearchFriendsInvitationTag(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val title: String = stringResource(R.string.inventory_search_friends_section_invite_title)
    val detail: String = stringResource(R.string.inventory_search_friends_section_invite_detail)
    Column(
        modifier = modifier
            .shelfPaper(title)
            .clickable(onClickLabel = detail, onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = Spacing.medium, vertical = Spacing.sMedium),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xSmall),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xSmall)) {
            Icon(Icons.Outlined.People, contentDescription = null, tint = ShelfPalette.LabelInk, modifier = Modifier.size(18.dp))
            Text(title, style = RecitTheme.typography.content400Bold, color = ShelfPalette.LabelInk, maxLines = 1)
        }
        Text(detail, style = RecitTheme.typography.footnote200, color = ShelfPalette.LabelInk, maxLines = 2, textAlign = TextAlign.Center)
    }
}
