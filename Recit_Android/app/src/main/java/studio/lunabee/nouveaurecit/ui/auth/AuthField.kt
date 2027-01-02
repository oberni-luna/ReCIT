package studio.lunabee.nouveaurecit.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import studio.lunabee.nouveaurecit.designsystem.CornerRadius
import studio.lunabee.nouveaurecit.designsystem.Primitive
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing

/** `AuthField`: a footnote label over a light input box, pinned to light on the green of « Mot de passe oublié ». */
@Composable
fun AuthField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xSmall)) {
        Text(label, style = RecitTheme.typography.footnote200, color = RecitTheme.colors.foregroundDefault)
        TextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = RecitTheme.typography.content300,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, autoCorrectEnabled = false),
            shape = RoundedCornerShape(CornerRadius.medium),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Primitive.Gray50,
                unfocusedContainerColor = Primitive.Gray50,
                focusedTextColor = Primitive.Gray900,
                unfocusedTextColor = Primitive.Gray900,
                cursorColor = Primitive.Green700,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
