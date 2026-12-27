package io.github.quoterg.ironnotes.next

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** The workout comment of a day (CommentSheet.tsx). */
@Composable
fun CommentScreen(state: AppState, date: String) {
    var text by rememberSaveable(date) { mutableStateOf<String?>(null) }
    var stored by rememberSaveable(date) { mutableStateOf<String?>(null) }
    LaunchedEffect(date) {
        if (text != null) return@LaunchedEffect // typed before the app was closed
        val d = state.day
        if (d?.date == date) {
            stored = d.comment.orEmpty()
            text = stored
        } else {
            state.run({ it.day(date) }) { stored = it.comment.orEmpty(); text = stored }
        }
    }
    fun save(value: String) = state.run({ core -> core.putComment(date, value) }) {
        stored = value
        text = value
        state.loadDay(state.date)
        state.close(Screen.Comment(date))
    }

    // Leaving in any way keeps what was typed (Save and Delete have stored it already).
    DisposableEffect(date) {
        onDispose {
            val before = stored
            val now = text
            if (before == null || now == null || now.trim() == before.trim()) return@onDispose
            state.run({ it.putComment(date, now) }) {
                state.loadDay(state.date)
                state.showToast(state.t("commentSaved"), state.t("undo")) {
                    state.run({ it.putComment(date, before) }) { state.loadDay(state.date) }
                }
            }
        }
    }

    Sheet("${state.t("workoutComment")} · ${state.i18n.dayLabel(date)}", { state.back() }, state.t("back")) {
        Column(Modifier.weight(1f).fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Txt(state.t("comment"), muted = true, small = true, modifier = Modifier.padding(bottom = 6.dp))
            Field(text.orEmpty(), { if (text != null) text = it }, state.t("comment"), Modifier.fillMaxWidth(), singleLine = false, minLines = 4)
            Actions {
                Btn(state.t("save"), { save(text.orEmpty()) }, kind = BtnKind.PRIMARY, enabled = text != null)
                if (!text.isNullOrEmpty()) Btn(state.t("delete"), { save("") }, kind = BtnKind.DANGER)
            }
        }
    }
}
