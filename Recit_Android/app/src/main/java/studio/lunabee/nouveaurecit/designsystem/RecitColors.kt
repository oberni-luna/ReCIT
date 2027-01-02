package studio.lunabee.nouveaurecit.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * The semantic colours of `DesignSystem/Tokens/Color.swift`, light and dark.
 *
 * Code is the source of truth, exactly as on iOS: a screen reads `RecitTheme.colors.foregroundTinted`,
 * never a literal `Color`.
 */
@Immutable
data class RecitColors(
    val foregroundDefault: Color,
    val foregroundInverse: Color,
    val foregroundDisable: Color,
    val foregroundSecondary: Color,
    val foregroundTinted: Color,
    val foregroundTintedInverse: Color,
    val foregroundError: Color,
    val foregroundPlaceholder: Color,
    val backgroundDefault: Color,
    val backgroundInverse: Color,
    val backgroundDisable: Color,
    val backgroundSecondary: Color,
    val backgroundTinted: Color,
    val backgroundTintedInverse: Color,
    val backgroundError: Color,
    /** Behind a tab's root list (feature 0039): its cells read as cards on it. */
    val backgroundGrouped: Color,
    /** Behind a list shown in a sheet — the profile — a step above [backgroundGrouped]. */
    val backgroundGroupedElevated: Color,
    /** A grouped list's cells, on either of the two above. */
    val backgroundGroupedCell: Color,
    /**
     * Behind a form and the book screen's cells (iOS feature 0054). In dark, `gray/800`: the cards sit a
     * step *below* the ground, [backgroundFormCell] over it.
     */
    val backgroundForm: Color,
    /** A form's cards, and the book screen's cells: white in light; in dark, [backgroundShade]'s veil over [backgroundForm]. */
    val backgroundFormCell: Color,
    /** Figma's `background/shade`: a veil that darkens whatever it lies on — by nothing in light, black at 40 % in dark. */
    val backgroundShade: Color,
    /**
     * iOS's Regular material, behind the Plein écran (feature 0085): a translucent veil of the theme over
     * the window behind, which Android blurs from Android 12.
     */
    val backgroundMaterial: Color,
    val borderDefault: Color,
    val isDark: Boolean,
) {
    /**
     * What floats above a screen — a sheet, a menu, a dialog, the snackbar. Android only: in dark
     * it is one step lighter than the screen, so elevation reads the right way round.
     */
    val backgroundRaised: Color get() = if (isDark) backgroundSecondary else backgroundDefault

    /**
     * The book screen's ground. Android only: the forms' in dark (iOS feature 0054), so the book and the
     * « Modifier l'édition » it opens are one surface; white in light, where the book screen has always
     * been white on Android, cells and ground alike.
     */
    val backgroundBook: Color get() = if (isDark) backgroundForm else backgroundDefault

    val borderTinted: Color get() = foregroundTinted
    val borderError: Color get() = foregroundError

    companion object {
        val Light: RecitColors = RecitColors(
            foregroundDefault = Primitive.Gray900,
            foregroundInverse = Primitive.Gray50,
            foregroundDisable = Primitive.Gray400,
            foregroundSecondary = Color.Black.copy(alpha = 0.5f),
            foregroundTinted = Primitive.Green700,
            foregroundTintedInverse = Primitive.Green100,
            foregroundError = Primitive.Red800,
            foregroundPlaceholder = Color.Black.copy(alpha = 0.4f),
            backgroundDefault = Primitive.Gray0,
            backgroundInverse = Primitive.Gray900,
            backgroundDisable = Primitive.Gray200,
            backgroundSecondary = Primitive.Gray50,
            backgroundTinted = Primitive.Green100,
            backgroundTintedInverse = Primitive.Green800,
            backgroundError = Primitive.Red100,
            backgroundGrouped = Primitive.Gray50,
            backgroundGroupedElevated = Primitive.Gray50,
            backgroundGroupedCell = Primitive.Gray0,
            backgroundForm = Primitive.Gray50,
            backgroundFormCell = Primitive.Gray0,
            backgroundShade = Color.Black.copy(alpha = 0f),
            backgroundMaterial = Primitive.Gray0.copy(alpha = 0.7f),
            borderDefault = Color.Black.copy(alpha = 0.1f),
            isDark = false,
        )

        val Dark: RecitColors = RecitColors(
            foregroundDefault = Primitive.Gray50,
            foregroundInverse = Primitive.Gray900,
            foregroundDisable = Color.White.copy(alpha = 0.5f),
            foregroundSecondary = Color.White.copy(alpha = 0.6f),
            foregroundTinted = Primitive.Green200,
            foregroundTintedInverse = Primitive.Green900,
            foregroundError = Primitive.Red400,
            foregroundPlaceholder = Color.White.copy(alpha = 0.3f),
            backgroundDefault = Primitive.Gray1000,
            backgroundInverse = Primitive.Gray200,
            backgroundDisable = Color.White.copy(alpha = 0.1f),
            backgroundSecondary = Primitive.Gray800,
            backgroundTinted = Primitive.Green900,
            backgroundTintedInverse = Primitive.Green200,
            backgroundError = Primitive.Gray700,
            backgroundGrouped = Primitive.Gray1000,
            backgroundGroupedElevated = Primitive.Gray900,
            backgroundGroupedCell = Primitive.Gray800,
            backgroundForm = Primitive.Gray800,
            // The shade's veil spelled out, as on iOS.
            backgroundFormCell = Color.Black.copy(alpha = 0.4f),
            backgroundShade = Color.Black.copy(alpha = 0.4f),
            backgroundMaterial = Primitive.Gray900.copy(alpha = 0.7f),
            borderDefault = Color.White.copy(alpha = 0.1f),
            isDark = true,
        )
    }
}

