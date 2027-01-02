package studio.lunabee.nouveaurecit.ui.network.groups

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.MenuItemColors
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.groups.GroupRole
import studio.lunabee.nouveaurecit.data.groups.ReaderGroup
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.ui.common.ShareLinkMenuItem
import studio.lunabee.nouveaurecit.ui.navigation.DeepLink

/**
 * The « … » of a group: « Partager » for whoever sees it, a member or not, when it has a link; then, for a
 * member, its settings for an admin, inviting for anyone, and « Quitter », greyed for the last admin of a group
 * with members. An admin's menu ends with « Supprimer le groupe », set apart and red, greyed with its reason
 * when there is another admin. Nothing at all when it would be empty.
 */
@Composable
internal fun GroupMenu(
    group: ReaderGroup,
    myUserId: String?,
    onSettings: () -> Unit,
    onInvite: () -> Unit,
    onLeave: () -> Unit,
    onDelete: () -> Unit,
) {
    val link: DeepLink? = group.slug?.let { DeepLink.Group(it) }?.takeIf { it.url != null }
    val myRole: GroupRole? = group.role(of = myUserId)
    val isMember: Boolean = myRole?.belongs == true
    val isAdmin: Boolean = myRole == GroupRole.Admin
    if (!isMember && link == null) return

    var expanded: Boolean by rememberSaveable { mutableStateOf(false) }
    val closing: (() -> Unit) -> () -> Unit = { action ->
        {
            expanded = false
            action()
        }
    }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(painterResource(R.drawable.ic_more), contentDescription = stringResource(R.string.action_more))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = RecitTheme.colors.backgroundDefault,
        ) {
            if (link != null) {
                ShareLinkMenuItem(link, group.name, onClick = { expanded = false })
            }
            if (isAdmin) {
                GroupMenuItem(stringResource(R.string.groups_settings), Icons.Outlined.Tune, onClick = closing(onSettings))
            }
            if (isMember) {
                GroupMenuItem(stringResource(R.string.groups_invite), Icons.Outlined.PersonAdd, onClick = closing(onInvite))
                GroupMenuItem(
                    label = stringResource(R.string.groups_leave),
                    icon = Icons.AutoMirrored.Outlined.Logout,
                    enabled = myUserId?.let(group::canLeave) == true,
                    onClick = closing(onLeave),
                )
            }
            if (isAdmin) {
                val canDelete: Boolean = myUserId?.let(group::canDelete) == true
                HorizontalDivider(color = RecitTheme.colors.borderDefault)
                GroupMenuItem(
                    label = stringResource(R.string.groups_delete),
                    icon = Icons.Outlined.Delete,
                    enabled = canDelete,
                    color = RecitTheme.colors.foregroundError,
                    detail = if (canDelete) null else stringResource(R.string.groups_delete_other_admins),
                    onClick = closing(onDelete),
                )
            }
        }
    }
}

/** One line of the menu. [detail] is the sentence under the label. */
@Composable
private fun GroupMenuItem(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    enabled: Boolean = true,
    color: Color = RecitTheme.colors.foregroundDefault,
    detail: String? = null,
) {
    DropdownMenuItem(
        text = {
            Column {
                Text(label)
                if (detail != null) Text(detail, style = RecitTheme.typography.content200)
            }
        },
        leadingIcon = { Icon(icon, contentDescription = null) },
        enabled = enabled,
        colors = menuItemColors(color),
        onClick = onClick,
    )
}

@Composable
private fun menuItemColors(color: Color): MenuItemColors = MenuDefaults.itemColors(
    textColor = color,
    leadingIconColor = color,
    disabledTextColor = RecitTheme.colors.foregroundDisable,
    disabledLeadingIconColor = RecitTheme.colors.foregroundDisable,
)
