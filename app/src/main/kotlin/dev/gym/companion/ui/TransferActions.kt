package dev.gym.companion.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import dev.gym.companion.GymViewModel
import dev.gym.companion.R
import java.time.LocalDate

/** Moves finished gym days between devices as a readable JSON file. */
@Composable
fun HistoryActions(vm: GymViewModel) {
    val context = LocalContext.current
    val resources = LocalResources.current
    fun notify(message: String) = Toast.makeText(context, message, Toast.LENGTH_LONG).show()

    var selected by rememberSaveable { mutableStateOf<Uri?>(null) }
    val import = rememberLauncherForActivityResult(OpenDocument()) { selected = it }
    val export = rememberLauncherForActivityResult(CreateDocument("application/json")) { file ->
        if (file != null) vm.exportHistory(file) { notify(resources.getString(R.string.export_history_done)) }
    }

    Row(Modifier.fillMaxWidth()) {
        TextButton(
            enabled = !vm.busy,
            modifier = Modifier.weight(1f),
            onClick = { import.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
        ) { Text(stringResource(R.string.import_history)) }
        TextButton(
            enabled = !vm.busy,
            modifier = Modifier.weight(1f),
            onClick = { export.launch("GymCompanion-History-${LocalDate.now()}.json") },
        ) { Text(stringResource(R.string.export_history)) }
    }
    selected?.let { file ->
        Confirm(
            title = stringResource(R.string.import_history_title),
            text = stringResource(R.string.import_history_text),
            action = stringResource(R.string.import_history_confirm),
            close = { selected = null },
        ) {
            selected = null
            vm.importHistory(file) { days ->
                notify(
                    if (days == 0) {
                        resources.getString(R.string.import_history_empty)
                    } else {
                        resources.getQuantityString(R.plurals.import_history_done, days, days)
                    },
                )
            }
        }
    }
}

/** Saves and restores everything on this device, including photos, as a ZIP file. */
@Composable
fun BackupActions(vm: GymViewModel) {
    val context = LocalContext.current
    val resources = LocalResources.current
    fun notify(message: String) = Toast.makeText(context, message, Toast.LENGTH_LONG).show()

    var selected by rememberSaveable { mutableStateOf<Uri?>(null) }
    val restore = rememberLauncherForActivityResult(OpenDocument()) { selected = it }
    val save = rememberLauncherForActivityResult(CreateDocument("application/zip")) { file ->
        if (file != null) {
            vm.saveBackup(file) { missing ->
                notify(
                    if (missing == 0) {
                        resources.getString(R.string.save_backup_done)
                    } else {
                        resources.getQuantityString(R.plurals.save_backup_incomplete, missing, missing)
                    },
                )
            }
        }
    }

    Row {
        TextButton(enabled = !vm.busy, onClick = { save.launch("GymCompanion-${LocalDate.now()}.zip") }) {
            Text(stringResource(R.string.save_backup))
        }
        TextButton(
            enabled = !vm.busy,
            onClick = { restore.launch(arrayOf("application/zip", "application/x-zip-compressed")) },
        ) { Text(stringResource(R.string.restore_backup)) }
    }
    selected?.let { file ->
        Confirm(
            title = stringResource(R.string.restore_backup_title),
            text = stringResource(R.string.restore_backup_text),
            action = stringResource(R.string.restore),
            close = { selected = null },
        ) {
            selected = null
            vm.restoreBackup(file) { notify(resources.getString(R.string.restore_backup_done)) }
        }
    }
}
