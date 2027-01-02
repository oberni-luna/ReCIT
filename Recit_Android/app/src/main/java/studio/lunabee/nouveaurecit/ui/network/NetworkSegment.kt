package studio.lunabee.nouveaurecit.ui.network

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing

/**
 * `NetworkSegment`: the parts of the Réseau tab — what moves in my network, the readers I am close to one by one,
 * and the groups I share books with. The tab opens on [Activity], as iOS's does.
 */
enum class NetworkSegment(@StringRes val title: Int, val testTag: String) {
    Activity(R.string.network_segment_activity, "e2e.network.segment.activity"),
    Friends(R.string.network_segment_friends, "e2e.network.segment.friends"),
    Groups(R.string.network_segment_groups, "e2e.network.segment.groups"),
    ;

    /** The « + » finds and invites friends where friends are what one looks at. */
    val offersFriendActions: Boolean
        get() = when (this) {
            Activity, Friends -> true
            Groups -> false
        }

    /** The « + » joins and creates groups where groups are what one looks at. */
    val offersGroupActions: Boolean
        get() = when (this) {
            Activity, Groups -> true
            Friends -> false
        }
}

/**
 * `NetworkSegmentBand`: the segmented control in a band of its own under the large title, fixed
 * above both segments, so it stays where the finger left it when the segment changes. Its ground
 * follows the bar's, which takes the secondary tone as the title folds — [collapsedFraction].
 */
@Composable
fun NetworkSegmentBand(
    selected: NetworkSegment,
    onSelect: (NetworkSegment) -> Unit,
    collapsedFraction: Float,
    containerColor: Color = RecitTheme.colors.backgroundDefault,
) {
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier
            .fillMaxWidth()
            .background(lerp(containerColor, RecitTheme.colors.backgroundSecondary, collapsedFraction))
            .padding(horizontal = Spacing.medium, vertical = Spacing.small),
    ) {
        NetworkSegment.entries.forEachIndexed { index, segment ->
            SegmentedButton(
                selected = segment == selected,
                onClick = { onSelect(segment) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = NetworkSegment.entries.size),
                modifier = Modifier.testTag(segment.testTag),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = RecitTheme.colors.backgroundTinted,
                    activeContentColor = RecitTheme.colors.foregroundTinted,
                    inactiveContainerColor = Color.Transparent,
                ),
            ) {
                Text(stringResource(segment.title), style = RecitTheme.typography.action200)
            }
        }
    }
}
