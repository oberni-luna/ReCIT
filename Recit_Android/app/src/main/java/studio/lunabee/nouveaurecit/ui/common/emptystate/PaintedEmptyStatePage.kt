package studio.lunabee.nouveaurecit.ui.common.emptystate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * iOS `PaintedEmptyStatePage`: a [PaintedEmptyState] as a page of its own, centred in the height it is given when it
 * fits, scrolled from the top when large text makes it taller.
 */
@Composable
internal fun PaintedEmptyStatePage(modifier: Modifier = Modifier, emptyState: @Composable () -> Unit) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
    ) {
        emptyState()
    }
}
