package studio.lunabee.nouveaurecit.ui.network

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.designsystem.RecitTheme

/**
 * The « + » of Réseau, a menu of what [segment] is about: finding or inviting a friend on Ami·es, joining or creating
 * a group on Groupes, all four on Activité. [onInviteFriend] is `null` while no link can carry my name.
 */
@Composable
internal fun NetworkAddMenu(
    segment: NetworkSegment,
    onFindFriend: () -> Unit,
    onInviteFriend: (() -> Unit)?,
    onJoinGroup: () -> Unit,
    onCreateGroup: () -> Unit,
) {
    var expanded: Boolean by rememberSaveable { mutableStateOf(false) }

    @Composable
    fun Entry(text: String, icon: ImageVector, testTag: String, onClick: () -> Unit) {
        DropdownMenuItem(
            text = { Text(text) },
            leadingIcon = { Icon(icon, contentDescription = null) },
            onClick = {
                expanded = false
                onClick()
            },
            modifier = Modifier.testTag(testTag),
        )
    }

    Box {
        IconButton(onClick = { expanded = true }, modifier = Modifier.testTag("e2e.network.addMenu")) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.action_add))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = RecitTheme.colors.backgroundDefault,
        ) {
            if (segment.offersFriendActions) {
                Entry(stringResource(R.string.network_find_friend), Icons.Rounded.Search, "e2e.network.findFriend", onFindFriend)
                if (onInviteFriend != null) {
                    Entry(stringResource(R.string.invite_friend), Icons.Filled.Share, "e2e.network.inviteFriend", onInviteFriend)
                }
            }
            if (segment.offersGroupActions) {
                Entry(stringResource(R.string.network_join_group), Icons.Outlined.Groups, "e2e.network.joinGroup", onJoinGroup)
                Entry(stringResource(R.string.groups_create), Icons.Rounded.Add, "e2e.network.createGroup", onCreateGroup)
            }
        }
    }
}
