package studio.lunabee.nouveaurecit.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import studio.lunabee.nouveaurecit.AppContainer
import studio.lunabee.nouveaurecit.data.CoverWallRepository
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.ui.auth.coverwall.CoverWall
import studio.lunabee.nouveaurecit.ui.common.BackButton
import studio.lunabee.nouveaurecit.ui.common.LocalAppContainer
import studio.lunabee.nouveaurecit.ui.navigation.DeepLink

private const val OPENING_MS: Int = 360
private const val FOLDING_MS: Int = 250

/** The part of the wall kept over the headline when the form is there. */
private val FormHeadroom: Dp = 148.dp

/**
 * `AuthWallView`, the signed-out screen (feature 0115): the wall of covers stays where it is, and what stands
 * on it goes from the welcome's two doors to the account form and back. The headline rises, the first button
 * becomes « Continuer », then the tabs and the fields fade in. With the keyboard up, the headline folds to the
 * app's name, or leaves on a small phone ([AuthWallFold]). An Ex-libris link opened signed out waits for the
 * session, and the welcome says so (issue 143).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthWallScreen(viewModel: AccountFormViewModel, onForgotPassword: () -> Unit) {
    val container: AppContainer = LocalAppContainer.current
    val coverWall: CoverWallRepository = container.coverWall
    val paths: List<String> by coverWall.paths.collectAsStateWithLifecycle()
    val incomingLink: String? by container.incomingLinks.waiting.collectAsStateWithLifecycle()
    val form: AccountForm by viewModel.form.collectAsState()
    val focusManager: FocusManager = LocalFocusManager.current
    var isFormFocused: Boolean by remember { mutableStateOf(false) }
    var screenHeight: Int by remember { mutableIntStateOf(0) }
    val fold: AuthWallFold = with(LocalDensity.current) {
        // Where the keyboard is going, not where it is: the fold is decided once, as it starts to rise.
        val covered: Int = WindowInsets.safeDrawing.getTop(this) + WindowInsets.imeAnimationTarget.getBottom(this)
        AuthWallFold.of(
            isTyping = form.isShown && isFormFocused && WindowInsets.isImeVisible,
            height = (screenHeight - covered).toDp(),
        )
    }
    val opening: State<Float> = animateFloatAsState(if (form.isShown) 1f else 0f, tween(OPENING_MS), label = "opening")
    val folding: State<Float> = animateFloatAsState(if (fold == AuthWallFold.Open) 0f else 1f, tween(FOLDING_MS), label = "folding")
    val compacting: State<Float> = animateFloatAsState(if (fold == AuthWallFold.Compact) 1f else 0f, tween(FOLDING_MS), label = "compacting")
    val close: () -> Unit = {
        focusManager.clearFocus()
        viewModel.close()
    }

    LaunchedEffect(Unit) { coverWall.refresh() }
    BackHandler(enabled = form.isShown, onBack = close)

    Box(Modifier.fillMaxSize().onSizeChanged { screenHeight = it.height }) {
        CoverWall(paths = paths)
        AuthWallVeil(opening = { opening.value }, folding = { folding.value })
        // The keyboard is part of `safeDrawing`: « Continuer » stands on it, the wall behind does not move.
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            Column(Modifier.fillMaxSize()) {
                RisingForm(opening = opening, folding = folding, compacting = compacting, modifier = Modifier.weight(1f)) {
                    AccountFormFields(
                        form = form,
                        viewModel = viewModel,
                        fold = fold,
                        onForgotPassword = {
                            focusManager.clearFocus()
                            onForgotPassword()
                        },
                        modifier = Modifier.onFocusChanged { isFormFocused = it.hasFocus },
                    )
                }
                AuthWallActions(
                    form = form,
                    isLinkWaiting = incomingLink?.let { DeepLink.parse(it) } != null,
                    onOpen = viewModel::open,
                    onSubmit = viewModel::submit,
                )
            }
            AnimatedVisibility(visible = form.isShown, enter = fadeIn(), exit = fadeOut()) {
                Box(Modifier.testTag("auth.back")) { BackButton(onBack = close, tint = RecitTheme.colors.foregroundDefault) }
            }
        }
    }
}

/**
 * The headline and the form under it, moved as one piece between the floor of the screen, where the welcome
 * stands on its buttons, and [FormHeadroom] under its top. The room over the headline is what gives way on a
 * small screen, never a line of text. The form stays until the headline is back down, already faded out.
 */
@Composable
private fun RisingForm(
    opening: State<Float>,
    folding: State<Float>,
    compacting: State<Float>,
    modifier: Modifier = Modifier,
    form: @Composable () -> Unit,
) {
    val hasForm: Boolean by remember(opening) { derivedStateOf { opening.value > 0f } }
    Layout(
        contents = listOf(
            { AuthWallHeadline(folding = { folding.value }, compacting = { compacting.value }) },
            {
                if (hasForm) {
                    Box(Modifier.graphicsLayer { alpha = (opening.value * 2 - 1).coerceIn(0f, 1f) }) { form() }
                }
            },
        ),
        modifier = modifier.verticalScroll(rememberScrollState()),
    ) { (headlineMeasurables, formMeasurables), constraints ->
        val loose: Constraints = constraints.copy(minHeight = 0)
        val headline: Placeable = headlineMeasurables.single().measure(loose)
        val fields: Placeable? = formMeasurables.firstOrNull()?.measure(loose)
        // A vertical scroll lifts the maximum height, and keeps the viewport's as the minimum.
        val viewport: Int = constraints.minHeight
        val blockHeight: Int = headline.height + (fields?.height ?: 0)
        val floor: Int = (viewport - headline.height).coerceAtLeast(0)
        val headroom: Int = (FormHeadroom.toPx() * (1 - folding.value)).toInt().coerceAtMost((viewport - blockHeight).coerceAtLeast(0))
        layout(constraints.maxWidth, maxOf(viewport, blockHeight)) {
            val top: Int = lerp(floor, headroom, opening.value)
            headline.place(0, top)
            fields?.place(0, top + headline.height)
        }
    }
}
