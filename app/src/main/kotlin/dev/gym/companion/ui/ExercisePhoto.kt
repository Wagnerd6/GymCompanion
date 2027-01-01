package dev.gym.companion.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import dev.gym.companion.R
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun Context.cameraFile() = File(cacheDir, "camera/capture.jpg").apply { parentFile?.mkdirs() }

private fun Context.importPhoto(uri: Uri): String {
    fun open() = requireNotNull(contentResolver.openInputStream(uri))
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    open().use { BitmapFactory.decodeStream(it, null, options) }
    require(options.outWidth > 0 && options.outHeight > 0)
    options.inJustDecodeBounds = false
    options.inSampleSize = 1 // Android defaults to zero. Start at full resolution before dividing.
    while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize > 1800) {
        options.inSampleSize *= 2
    }
    val raw = requireNotNull(open().use { BitmapFactory.decodeStream(it, null, options) })
    val exif = open().use { ExifInterface(it) }
    val transform = Matrix().apply {
        if (exif.isFlipped) postScale(-1f, 1f)
        postRotate(exif.rotationDegrees.toFloat())
    }
    val image = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, transform, true)
    val file = File(filesDir, "${UUID.randomUUID()}.jpg")
    file.outputStream().use { check(image.compress(Bitmap.CompressFormat.JPEG, 86, it)) }
    return file.name
}

@Composable
fun PhotoPicker(file: String?, change: (String?) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var picking by rememberSaveable { mutableStateOf(false) }
    var viewing by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }

    fun load(uri: Uri, camera: Boolean = false) {
        busy = true
        scope.launch {
            try {
                change(withContext(Dispatchers.IO) { context.importPhoto(uri) })
            } catch (_: Exception) {
                error = true
            } finally {
                if (camera) context.cameraFile().delete()
                busy = false
            }
        }
    }

    val gallery = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) load(uri)
    }
    val camera = rememberLauncherForActivityResult(TakePicture()) { success ->
        if (success) {
            load(Uri.fromFile(context.cameraFile()), camera = true)
        } else {
            context.cameraFile().delete()
        }
    }
    Box(
        Modifier.padding(top = 6.dp).size(56.dp).clip(RoundedCornerShape(14.dp))
            .background(Raised).clickable(enabled = !busy) { picking = true },
        contentAlignment = Alignment.Center,
    ) {
        when {
            busy -> CircularProgressIndicator()
            file != null -> Photo(file, Modifier.fillMaxSize())
            else -> Glyph(Symbol.Camera, accent, label = stringResource(R.string.add_photo))
        }
    }
    if (picking) {
        AlertDialog(
            onDismissRequest = { picking = false },
            title = { Text(stringResource(R.string.exercise_photo), style = MaterialTheme.typography.titleLarge) },
            text = {
                Column {
                    if (file != null) {
                        TextButton(onClick = {
                            picking = false
                            viewing = true
                        }) { Text(stringResource(R.string.view_photo)) }
                    }
                    TextButton(onClick = {
                        picking = false
                        try {
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.files",
                                context.cameraFile(),
                            )
                            camera.launch(uri)
                        } catch (_: Exception) {
                            error = true
                        }
                    }) { Text(stringResource(R.string.take_photo)) }
                    TextButton(onClick = {
                        picking = false
                        try {
                            gallery.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
                        } catch (_: Exception) {
                            error = true
                        }
                    }) { Text(stringResource(R.string.choose_photo)) }
                    if (file != null) {
                        TextButton(onClick = {
                            picking = false
                            change(null)
                        }) {
                            Text(stringResource(R.string.remove_photo), color = Danger)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { picking = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (viewing && file != null) PhotoView(file) { viewing = false }
    if (error) {
        AlertDialog(
            onDismissRequest = { error = false },
            title = { Text(stringResource(R.string.photo_error_title)) },
            text = { Text(stringResource(R.string.photo_error_text)) },
            confirmButton = { TextButton(onClick = { error = false }) { Text(stringResource(R.string.ok)) } },
        )
    }
}

@Composable
fun Photo(file: String, modifier: Modifier, large: Boolean = false) {
    val context = LocalContext.current
    var bitmap by remember(file, large) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(file, large) {
        bitmap = withContext(Dispatchers.IO) {
            val options = BitmapFactory.Options().apply { inSampleSize = if (large) 1 else 4 }
            BitmapFactory.decodeFile(File(context.filesDir, file).absolutePath, options)
        }
    }
    Box(modifier.background(Raised), contentAlignment = Alignment.Center) {
        bitmap?.let {
            Image(
                it.asImageBitmap(),
                stringResource(R.string.exercise_photo),
                Modifier.fillMaxSize(),
                contentScale = if (large) ContentScale.Fit else ContentScale.Crop,
            )
        } ?: Glyph(Symbol.Camera, Muted)
    }
}

@Composable
fun PhotoView(file: String, close: () -> Unit) {
    Dialog(onDismissRequest = close) {
        Box(Modifier.fillMaxWidth().fillMaxHeight(.76f).clip(RoundedCornerShape(20.dp))) {
            Photo(file, Modifier.fillMaxSize(), large = true)
            Box(Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                Tool(Symbol.Close, stringResource(R.string.close_photo), filled = true, onClick = close)
            }
        }
    }
}
