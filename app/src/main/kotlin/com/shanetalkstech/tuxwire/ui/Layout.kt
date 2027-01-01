package com.shanetalkstech.tuxwire.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * The frame shared by every main screen: a bar pinned at the top, a bar
 * pinned at the bottom, and a middle that takes all the space left over.
 *
 * Only the middle scrolls (the caller makes it scrollable), so the controls
 * in the two bars never move. The bottom bar sits where a thumb rests, which
 * makes the app usable with one hand on a large phone.
 *
 * @param top what to show in the top bar (title, home button, ...).
 * @param bottom what to show in the bottom bar (usually a [BottomBar], with
 *   any status message above it).
 * @param content the middle. It is given all the remaining height, and
 *   should scroll itself if it can be taller than that.
 */
@Composable
fun PinnedLayout(
    top: @Composable () -> Unit,
    bottom: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        top()
        Rule()
        // `weight(1f)` means "take whatever height the other children left".
        Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp)) {
            content()
        }
        Rule()
        bottom()
    }
}

/**
 * A row of controls spread evenly across the width, for the bottom bar.
 *
 * `SpaceEvenly` puts equal gaps before, between and after the children, so
 * two buttons sit at roughly a third and two thirds of the width.
 *
 * It is a [FlowRow]: when the buttons do not fit side by side (a large "font
 * size" setting), whole buttons move to a second line instead of each one
 * breaking its own label across lines. At normal size it looks the same as a
 * plain row.
 *
 * @param content the buttons, laid out left to right.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BottomBar(content: @Composable () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        content()
    }
}

/**
 * The top line of every screen except home: a "home" button that jumps
 * straight back to the feed list, then where you are ("tuxwire / linux").
 *
 * @param path the breadcrumb text.
 * @param onHome called by the home button.
 */
@Composable
fun TopBar(path: String, onHome: () -> Unit) {
    val colors = LocalTuxwireColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TuiButton(label = "home", onClick = onHome)
        MonoText(path, colors.accentSelected, bold = true)
    }
}

/**
 * The widest a form, a settings page or a reading page should get. On a phone
 * the screen is narrower than this, so nothing changes; on an unfolded
 * foldable or a tablet the page stays a comfortable column in the middle
 * instead of stretching its text and boxes across the whole screen.
 */
val MAX_CONTENT_WIDTH = 640.dp

/**
 * Centres [content] in a column no wider than [MAX_CONTENT_WIDTH].
 *
 * @param enabled when `false` the content is drawn as it is, full width. The
 *   lists (feeds, articles, saved, read later) pass `false`: long titles are
 *   better with the room.
 * @param content the screen to draw.
 */
@Composable
fun CappedWidth(enabled: Boolean, content: @Composable () -> Unit) {
    if (enabled) {
        // The outer box fills the screen and centres its child at the top; the
        // inner one is at most 640dp wide (`widthIn`) and, being asked to fill
        // the width, takes exactly that on a wide screen or all of it on a phone.
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Box(modifier = Modifier.fillMaxHeight().widthIn(max = MAX_CONTENT_WIDTH).fillMaxWidth()) {
                content()
            }
        }
    } else {
        content()
    }
}

/** A thin line in the theme's border colour, separating a bar from the middle. */
@Composable
private fun Rule() {
    val colors = LocalTuxwireColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(colors.panelBorder),
    )
}
