package studio.lunabee.nouveaurecit.ui.book.qrcode

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.ui.book.MenuLine
import studio.lunabee.nouveaurecit.ui.navigation.CoversTabs
import studio.lunabee.nouveaurecit.ui.navigation.DeepLink

/** The side the code itself comes close to, its quiet zone left out. */
private val CodeSide: Dp = 240.dp

/**
 * « Montrer le QR code », the menu line under « Partager » and for the same [link]; `null` when it cannot be built. It
 * only asks: the sheet belongs to the screen.
 */
@Composable
internal fun qrCodeMenuLine(link: DeepLink, onShow: () -> Unit): MenuLine? {
    if (link.url == null) return null
    return MenuLine.Action(
        label = stringResource(R.string.action_show_qr_code),
        icon = Icons.Filled.QrCode2,
        onClick = onShow,
    )
}

/**
 * `BookQRCodeSheet` (iOS feature 0112): the link of « Partager », [url], for the person facing me to scan, under the
 * book's [title]. As tall as what it holds, and scrolling once the screen is not tall enough for it.
 */
@Composable
internal fun BookQrCodeSheet(url: String, title: String, onDismiss: () -> Unit) {
    val code: QrCode = remember(url) { QrCode.of(url) } ?: return
    CoversTabs()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = RecitTheme.colors.backgroundRaised,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.large)
                .padding(bottom = Spacing.large),
            verticalArrangement = Arrangement.spacedBy(Spacing.large),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = RecitTheme.typography.title50,
                color = RecitTheme.colors.foregroundDefault,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                QrCodeView(
                    code = code,
                    moduleSide = with(LocalDensity.current) { code.moduleSide(CodeSide.toPx(), maxWidth.toPx()) },
                    label = stringResource(R.string.book_qr_code_label, title),
                    modifier = Modifier.testTag("e2e.bookQRCode.code"),
                )
            }
            Text(
                text = stringResource(R.string.book_qr_code_hint),
                style = RecitTheme.typography.content300,
                color = RecitTheme.colors.foregroundSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}
