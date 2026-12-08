package com.example.setlistcompanion.ui.repertoire

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun SheetMusicSection(
    sheetUri: String,
    onSheetChanged: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            // Keep the right to read this file after the app is closed.
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: SecurityException) {
                // Some providers do not allow it; the file still works for now.
            }
            onSheetChanged(uri.toString())
        }
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Sheet music", style = MaterialTheme.typography.labelLarge)
        if (sheetUri.isBlank()) {
            OutlinedButton(
                onClick = { picker.launch(arrayOf("application/pdf", "image/*")) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Attach sheet music (PDF or photo)") }
        } else {
            // produceState: loads the picture in the background each time sheetUri changes.
            val preview by produceState<ImageBitmap?>(null, sheetUri) {
                value = withContext(Dispatchers.IO) { loadPreview(context, sheetUri) }
            }
            preview?.let { picture ->
                Image(
                    bitmap = picture,
                    contentDescription = "Sheet music preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { openSheet(context, sheetUri) }) { Text("Open sheet") }
                TextButton(onClick = { onSheetChanged("") }) { Text("Remove") }
            }
        }
    }
}

private fun openSheet(context: Context, sheetUri: String) {
    val uri = Uri.parse(sheetUri)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, context.contentResolver.getType(uri))
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "No app can open this file", Toast.LENGTH_SHORT).show()
    }
}

// A photo is shrunk to save memory; for a PDF we draw its first page.
private fun loadPreview(context: Context, sheetUri: String): ImageBitmap? = try {
    val uri = Uri.parse(sheetUri)
    val resolver = context.contentResolver
    if (resolver.getType(uri) == "application/pdf") {
        resolver.openFileDescriptor(uri, "r")?.use { fd ->
            PdfRenderer(fd).use { renderer ->
                renderer.openPage(0).use { page ->
                    val width = 800
                    val height = width * page.height / page.width
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmap.asImageBitmap()
                }
            }
        }
    } else {
        val options = BitmapFactory.Options().apply { inSampleSize = 4 }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options)?.asImageBitmap() }
    }
} catch (e: Exception) {
    null
}
