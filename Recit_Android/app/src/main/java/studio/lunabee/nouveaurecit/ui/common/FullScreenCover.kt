package studio.lunabee.nouveaurecit.ui.common

import android.os.Build
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.times
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Precision
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.network.ImageUrl
import studio.lunabee.nouveaurecit.ui.navigation.CoversTabs
import java.util.function.Consumer
import kotlin.math.abs
import kotlin.math.roundToInt

/*
 * iOS `FullScreenCoverView` + `FullScreenCoverImage` (features 0029, 0081, 0085 and 0106), the Plein écran: a
 * book's cover, a reader's, a group's or an author's photo, or an empty screen's painting with its caption, alone
 * over the screen it opened from and
 * fitted to the whole of it. That screen shows through blurred under the theme's veil, or is hidden by
 * the veil made opaque when there is no blur to be had ([FullScreenBackdrop]). Double-tap to fill the
 * screen and again to fit it, pinch to look closer, drag to move around a magnified picture, swipe a
 * fitted one down or « Fermer » to go back. The arithmetic between gestures is [CoverZoom]'s.
 */

/**
 * The memory-cache key the picture a Plein écran opens from is stored under, so that the Plein écran can
 * draw it on its first frame while the full-size image loads.
 */
internal fun fullScreenMemoryCacheKey(url: String): String = FullScreenPicture.Remote(url).memoryCacheKey

/** How long the veil behind the picture takes to come in, as on iOS. */
private const val BackdropFadeMillis: Int = 300

/** How far the window behind is blurred once the veil is in: about iOS's Regular material. */
private val BackdropBlurRadius: Dp = 30.dp

/** The Plein écran of [url], which TalkBack reads as [contentDescription] — « Couverture », « Photo ». */
@Composable
internal fun FullScreenCoverDialog(url: String, contentDescription: String, onDismiss: () -> Unit) {
    FullScreenCoverDialog(picture = FullScreenPicture.Remote(url), contentDescription = contentDescription, onDismiss = onDismiss)
}

/** The Plein écran of [picture], over its [caption] when it has one. */
@Composable
internal fun FullScreenCoverDialog(
    picture: FullScreenPicture,
    contentDescription: String,
    onDismiss: () -> Unit,
    caption: FullScreenCaption? = null,
) {
    CoversTabs()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val view: View = LocalView.current
        val window: Window? = (view.parent as? DialogWindowProvider)?.window
        val blurRadius: Int = with(LocalDensity.current) { BackdropBlurRadius.roundToPx() }
        val backdrop: FullScreenBackdrop = FullScreenBackdrop.of(
            sdkInt = Build.VERSION.SDK_INT,
            isCrossWindowBlurEnabled = window != null && rememberCrossWindowBlurEnabled(window.windowManager),
        )
        ImmersiveDialogWindow(window = window, view = view, isDark = RecitTheme.colors.isDark)
        FullScreenCover(
            picture = picture,
            caption = caption,
            contentDescription = contentDescription,
            backdrop = backdrop,
            onBackdropLevel = { level ->
                window?.blurBehind(if (backdrop == FullScreenBackdrop.Blurred) (blurRadius * level).roundToInt() else 0)
            },
            onClose = onDismiss,
        )
    }
}

/**
 * The dialog's window without the platform's dim — the veil fades in on its own, rather than a grey one
 * being there from the first frame — and without the status bar, as on iOS. The navigation bar's buttons
 * follow the theme, the veil being light or dark with it.
 */
@Composable
private fun ImmersiveDialogWindow(window: Window?, view: View, isDark: Boolean) {
    DisposableEffect(window, isDark) {
        if (window != null) {
            window.setDimAmount(0f)
            val controller: WindowInsetsControllerCompat = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.statusBars())
            controller.isAppearanceLightNavigationBars = !isDark
        }
        onDispose { }
    }
}

/**
 * Whether the system allows cross-window blur, which it may stop and resume while the Plein écran is open.
 * Never before Android 12, which has none.
 */
@Composable
private fun rememberCrossWindowBlurEnabled(windowManager: WindowManager): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
    var isEnabled: Boolean by remember(windowManager) { mutableStateOf(windowManager.isCrossWindowBlurEnabled) }
    DisposableEffect(windowManager) {
        val listener: Consumer<Boolean> = Consumer { isEnabled = it }
        windowManager.addCrossWindowBlurEnabledListener(listener)
        onDispose { windowManager.removeCrossWindowBlurEnabledListener(listener) }
    }
    return isEnabled
}

