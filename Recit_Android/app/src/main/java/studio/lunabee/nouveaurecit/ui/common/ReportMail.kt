package studio.lunabee.nouveaurecit.ui.common

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.report.ReportMailDraft
import studio.lunabee.nouveaurecit.designsystem.RecitTheme

/**
 * Hands [draft] to the mail app: the reader still writes and sends it. Without a mail app, the address is shown in a
 * snackbar.
 */
fun Context.openReportMail(draft: ReportMailDraft, messenger: Messenger) {
    val url: String = draft.mailtoUrl { id, args -> getString(id, *args) }
    try {
        startActivity(Intent(Intent.ACTION_SENDTO, url.toUri()))
    } catch (_: ActivityNotFoundException) {
        messenger.show(getString(R.string.report_mail_unavailable), ReportMailDraft.RECIPIENT)
    }
}

/** iOS `ReportButton`: « Signalement » as the line of a « … » menu; [onClick] closes the menu. */
@Composable
fun ReportMenuItem(draft: ReportMailDraft, onClick: () -> Unit) {
    val context: Context = LocalContext.current
    val messenger: Messenger = LocalMessenger.current
    DropdownMenuItem(
        text = { Text(stringResource(R.string.report_action), color = RecitTheme.colors.foregroundDefault) },
        leadingIcon = { Icon(Icons.Outlined.Feedback, contentDescription = null, tint = RecitTheme.colors.foregroundDefault) },
        onClick = {
            onClick()
            context.openReportMail(draft, messenger)
        },
    )
}