/** the colour sets of `Assets.xcassets`. Only the design system reads these. */
object Primitive {
    val Gray0: Color = Color(0xFFFFFFFF)
    val Gray50: Color = Color(0xFFF1F1F1)
    val Gray200: Color = Color(0xFFE8ECE6)
    val Gray400: Color = Color(0xFFAFAFAF)
    val Gray500: Color = Color(0xFF959A92)
    val Gray600: Color = Color(0xFF7E837C)
    val Gray700: Color = Color(0xFF2D2D2D)
    val Gray800: Color = Color(0xFF2A2A2A)
    val Gray900: Color = Color(0xFF191919)
    val Gray1000: Color = Color(0xFF000000)
    val Green100: Color = Color(0xFFF2FAE9)
    val Green200: Color = Color(0xFFE7FFCE)
    val Green300: Color = Color(0xFFD8FFB1)
    val Green400: Color = Color(0xFFB6DA9F)
    val Green500: Color = Color(0xFF90CF8E)
    val Green600: Color = Color(0xFF579F66)
    val Green700: Color = Color(0xFF558154)
    val Green800: Color = Color(0xFF3A5A40)
    val Green900: Color = Color(0xFF344E41)
    val Red100: Color = Color(0xFFF1E4DB)
    val Red200: Color = Color(0xFFFFA399)
    val Red400: Color = Color(0xFFE14D4D)
    val Red800: Color = Color(0xFF821F1F)
    val Yellow300: Color = Color(0xFFFDF1A8)
    val Yellow400: Color = Color(0xFFF5D36E)
}

/** `Features/Shelves/ShelfPalette.swift` — the paper labels, in both appearances. */
object ShelfPalette {
    val Parchment: Color = Color(0xFFE4DAC4)
    val LabelPaper: Color = Primitive.Gray0

    /** The paper in dark mode: cream and a step down, so a tag does not glare on black. */
    val LabelPaperDark: Color = Color(0xFFE2DCCD)
    val LabelInk: Color = Primitive.Gray900
    val LabelInkSecondary: Color = Primitive.Gray900.copy(alpha = 0.5f)
    val LabelLink: Color = Primitive.Green700

    /** A painted spine's title on a light strip. */
    val SpineInk: Color = Primitive.Gray800

    /** A spine's title on the parchment, while its cover loads and for a book without one. */
    val ParchmentInk: Color = Color(0xFF3A2E24)
}

/** iOS's `paintingMat*` and `Shadow.painting*` tokens: a painting's mat and shades on an empty screen, in both appearances. */
object PaintingPalette {
    /** The off-white mat between a painting and its frame. */
    val Mat: Color = Color(0xFFFAF8F3)

    /** The hairline where the mat's bevel meets the painting. */
    val MatBevel: Color = Color.Black.copy(alpha = 0.18f)

    /** The frame's shade on the wall. */
    val FrameShadow: Color = Color.Black.copy(alpha = 0.35f)

    /** The frame's shade on the mat. */
    val MatShadow: Color = Color.Black.copy(alpha = 0.3f)
}

val LocalRecitColors = staticCompositionLocalOf { RecitColors.Light }
