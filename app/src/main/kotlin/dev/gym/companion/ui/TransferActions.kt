package dev.gym.companion.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import dev.gym.companion.GymViewModel
import java.time.LocalDate

@Composable
fun BackupActions(vm: GymViewModel) {
    val ctx = LocalContext.current
    var pending by remember { mutableStateOf<Uri?>(null) }
    fun notify(message: String) = Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show()
    val export = rememberLauncherForActivityResult(CreateDocument("application/zip")) { file ->
        if (file != null) vm.export(file) { missing ->
            notify(if (missing == 0) "Backup saved" else "Backup saved without ${countLabel(missing, "missing photo")}")
        }
    }
    val import = rememberLauncherForActivityResult(OpenDocument()) { pending = it }
    Row {
        TextButton(enabled = !vm.busy, onClick = { export.launch("GymCompanion-${LocalDate.now()}.zip") }) {
            Text("Save backup")
        }
        TextButton(enabled = !vm.busy, onClick = { import.launch(arrayOf("application/zip", "application/x-zip-compressed")) }) {
            Text("Restore backup")
        }
    }
    pending?.let { uri ->
        Confirm("Restore backup?", "This replaces the routine, current day and history on this device. Save a backup first if you need to keep them.",
            "Restore", { pending = null }) {
            pending = null
            vm.restore(uri) { notify("Backup restored") }
        }
    }
}

@Composable
fun HistoryActions(vm: GymViewModel) {
    val ctx = LocalContext.current
    var pending by remember { mutableStateOf<Uri?>(null) }
    fun notify(message: String) = Toast.makeText(ctx, message, Toast.LENGTH_LONG).show()
    val export = rememberLauncherForActivityResult(CreateDocument("application/json")) { file ->
        if (file != null) vm.exportHistory(file) { notify("History exported") }
    }
    val import = rememberLauncherForActivityResult(OpenDocument()) { pending = it }
    Row(Modifier.fillMaxWidth()) {
        TextButton(enabled = !vm.busy, modifier = Modifier.weight(1f),
            onClick = { import.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }) {
            Text("Import history")
        }
        TextButton(enabled = !vm.busy, modifier = Modifier.weight(1f),
            onClick = { export.launch("GymCompanion-History-${LocalDate.now()}.json") }) {
            Text("Export history")
        }
    }
    pending?.let { uri ->
        Confirm("Import history?", "Add new days from this file. Existing entries and any exercises in your current workout will be kept.",
            "Import", { pending = null }) {
            pending = null
            vm.importHistory(uri) { count ->
                notify(if (count == 0) "No new gym days" else "Imported ${countLabel(count, "gym day")}")
            }
        }
    }
}
