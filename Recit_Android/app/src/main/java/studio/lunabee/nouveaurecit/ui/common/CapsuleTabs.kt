package studio.lunabee.nouveaurecit.ui.common

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing
import kotlin.math.floor

/**
 * `UserProfileTabPicker`: the words of a [pagerState]'s pages side by side, the selected one in a capsule.
 * The capsule is laid from the pager's position, not from the selection, so it **follows the finger**
 * during a swipe — between the two words by as much of each page as is on screen — and glides when a word
 * is touched and the pager turns to its page. The word the pager is mostly on is drawn as the selected one.
 *
 * The words draw closer to fit the width ([CapsuleTabsLayout]), then the row scrolls sideways, and the
 * selected word is brought into view whether it was touched or reached by a swipe.
 */
@Composable
fun CapsuleTabs(
    tabs: List<CapsuleTab>,
    pagerState: PagerState,
    modifier: Modifier = Modifier,
) {
    val scope: CoroutineScope = rememberCoroutineScope()
    CapsuleTabs(
        tabs = tabs,
        selectedIndex = pagerState.currentPage,
        position = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
        onSelect = { index -> scope.launch { pagerState.animateScrollToPage(index) } },
        modifier = modifier,
    )
}

/**
 * The same tabs over anything but a pager: [position] is where the capsule is, read as it is drawn, and
 * [capsule] its colour, for a ground the tinted one does not show on.
 */
@Composable
fun CapsuleTabs(
    tabs: List<CapsuleTab>,
    selectedIndex: Int,
    position: () -> Float,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    capsule: Color = RecitTheme.colors.backgroundTinted,
) {
    val style: TextStyle = RecitTheme.typography.action200
    val measurer: TextMeasurer = rememberTextMeasurer()
    val density: Density = LocalDensity.current
    val wordWidths: List<Dp> = remember(tabs, style, measurer, density) {
        tabs.map { tab ->
            val label: Dp = with(density) { measurer.measure(tab.label, style, maxLines = 1).size.width.toDp() }
            if (tab.hasDot) label + DotGap + UnreadDotSize else label
        }
    }
    BoxWithConstraints(modifier) {
        CapsuleTabsRow(
            tabs = tabs,
            selectedIndex = selectedIndex,
            position = position,
            onSelect = onSelect,
            capsule = capsule,
            wordPadding = CapsuleTabsLayout.wordPadding(wordWidths, maxWidth),
        )
    }
}

@Composable
private fun CapsuleTabsRow(
    tabs: List<CapsuleTab>,
    selectedIndex: Int,
    position: () -> Float,
    onSelect: (Int) -> Unit,
    capsule: Color,
    wordPadding: Dp,
) {
    val scrollState: ScrollState = rememberScrollState()
    val spans: SnapshotStateMap<Int, Pair<Float, Float>> = remember { mutableStateMapOf() }
    LaunchedEffect(selectedIndex, scrollState) {
        snapshotFlow { spans[selectedIndex]?.takeIf { scrollState.maxValue > 0 } }.filterNotNull().collectLatest { (left, width) ->
            scrollState.animateScrollTo(CapsuleTabsLayout.centeredScroll(left, width, scrollState.viewportSize))
        }
    }
    Row(
        modifier = Modifier
            .horizontalScroll(scrollState, enabled = scrollState.maxValue > 0)
            .selectableGroup()
            .drawBehind {
                val at: Float = position().coerceIn(0f, tabs.lastIndex.toFloat())
                val lower: Int = floor(at).toInt()
                val from: Pair<Float, Float> = spans[lower] ?: return@drawBehind
                val to: Pair<Float, Float> = spans[minOf(lower + 1, tabs.lastIndex)] ?: from
                val fraction: Float = at - lower
                val left: Float = from.first + (to.first - from.first) * fraction
                val width: Float = from.second + (to.second - from.second) * fraction
                drawRoundRect(
                    color = capsule,
                    topLeft = Offset(left, 0f),
                    size = Size(width, size.height),
                    cornerRadius = CornerRadius(size.height / 2),
                )
            },
    ) {
        tabs.forEachIndexed { index, tab ->
            val isSelected: Boolean = selectedIndex == index
            Row(
                horizontalArrangement = Arrangement.spacedBy(DotGap),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .onPlaced { spans[index] = it.positionInParent().x to it.size.width.toFloat() }
                    .clip(CircleShape)
                    .clickable(role = Role.Tab) { onSelect(index) }
                    .semantics {
                        contentDescription = tab.description
                        selected = isSelected
                    }
                    .padding(horizontal = wordPadding, vertical = Spacing.small),
            ) {
                Text(
                    text = tab.label,
                    style = RecitTheme.typography.action200,
                    color = if (isSelected) RecitTheme.colors.foregroundTinted else RecitTheme.colors.foregroundDefault,
                    maxLines = 1,
                )
                if (tab.hasDot) UnreadDot(description = null)
            }
        }
    }
}

private val DotGap: Dp = Spacing.xSmall
