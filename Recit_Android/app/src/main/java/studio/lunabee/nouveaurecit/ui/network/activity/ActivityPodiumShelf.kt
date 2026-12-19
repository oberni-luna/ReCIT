package studio.lunabee.nouveaurecit.ui.network.activity

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.ui.inventory.Plank
import studio.lunabee.nouveaurecit.ui.inventory.ShelfCardMetrics

/**
 * `ActivityPodiumShelf`: the palmarès' spines standing on the plank of the Inventaire's étagères, one slot for each
 * of the eight places, the tallest for the best score, the rank above each, and a tinted mark under the one
 * selected.
 *
 * A tap selects the spine under the finger, or opens it when it is already the one selected; a tap beside the spines
 * or on the plank does nothing. A long press arms a scrub: sliding then moves the selection spine by spine, a tick on
 * each, the page held still, and lifting opens nothing. A swipe that starts without the hold scrolls the page.
 */
@Composable
internal fun ActivityPodiumShelf(
    entities: List<ActivityEntity>,
    selectedRank: Int,
    onSelect: (Int) -> Unit,
    onOpen: (ActivityEntity) -> Unit,
) {
    val haptics: HapticFeedback = LocalHapticFeedback.current
    val currentRank: Int by rememberUpdatedState(selectedRank)
    val currentEntities: List<ActivityEntity> by rememberUpdatedState(entities)
    val currentOnSelect: (Int) -> Unit by rememberUpdatedState(onSelect)
    val currentOnOpen: (ActivityEntity) -> Unit by rememberUpdatedState(onOpen)

    fun select(rank: Int?) {
        if (rank == null || rank == currentRank) return
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        currentOnSelect(rank)
    }

    fun tap(rank: Int?) {
        val selected: ActivityEntity? = currentEntities.firstOrNull { it.rank == rank }
        if (rank == currentRank && selected != null) currentOnOpen(selected) else select(rank)
    }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val shelfWidth: Dp = maxWidth
        val geometry: PodiumShelfGeometry = PodiumShelfGeometry(width = shelfWidth.value, count = entities.size)
        val topScore: Int = entities.maxOfOrNull { it.entry.score } ?: 1
        val density: Density = LocalDensity.current
        val growthRoom: Dp = (geometry.zoneHeight * (PodiumShelfGeometry.SELECTED_GROWTH - 1)).dp
        val spinesBottom: Dp = growthRoom + RankHeight + geometry.zoneHeight.dp
        val markOffset: Dp by animateDpAsState(geometry.slotStart(selectedRank).dp, spring(dampingRatio = SelectionBounce), label = "podium.mark")

        Column(
            Modifier.pointerInput(geometry) {
                awaitEachGesture {
                    val down: PointerInputChange = awaitFirstDown(requireUnconsumed = false)
                    val hold: PointerInputChange? = awaitLongPressOrCancellation(down.id)
                    if (hold == null) {
                        val up: PointerInputChange? = currentEvent.changes.firstOrNull { it.id == down.id }
                        if (up != null && !up.pressed && !up.isConsumed) {
                            up.consume()
                            tap(geometry.tappedRank(up.position.x / density.density, up.position.y / density.density, spinesBottom.value))
                        }
                        return@awaitEachGesture
                    }
                    hold.consume()
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    select(geometry.scrubRank(hold.position.x / density.density))
                    drag(hold.id) { change: PointerInputChange ->
                        change.consume()
                        select(geometry.scrubRank(change.position.x / density.density))
                    }
                }
            },
        ) {
            Row(
                modifier = Modifier.padding(start = ShelfMargin, top = growthRoom).height(RankHeight + geometry.zoneHeight.dp),
                horizontalArrangement = Arrangement.spacedBy(PodiumShelfGeometry.SPINE_GAP.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                entities.forEach { entity ->
                    PodiumSpine(
                        entity = entity,
                        width = geometry.spineWidth.dp,
                        height = geometry.spineHeight(entity.entry.score, topScore).dp,
                        isSelected = entity.rank == selectedRank,
                        onTap = { tap(entity.rank) },
                    )
                }
            }
            Plank(width = shelfWidth, height = geometry.plankHeight.dp)
            Spacer(
                Modifier
                    .padding(top = Spacing.xSmall)
                    .offset(x = markOffset)
                    .size(width = geometry.spineWidth.dp, height = MarkHeight)
                    .background(RecitTheme.colors.foregroundTinted, CircleShape),
            )
        }
    }
}

/**
 * `ActivityPodiumSpine`: one place, its rank over the spine painted from the work's cover, grown when selected. The
 * shelf's gesture selects it by touch; TalkBack reads it as a button « N° k, <title> ».
 */
@Composable
private fun PodiumSpine(entity: ActivityEntity, width: Dp, height: Dp, isSelected: Boolean, onTap: () -> Unit) {
    val label: String = stringResource(R.string.activity_podium_spine, entity.rank, entity.title)
    val scale: Float by animateFloatAsState(
        targetValue = if (isSelected) PodiumShelfGeometry.SELECTED_GROWTH else 1f,
        animationSpec = spring(dampingRatio = SelectionBounce),
        label = "podium.spine",
    )
    Column(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0.5f, 1f)
            }
            .clearAndSetSemantics {
                contentDescription = label
                role = Role.Button
                selected = isSelected
                testTag = "e2e.activity.podium.spine"
                onClick {
                    onTap()
                    true
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xSmall),
    ) {
        Text(
            text = entity.rank.toString(),
            style = RecitTheme.typography.caption200,
            color = if (isSelected) RecitTheme.colors.foregroundDefault else RecitTheme.colors.foregroundSecondary,
            maxLines = 1,
        )
        PaintedSpine(imageUrl = entity.spineImageUrl, title = entity.title, width = width, height = height)
    }
}

private val ShelfMargin: Dp = ShelfCardMetrics.HORIZONTAL_MARGIN.dp

/** Room for the rank over the tallest spine: a caption line and the gap under it. */
private val RankHeight: Dp = 22.dp
private val MarkHeight: Dp = 3.dp
private const val SelectionBounce: Float = 0.65f
