package studio.lunabee.nouveaurecit.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import studio.lunabee.nouveaurecit.designsystem.Primitive

/** `WelcomeWallBackground`'s veil: the green closes at the floor, where the welcome's text sits. */
private val WelcomeVeil: Brush = Brush.verticalGradient(
    0f to Primitive.Green900.copy(alpha = 0.55f),
    0.12f to Primitive.Green900.copy(alpha = 0.35f),
    0.45f to Primitive.Green900.copy(alpha = 0.75f),
    0.62f to Primitive.Green900.copy(alpha = 0.96f),
    1f to Primitive.Green900,
)

/** Closed under the fields, the covers still readable over them. */
private val FormVeil: Brush = Brush.verticalGradient(
    0f to Primitive.Green900.copy(alpha = 0f),
    0.22f to Primitive.Green900.copy(alpha = 0.25f),
    0.4f to Primitive.Green900.copy(alpha = 0.85f),
    0.5f to Primitive.Green900,
)

/** With the keyboard up, the fields reach the top of the screen. */
private val FoldedVeil: Brush = Brush.verticalGradient(
    0f to Primitive.Green900.copy(alpha = 0.4f),
    0.18f to Primitive.Green900.copy(alpha = 0.9f),
    0.24f to Primitive.Green900,
)

/** `AuthWallVeil`: the green laid over the wall, from the welcome's to the form's. */
@Composable
fun AuthWallVeil(opening: () -> Float, folding: () -> Float) {
    Box(Modifier.fillMaxSize().background(WelcomeVeil))
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = opening() }.background(FormVeil))
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = folding() }.background(FoldedVeil))
}
