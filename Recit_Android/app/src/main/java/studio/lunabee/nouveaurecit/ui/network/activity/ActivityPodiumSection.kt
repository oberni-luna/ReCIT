package studio.lunabee.nouveaurecit.ui.network.activity

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.network.NetworkPopularityKind
import studio.lunabee.nouveaurecit.designsystem.CellThumbnail
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.designsystem.ThumbnailShape
import studio.lunabee.nouveaurecit.designsystem.ThumbnailSize
import studio.lunabee.nouveaurecit.designsystem.groupedCell

/**
 * `ActivityPodiumSection`: the palmarès — the works, or the authors, with the best score of all time, as spines on a
 * plank, on one card with the row under it, which names the one selected and opens it. N° 1 is selected at rest.
 * « Œuvres | Auteur·ices » shows only when some author is ranked, and the palmarès falls back to the works when none is.
 */
@Composable
internal fun ActivityPodiumSection(works: List<ActivityEntity>, authors: List<ActivityEntity>, onOpen: (ActivityEntity) -> Unit) {
    var kind: NetworkPopularityKind by rememberSaveable { mutableStateOf(NetworkPopularityKind.Works) }
    var selectedRank: Int by rememberSaveable { mutableIntStateOf(1) }
    val shownKind: NetworkPopularityKind = if (authors.isEmpty()) NetworkPopularityKind.Works else kind
    val entities: List<ActivityEntity> = if (shownKind == NetworkPopularityKind.Works) works else authors
    val rank: Int = PodiumShelfGeometry.clampedRank(selectedRank, entities.size)

    LaunchedEffect(authors.isEmpty()) {
        if (authors.isEmpty()) kind = NetworkPopularityKind.Works
    }
    LaunchedEffect(entities.size) {
        selectedRank = PodiumShelfGeometry.clampedRank(selectedRank, entities.size)
    }

    Column {
        ActivitySectionHeader(
            title = stringResource(R.string.activity_podium_title),
            trailing = if (authors.isNotEmpty()) {
                {
                    PodiumKindPicker(selection = shownKind) {
                        kind = it
                        selectedRank = 1
                    }
                }
            } else {
                null
            },
        )
        Column(Modifier.groupedCell(index = 0, count = 1, color = RecitTheme.colors.backgroundGroupedCell)) {
            Box(Modifier.padding(start = Spacing.medium, top = Spacing.small, end = Spacing.medium)) {
                ActivityPodiumShelf(entities = entities, selectedRank = rank, onSelect = { selectedRank = it }, onOpen = onOpen)
            }
            entities.firstOrNull { it.rank == rank }?.let { selected ->
                PodiumSelectionRow(entity = selected, onClick = { onOpen(selected) })
            }
        }
    }
}

/** `ActivityPodiumKindPicker`: « Œuvres | Auteur·ices », two words, the one ranked darker. */
@Composable
private fun PodiumKindPicker(selection: NetworkPopularityKind, onSelect: (NetworkPopularityKind) -> Unit) {
    Row(modifier = Modifier.padding(end = Spacing.sMedium), horizontalArrangement = Arrangement.spacedBy(Spacing.sMedium)) {
        NetworkPopularityKind.entries.forEach { kind ->
            val isSelected: Boolean = kind == selection
            Text(
                text = stringResource(kind.title),
                style = RecitTheme.typography.action200,
                color = if (isSelected) RecitTheme.colors.foregroundDefault else RecitTheme.colors.foregroundSecondary,
                modifier = Modifier
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(kind) })
                    .testTag(kind.testTag),
            )
        }
    }
}

/** `ActivityPodiumSelectionRow`: under the plank, the place selected — « N° 1 · 5 exemplaires · 4 listes », then its title. */
@Composable
private fun PodiumSelectionRow(entity: ActivityEntity, onClick: () -> Unit) {
    val meta: String = listOf(
        stringResource(R.string.activity_podium_rank, entity.rank),
        pluralStringResource(R.plurals.activity_podium_copies, entity.entry.copyCount, entity.entry.copyCount),
        pluralStringResource(R.plurals.activity_podium_lists, entity.entry.listCount, entity.entry.listCount),
    ).joinToString(" · ")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .testTag("e2e.activity.podium.selection")
            .padding(horizontal = Spacing.medium, vertical = Spacing.small),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sMedium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (entity.kind) {
            NetworkPopularityKind.Works -> CellThumbnail(url = entity.imageUrl, size = ThumbnailSize.Small, shape = ThumbnailShape.Portrait)
            NetworkPopularityKind.Authors -> CellThumbnail(
                url = entity.imageUrl,
                size = ThumbnailSize.Small,
                shape = ThumbnailShape.Circle,
                fallbackName = entity.title,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxSmall)) {
            Text(text = meta, style = RecitTheme.typography.caption200, color = RecitTheme.colors.foregroundSecondary)
            Text(
                text = entity.title,
                style = RecitTheme.typography.content400Bold,
                color = RecitTheme.colors.foregroundDefault,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val NetworkPopularityKind.title: Int
    get() = when (this) {
        NetworkPopularityKind.Works -> R.string.activity_podium_kind_works
        NetworkPopularityKind.Authors -> R.string.activity_podium_kind_authors
    }

private val NetworkPopularityKind.testTag: String
    get() = when (this) {
        NetworkPopularityKind.Works -> "e2e.activity.podium.kind.works"
        NetworkPopularityKind.Authors -> "e2e.activity.podium.kind.authors"
    }
