package studio.lunabee.nouveaurecit.ui.auth

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.designsystem.Primitive
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing

private const val VEIL_OPACITY: Float = 0.35f
private val BoxShape: Shape = RoundedCornerShape(18.dp)

/**
 * `VeiledField`, a field of the account form standing on the wall of covers: its label inside the box, black
 * laid over the green, a pale outline that lights up with the keyboard and turns coral on an error, which is
 * said under the box. The whole box takes the touch. [isSecure] puts dots in place of the text, and a button
 * that shows it. [isCompact] lowers the box, for a small phone with its keyboard up. [modifier] holds the box and
 * the sentence under it, [inputModifier] the input alone: focus and test tag.
 */
@Composable
fun VeiledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    contentType: ContentType,
    modifier: Modifier = Modifier,
    inputModifier: Modifier = Modifier,
    isCompact: Boolean = false,
    isSecure: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    isChecking: Boolean = false,
    message: String? = null,
) {
    val interactions: MutableInteractionSource = remember { MutableInteractionSource() }
    val isFocused: Boolean by interactions.collectIsFocusedAsState()
    var isRevealed: Boolean by rememberSaveable { mutableStateOf(false) }
    val inset: Dp by animateDpAsState(if (isCompact) 6.dp else Spacing.sMedium, label = "inset")
    val labelSpacing: Dp by animateDpAsState(if (isCompact) Spacing.xxSmall else 6.dp, label = "labelSpacing")
    val tint: Color = RecitTheme.colors.foregroundTinted

    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xSmall)) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = RecitTheme.typography.content300.copy(color = RecitTheme.colors.foregroundDefault),
            cursorBrush = SolidColor(tint),
            visualTransformation = if (isSecure && !isRevealed) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = if (isSecure) KeyboardType.Password else keyboardType,
                imeAction = imeAction,
            ),
            interactionSource = interactions,
            modifier = inputModifier
                .fillMaxWidth()
                .semantics {
                    this.contentType = contentType
                    message?.let { error(it) }
                },
            decorationBox = { input ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.small),
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = VEIL_OPACITY), BoxShape)
                        .border(
                            width = if (isFocused || message != null) 2.dp else 1.dp,
                            color = if (message != null) Primitive.Red200 else tint.copy(alpha = if (isFocused) 1f else 0.5f),
                            shape = BoxShape,
                        )
                        .padding(horizontal = Spacing.sMedium, vertical = inset),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(labelSpacing)) {
                        FieldLabel(label = label, isFocused = isFocused, isChecking = isChecking)
                        input()
                    }
                    if (isSecure) RevealButton(isRevealed = isRevealed, onClick = { isRevealed = !isRevealed })
                }
            },
        )
        if (message != null) {
            Text(
                text = message,
                style = RecitTheme.typography.footnote200,
                color = Primitive.Red200,
                modifier = Modifier.padding(horizontal = Spacing.sMedium),
            )
        }
    }
}

@Composable
private fun FieldLabel(label: String, isFocused: Boolean, isChecking: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Text(
            text = label,
            style = RecitTheme.typography.footnote200,
            color = if (isFocused) RecitTheme.colors.foregroundTinted else RecitTheme.colors.foregroundSecondary,
        )
        if (isChecking) {
            CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.5.dp, color = RecitTheme.colors.foregroundDefault)
        }
    }
}

/** « Voir » and « Masquer », said whole to TalkBack. */
@Composable
private fun RevealButton(isRevealed: Boolean, onClick: () -> Unit) {
    val description: String =
        stringResource(if (isRevealed) R.string.auth_password_hide_accessibility else R.string.auth_password_reveal_accessibility)
    Text(
        text = stringResource(if (isRevealed) R.string.auth_password_hide else R.string.auth_password_reveal),
        style = RecitTheme.typography.action200,
        color = RecitTheme.colors.foregroundTinted,
        modifier = Modifier
            .clip(RoundedCornerShape(Spacing.small))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(Spacing.small),
    )
}
