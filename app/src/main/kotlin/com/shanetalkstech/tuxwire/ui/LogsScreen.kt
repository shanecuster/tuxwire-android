package com.shanetalkstech.tuxwire.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shanetalkstech.tuxwire.log.ErrorLog

/**
 * The error log: what went wrong in the app, newest first.
 *
 * The log lives only on this phone (see [ErrorLog]). It leaves the phone only
 * when the person taps "copy" or "share" here, so they can paste it into a bug
 * report or send it to the developer, and look at it first.
 *
 * Reached from the About tab.
 */
@Composable
fun LogsScreen(onHome: () -> Unit, onBack: () -> Unit) {
    val colors = LocalTuxwireColors.current
    val context = LocalContext.current

    // Bumped after a clear, so the list is read from the file again.
    var version by remember { mutableIntStateOf(0) }

    // Read the log in the background (null while loading). Each entry is the
    // header line plus the details; the first line starts with "@@ ", the
    // file's own separator, which is not shown.
    val entries by produceState<List<String>?>(null, version) {
        value = onIo { ErrorLog.entries().map { it.removePrefix("@@ ") } }
    }

    // True while the "clear the log?" question is showing. Saved across
    // rotation so turning the phone does not dismiss the question.
    var confirmingClear by rememberSaveable { mutableStateOf(false) }

    // A short line saying what just happened ("copied", "cleared").
    var notice by remember { mutableStateOf("") }

    val list = entries

    PinnedLayout(
        top = { TopBar(path = "tuxwire / about / logs", onHome = onHome) },
        bottom = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (notice.isNotEmpty()) MonoText(notice, colors.textMuted)

                if (confirmingClear) {
                    // The same "are you sure?" panel the app uses elsewhere.
                    TuiPanel(title = "clear the log?", modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            MonoText(
                                "This deletes every entry from this phone. It cannot be undone.",
                                colors.textPrimary,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                TuiButton(
                                    label = "yes, clear",
                                    onClick = {
                                        confirmingClear = false
                                        notice = if (ErrorLog.clear()) {
                                            "cleared"
                                        } else {
                                            "error: the log file could not be removed"
                                        }
                                        version++
                                    },
                                )
                                TuiButton(
                                    label = "cancel",
                                    onClick = {
                                        confirmingClear = false
                                        notice = "kept: the log was not changed"
                                    },
                                )
                            }
                        }
                    }
                }

                BottomBar {
                    TuiButton(label = "back", onClick = onBack)
                    // Copy, share and clear only make sense when there is
                    // something to copy, share or clear.
                    val has = !list.isNullOrEmpty()
                    TuiButton(
                        label = "copy",
                        enabled = has,
                        onClick = {
                            notice = if (copyToClipboard(context, joinForSharing(list.orEmpty()))) {
                                "copied to the clipboard"
                            } else {
                                "error: could not reach the clipboard"
                            }
                        },
                    )
                    TuiButton(
                        label = "share",
                        enabled = has,
                        onClick = {
                            notice = if (shareText(context, joinForSharing(list.orEmpty()))) {
                                ""
                            } else {
                                "error: no app can receive shared text"
                            }
                        },
                    )
                    TuiButton(
                        label = "clear",
                        enabled = has && !confirmingClear,
                        onClick = {
                            notice = ""
                            confirmingClear = true
                        },
                    )
                }
            }
        },
    ) {
        when {
            list == null -> MonoText("loading...", colors.textMuted)
            list.isEmpty() -> MonoText(
                "no errors logged. Anything that goes wrong in the app is written here, " +
                    "and the oldest entries are dropped to keep the file small.",
                colors.textMuted,
            )
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // One block per entry. The header line (time | version | source)
                // is bold; the details under it are muted.
                items(list) { entry ->
                    val header = entry.substringBefore('\n')
                    val details = entry.substringAfter('\n', "").trimEnd()
                    Column {
                        MonoText(header, colors.accentSelected, bold = true)
                        if (details.isNotEmpty()) {
                            MonoText(details, colors.textMuted, size = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

/**
 * The whole log as one piece of text for copying or sharing: a first line
 * naming the app and Android version, then each entry (newest first) with a
 * blank line between.
 */
private fun joinForSharing(entries: List<String>): String {
    val head = "tuxwire error log (Android ${android.os.Build.VERSION.RELEASE}, " +
        "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL})"
    return head + "\n\n" + entries.joinToString("\n") { it.trimEnd() + "\n" }
}

/** Puts [text] on the clipboard. Returns false if Android has no clipboard to give. */
private fun copyToClipboard(context: Context, text: String): Boolean {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        ?: return false
    return try {
        clipboard.setPrimaryClip(ClipData.newPlainText("tuxwire error log", text))
        true
    } catch (e: RuntimeException) {
        false
    }
}

/**
 * Opens Android's share sheet with [text], so the person picks where it goes
 * (mail, a note, a chat...). Returns false if no app can take text.
 */
private fun shareText(context: Context, text: String): Boolean {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "tuxwire error log")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    return try {
        context.startActivity(Intent.createChooser(send, "Share error log"))
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}
