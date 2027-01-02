package studio.lunabee.nouveaurecit.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import studio.lunabee.nouveaurecit.designsystem.RecitTheme

internal val UnreadDotSize: Dp = 8.dp

/** The tinted dot of something unread. [description] is for a screen reader, `null` when its surroundings say it. */
@Composable
internal fun UnreadDot(description: String?) {
    Spacer(
        Modifier
            .size(UnreadDotSize)
            .background(RecitTheme.colors.foregroundTinted, CircleShape)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier),
    )
}
