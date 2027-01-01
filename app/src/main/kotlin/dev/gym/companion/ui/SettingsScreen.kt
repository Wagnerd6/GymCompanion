package dev.gym.companion.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.gym.companion.BuildConfig
import dev.gym.companion.GymViewModel
import dev.gym.companion.R

@Composable
fun SettingsScreen(vm: GymViewModel, theme: Theme, changeTheme: (Theme) -> Unit, back: () -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState())) {
        PageTop(stringResource(R.string.settings), back = back)
        Column(Modifier.padding(20.dp)) {
            Heading(R.string.color_theme)
            Spacer(Modifier.height(14.dp))
            ThemePicker(theme, changeTheme)
            Spacer(Modifier.height(28.dp))
            Heading(R.string.workout_history)
            Spacer(Modifier.height(8.dp))
            Explanation(R.string.workout_history_text)
            HistoryActions(vm)
            Spacer(Modifier.height(22.dp))
            Heading(R.string.full_backup)
            Spacer(Modifier.height(8.dp))
            Explanation(R.string.full_backup_text)
            BackupActions(vm)
            Spacer(Modifier.height(20.dp))
            HorizontalDivider(color = Rule)
            Row(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
                Text(stringResource(R.string.current_version), Modifier.weight(1f), color = Muted)
                Text(BuildConfig.VERSION_NAME, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun Heading(@StringRes text: Int) = Text(stringResource(text), fontWeight = FontWeight.Bold, fontSize = 20.sp)

@Composable
private fun Explanation(@StringRes text: Int) =
    Text(stringResource(text), color = Muted, fontSize = 15.sp, lineHeight = 22.sp)

@Composable
private fun ThemePicker(theme: Theme, pick: (Theme) -> Unit) {
    Column(Modifier.clip(RoundedCornerShape(18.dp)).background(Surface).selectableGroup()) {
        for (option in Theme.entries) {
            Row(
                Modifier.fillMaxWidth()
                    .selectable(theme == option, role = Role.RadioButton) { pick(option) }
                    .padding(horizontal = 18.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(28.dp).background(option.tint, CircleShape))
                Text(stringResource(option.label), Modifier.padding(start = 16.dp).weight(1f), fontSize = 17.sp)
                if (theme == option) Glyph(Symbol.Check, accent)
            }
        }
    }
}