/** Blurs whatever lies behind the window by [radius] pixels, or stops blurring it at 0. Nothing before Android 12. */
private fun Window.blurBehind(radius: Int) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || attributes.blurBehindRadius == radius) return
    if (radius > 0) {
        addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
    } else {
        clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
    }
    attributes = attributes.apply { blurBehindRadius = radius }
}

/**
 * The picture over the veil. [onBackdropLevel] is told how far in the veil is, from 0 to 1, each time
 * that changes — fading in, then out with a swipe down —, for the blur behind to follow it. A [caption] hangs from
 * the fitted picture's bottom edge, which leaves it a [CaptionRoom], and scrolls when that is too short; it steps
 * aside while the picture is magnified.
 */
@Composable
private fun FullScreenCover(
    picture: FullScreenPicture,
    caption: FullScreenCaption?,
    contentDescription: String,
    backdrop: FullScreenBackdrop,
    onBackdropLevel: (Float) -> Unit,
    onClose: () -> Unit,
) {
    val close: () -> Unit by rememberUpdatedState(onClose)
    val blurBehind: (Float) -> Unit by rememberUpdatedState(onBackdropLevel)
    // What the previous gestures left, and the gesture in flight on top of it.
    var zoom: CoverZoom by remember { mutableStateOf(CoverZoom()) }
    var pinch: Float by remember { mutableFloatStateOf(1f) }
    var pan: Offset by remember { mutableStateOf(Offset.Zero) }
    // How far a fitted picture has been swiped down, towards closing.
    var swipe: Float by remember { mutableFloatStateOf(0f) }
    var gesturing: Boolean by remember { mutableStateOf(false) }
    var screen: Size by remember { mutableStateOf(Size.Zero) }
    var intrinsic: Size by remember { mutableStateOf(Size.Unspecified) }
    var loading: Boolean by remember { mutableStateOf(true) }
    var captionHeight: Int by remember { mutableIntStateOf(0) }
    val fade: Animatable<Float, *> = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        fade.animateTo(1f, tween(BackdropFadeMillis, easing = LinearOutSlowInEasing))
    }
    // Kept free above the picture as well as under it, so the picture stays centred.
    val density: Density = LocalDensity.current
    val captionRoom = CaptionRoom(
        screenHeight = screen.height,
        gap = with(density) { Spacing.large.toPx() },
        bottomInset = WindowInsets.safeDrawing.getBottom(density).toFloat(),
    )
    val captionReserve: Float = if (caption == null) 0f else captionRoom.reserve(captionHeight)
    val fitted: Size = remember(intrinsic, screen, captionReserve) {
        if (intrinsic.isSpecified && intrinsic.minDimension > 0f && screen.minDimension > 0f) {
            val room = Size(screen.width, screen.height - 2 * captionReserve)
            intrinsic.times(ContentScale.Fit.computeScaleFactor(intrinsic, room))
        } else {
            Size.Zero
        }
    }
    LaunchedEffect(fitted, screen) { zoom = zoom.measure(fitted = fitted, screen = screen) }

    // Followed at once under a finger, eased when a gesture ends or a double tap toggles.
    val shown: CoverZoom = zoom.pinching(pinch).panning(pan)
    val floatSpec: AnimationSpec<Float> = if (gesturing) snap() else spring(stiffness = Spring.StiffnessMediumLow)
    val offsetSpec: AnimationSpec<Offset> = if (gesturing) snap() else spring(stiffness = Spring.StiffnessMediumLow)
    val scale: Float by animateFloatAsState(shown.scale, floatSpec, label = "coverScale")
    val offset: Offset by animateOffsetAsState(shown.offset, offsetSpec, label = "coverOffset")
    val swiped: Float by animateFloatAsState(swipe, floatSpec, label = "coverSwipe")
    val captionAlpha: Float by animateFloatAsState(if (shown.isZoomed) 0f else 1f, label = "captionAlpha")
    // Read where it is drawn, and by the blur behind, so the fade and the swipe redraw and recompose nothing.
    val backdropLevel: () -> Float = {
        val swipeFade: Float = if (screen.height > 0f) (swiped / screen.height * 2f).coerceIn(0f, 1f) else 0f
        fade.value * (1f - swipeFade)
    }

    LaunchedEffect(backdrop) {
        snapshotFlow(backdropLevel).collect { blurBehind(it) }
    }

    val context = LocalContext.current
    val request: ImageRequest = remember(picture) {
        ImageRequest.Builder(context)
            .fullScreen(picture)
            .placeholderMemoryCacheKey(picture.memoryCacheKey)
            .crossfade(true)
            .build()
    }

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = backdropLevel() }
                .background(backdrop.veil(RecitTheme.colors)),
        )
        Box(
            Modifier
                .fillMaxSize()
                .onSizeChanged { screen = it.toSize() }
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = { zoom = zoom.toggle() })
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        var pastSlop = false
                        var slopZoom = 1f
                        var slopPan: Offset = Offset.Zero
                        // A second finger makes it a pinch, never a swipe to close.
                        var pinches = false
                        do {
                            val event = awaitPointerEvent()
                            val cancelled: Boolean = event.changes.any { it.isConsumed }
                            if (!cancelled) {
                                val zoomChange: Float = event.calculateZoom()
                                val panChange: Offset = event.calculatePan()
                                if (event.changes.count { it.pressed } > 1 && !pinches) {
                                    pinches = true
                                    swipe = 0f
                                }
                                if (!pastSlop) {
                                    slopZoom *= zoomChange
                                    slopPan += panChange
                                    val zoomMotion: Float = abs(1f - slopZoom) * event.calculateCentroidSize(useCurrent = false)
                                    pastSlop = zoomMotion > viewConfiguration.touchSlop || slopPan.getDistance() > viewConfiguration.touchSlop
                                    gesturing = pastSlop
                                }
                                if (pastSlop) {
                                    if (pinches || zoom.isZoomed) {
                                        pinch *= zoomChange
                                        pan += panChange
                                    } else {
                                        swipe = (swipe + panChange.y).coerceAtLeast(0f)
                                    }
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                }
                            }
                        } while (!cancelled && event.changes.any { it.pressed })

                        if (pastSlop) {
                            if (pinches || zoom.isZoomed) {
                                zoom = zoom.endPinch(pinch).endPan(pan)
                            } else if (CoverZoom.closesOnRelease(swipe, screen.height)) {
                                close()
                            }
                        }
                        pinch = 1f
                        pan = Offset.Zero
                        swipe = 0f
                        gesturing = false
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                onState = { state ->
                    state.painter?.intrinsicSize?.takeIf { it.isSpecified }?.let { intrinsic = it }
                    loading = state is AsyncImagePainter.State.Loading && state.painter == null
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y + swiped
                    }
                    .padding(vertical = with(density) { captionReserve.toDp() }),
            )
            if (loading) {
                CircularProgressIndicator(color = RecitTheme.colors.foregroundSecondary)
            }
        }
        if (caption != null) {
            FullScreenCaptionText(
                caption = caption,
                // A scroll takes the swipes and pinches over it from the picture: none when it fits, nor while faded out.
                scrolls = captionRoom.isFull(captionHeight) && !shown.isZoomed,
                modifier = Modifier
                    .onSizeChanged { captionHeight = it.height }
                    .graphicsLayer {
                        alpha = if (fitted == Size.Zero) 0f else captionAlpha * backdropLevel()
                        translationY = (screen.height + fitted.height) / 2f + captionRoom.gap + swiped
                    }
                    .heightIn(max = with(density) { captionRoom.maxCaptionHeight.toDp() }),
            )
        }
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.TopEnd) {
            // Light on the light veil, dark on the dark one: legible over either, and over the picture.
            FilledIconButton(
                onClick = close,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = RecitTheme.colors.backgroundSecondary,
                    contentColor = RecitTheme.colors.foregroundDefault,
                ),
                modifier = Modifier.padding(Spacing.medium),
            ) {
                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_close))
            }
        }
    }
}

/** The largest a shipped picture is, on its long side: asked for by name, since a `nodpi` one has no density to be drawn at its own size by. */
private const val RESOURCE_LONG_SIDE: Int = 1600

private fun ImageRequest.Builder.fullScreen(picture: FullScreenPicture): ImageRequest.Builder = when (picture) {
    is FullScreenPicture.Remote -> data(ImageUrl.fullScreen(picture.url)).size(coil3.size.Size.ORIGINAL)
    is FullScreenPicture.Resource -> data(picture.id).size(RESOURCE_LONG_SIDE).precision(Precision.INEXACT)
}
