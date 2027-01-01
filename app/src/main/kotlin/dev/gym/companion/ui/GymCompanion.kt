package dev.gym.companion.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.gym.companion.GymViewModel
import dev.gym.companion.R
import dev.gym.companion.model.Logbook

/** Everything inside the activity: space for the system bars, the current page and storage errors. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GymCompanion(vm: GymViewModel, theme: Theme, changeTheme: (Theme) -> Unit) {
    val book = vm.book
    Box(
        Modifier.fillMaxSize().background(Ink)
            .windowInsetsPadding(WindowInsets.safeDrawing.union(WindowInsets.navigationBarsIgnoringVisibility)),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (book == null) {
            CircularProgressIndicator(Modifier.align(Alignment.Center))
        } else {
            Pages(vm, book, theme, changeTheme)
        }
        vm.error?.let {
            AlertDialog(
                onDismissRequest = {},
                title = { Text(stringResource(R.string.error_title)) },
                text = { Text(stringResource(it)) },
                confirmButton = {
                    TextButton(onClick = vm::dismissError) {
                        Text(stringResource(if (book == null) R.string.try_again else R.string.ok))
                    }
                },
            )
        }
    }
}

// The current page is one of these names or the ID of a past gym day.
private const val HOME = "home"
private const val TODAY = "active"
private const val HISTORY = "history"
private const val SETTINGS = "settings"

@Composable
private fun Pages(vm: GymViewModel, book: Logbook, theme: Theme, changeTheme: (Theme) -> Unit) {
    var page by rememberSaveable { mutableStateOf(HOME) }
    val back = {
        page = if (page in listOf(TODAY, HISTORY, SETTINGS)) HOME else HISTORY
    }
    BackHandler(enabled = page != HOME, onBack = back)
    Box(Modifier.widthIn(max = 680.dp).fillMaxSize()) {
        when (page) {
            HOME -> HomeScreen(
                active = book.active,
                start = {
                    if (book.active == null) {
                        vm.commit(book.start()) { page = TODAY }
                    } else {
                        page = TODAY
                    }
                },
                history = { page = HISTORY },
                settings = { page = SETTINGS },
            )

            SETTINGS -> SettingsScreen(vm, theme, changeTheme, back)

            HISTORY -> HistoryScreen(book.history, back) { page = it }

            else -> {
                val live = page == TODAY
                val day = if (live) book.active else book.history.find { it.id == page }
                if (day == null) {
                    LaunchedEffect(Unit) { page = HOME }
                } else {
                    key(day.id) {
                        DayScreen(
                            day = day,
                            live = live,
                            back = back,
                            finish = { vm.commit(book.finish()) { page = HOME } },
                            deleteDay = { vm.commit(book.deletePastDay(day.id)) { page = HISTORY } },
                            save = { updated, done -> vm.commit(book.update(updated), done) },
                        )
                    }
                }
            }
        }
    }
}
