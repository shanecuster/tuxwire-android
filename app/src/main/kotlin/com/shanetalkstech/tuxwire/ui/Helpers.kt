package com.shanetalkstech.tuxwire.ui

import com.shanetalkstech.tuxwire.log.ErrorLog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import uniffi.tuxwire_ffi.RefreshSummary

/**
 * Runs [block] on a background thread and returns its result.
 *
 * Every call into the Rust database touches a file on disk, and Android forbids
 * (and users hate) doing that on the main thread that draws the screen. Wrapping
 * each call in `onIo { ... }` moves it to `Dispatchers.IO`, a pool of threads
 * meant for waiting on disks and networks.
 *
 * It is a `suspend` function: the calling coroutine pauses until the block
 * finishes, without blocking the screen, then carries on with the result.
 */
suspend fun <T> onIo(block: () -> T): T = withContext(Dispatchers.IO) { block() }

/**
 * Describes what a refresh did, in one short line (plus the first error, if
 * any feed failed), for showing under the refresh button.
 *
 * The counts arrive from Rust as `UInt` (unsigned), which is why the numbers
 * below are written `0u`.
 */
fun RefreshSummary.describe(): String = when {
    // Every feed failed because the network is unreachable.
    offline -> "offline: could not reach any feed"
    // Nothing was tried because there are no feeds.
    attempted == 0u -> "no feeds to refresh"
    // All fine: say how many new articles, or that nothing changed.
    failed == 0u -> if (newArticles == 0u) "up to date" else "$newArticles new"
    // Some feeds failed: count them and show the first reason.
    else -> "$newArticles new, $failed of $attempted feeds failed" +
        (messages.firstOrNull()?.let { "\n$it" } ?: "")
}

/**
 * Writes a refresh's failures to the error log as ONE entry, so a refresh in
 * which many feeds fail cannot flood the log and push older entries (a real
 * crash, say) out of the size-capped file, and so the log stays easy to scan.
 *
 * - When the whole refresh failed because the phone is offline, the entry is
 *   one line ("offline: 12 feeds unreachable") plus the first feed's reason
 *   as a sample, not one block per feed.
 * - Otherwise the entry says how many feeds failed, then lists each reason on
 *   its own line.
 *
 * Call it once per refresh (not from [describe], which can run again on every
 * redraw and would log the same failure repeatedly). Nothing is logged when
 * every feed worked.
 */
fun RefreshSummary.logFailures(source: String) {
    if (failed == 0u) return
    val text = if (offline) {
        "offline: $failed of $attempted feeds unreachable" +
            (messages.firstOrNull()?.let { "\nexample: $it" } ?: "")
    } else {
        "$failed of $attempted feeds failed" +
            messages.joinToString(separator = "") { "\n- $it" }
    }
    ErrorLog.recordMessage(source, text)
}

/**
 * Formats a publish time (seconds since 1970, as Rust sends it) for the
 * article list, in the phone's own time zone, e.g. "Oct 9, 14:30".
 *
 * Dates in another year than [now] carry the year ("Dec 28, 2019, 12:00"), so
 * an old article is not mistaken for one from this week.
 *
 * @param zone the time zone to show the time in (the phone's, unless a test says otherwise).
 * @param now the current moment, used only to tell "this year" from another one.
 */
fun formatPublished(
    epochSeconds: Long,
    zone: ZoneId = ZoneId.systemDefault(),
    now: Instant = Instant.now(),
): String {
    val time = Instant.ofEpochSecond(epochSeconds).atZone(zone)
    // Compare years in the same zone, so the New Year boundary follows the phone's clock.
    val pattern = if (time.year == now.atZone(zone).year) "MMM d, HH:mm" else "MMM d, yyyy, HH:mm"
    return time.format(DateTimeFormatter.ofPattern(pattern))
}

/**
 * Opens [url] in the phone's web browser. Returns `true` if a browser was
 * started, `false` if the address was not a web address or no app can show it.
 *
 * Only `http` and `https` addresses are opened. A feed is outside data we do
 * not control, and an address using some other scheme (`file:`, `intent:` and
 * so on) could ask Android to do something unexpected, so those are refused.
 */
fun openInBrowser(context: Context, url: String): Boolean {
    // Turn the text into a `Uri` (Android's address type) and check its scheme.
    val uri = Uri.parse(url)
    if (uri.scheme != "http" && uri.scheme != "https") return false

    // ACTION_VIEW means "show this to the user"; Android picks the browser.
    // If no app can handle it, `startActivity` throws, which we turn into
    // `false` instead of crashing.
    return try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}

/**
 * Turns whatever the person typed into a feed address: trims spaces and adds
 * `https://` when no scheme was typed, so "example.com/feed" works.
 */
fun normalisedFeedUrl(raw: String): String {
    val trimmed = raw.trim()
    return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
        trimmed
    } else {
        "https://$trimmed"
    }
}

/**
 * Picks the web address out of text shared from another app. Most apps share
 * just the address, but some share a title and the address together ("Great
 * post https://example.com/p"), so the first `http://` or `https://` word wins.
 * Full stops, commas and similar are trimmed off its end (they are almost
 * always the sentence's punctuation, not part of the address). With no address
 * in the text, the text itself is returned (trimmed) and the add-feed form
 * will say it is not a web address.
 */
fun firstWebAddress(text: String): String {
    // `\S+` means "one or more characters that are not blank space".
    val found = Regex("""https?://\S+""", RegexOption.IGNORE_CASE).find(text)
    return (found?.value ?: text).trim().trimEnd('.', ',', ';', ':', '!', '?')
}

/**
 * The words that came with a shared link, if any: the shared text with the web
 * address taken out ("Great post https://example.com/p" gives "Great post").
 * Many apps share "title, then address", so this is usually the page's title.
 * Quote marks, dashes and spaces around it are trimmed. Returns an empty string
 * when the text was only an address, or contained no address at all (then the
 * whole text is not a title but a mistake, and the link screen says so).
 */
fun sharedTitleHint(text: String): String {
    // Without an address in the text there is nothing to separate it from.
    val address = Regex("""https?://\S+""", RegexOption.IGNORE_CASE).find(text) ?: return ""
    // Everything except the address, joined back up: the words before it and
    // the words after it.
    val rest = (text.substring(0, address.range.first) + " " +
        text.substring(address.range.last + 1)).trim()
    // Keep one line only (some apps add blank lines) and trim decoration.
    return rest.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" ")
        .trim('"', '\'', '-', '\u2013', '\u2014', ' ')
}
