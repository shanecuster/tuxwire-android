package com.shanetalkstech.tuxwire.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * The word "tuxwire" drawn in the classic "figlet standard" lettering, five
 * rows tall and 37 columns wide.
 *
 * It was made once with the `figlet` program and pasted in as a fixed
 * picture, so nothing generates it at run time. It uses plain ASCII only, so
 * it looks the same in every font. Each row is padded with spaces to the
 * same width so the rows line up when stacked. The strings are written as
 * raw strings (`"""..."""`) so the many backslashes need no escaping.
 */
private val TUXWIRE_BANNER: List<String> = listOf(
    """ _                        _          """,
    """| |_ _   ___  ____      _(_)_ __ ___ """,
    """| __| | | \ \/ /\ \ /\ / / | '__/ _ \""",
    """| |_| |_| |>  <  \ V  V /| | | |  __/""",
    """ \__|\__,_/_/\_\  \_/\_/ |_|_|  \___|""",
)

/**
 * Which theme colours the logo cycles through, in order.
 *
 * These are the theme's accent slots. `distinct()` drops repeats, because
 * some themes give two slots the same colour and showing it twice in a row
 * would look like the logo had not changed.
 */
fun bannerColors(colors: TuxwireColors): List<Color> = listOf(
    colors.accentUnread,
    colors.accentSelected,
    colors.accentSaved,
    colors.accentBreaking,
    colors.accentRead,
    colors.accentSkipped,
).distinct()

/**
 * Draws the logo, centred, in one colour.
 *
 * @param color the logo colour (see [bannerColors]).
 */
@Composable
fun Banner(color: Color) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // The rows are joined into one multi-line text so they stack with no
        // gap between them. 13dp makes the 37 columns about 290dp wide, which
        // fits a 360dp-wide phone with room for the side margins.
        //
        // The logo is drawn bold. JetBrains Mono Bold is bundled with the app
        // (see MonoFont), so this is a real bold weight, not a faked one. It
        // is still monospace, so every character keeps the same width and the
        // rows stay lined up. Bold only thickens the strokes, which makes the
        // logo colour stand out more against the background.
        //
        // The size is fixed in dp, not sp. Text in sp grows with the phone's
        // "font size" setting, and this is a picture made of 37 columns of
        // characters: at 130% it wraps and falls apart, and at 200% it fills
        // the whole screen. `13.dp.toSp()` is the size that always comes out
        // as 13dp on screen, whatever the font setting, so the logo keeps its
        // shape. (The words everywhere else still follow the setting.)
        val logoSize = with(LocalDensity.current) { 13.dp.toSp() }
        MonoText(
            text = TUXWIRE_BANNER.joinToString("\n"),
            color = color,
            size = logoSize,
            bold = true,
        )
    }
}
