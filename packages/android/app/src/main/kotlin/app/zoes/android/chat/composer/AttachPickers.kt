package app.zoes.android.chat.composer

import android.content.ContentResolver
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import app.zoes.stores.readImage
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AttachPickers(val photos: () -> Unit, val files: () -> Unit)

/** `onImage` takes a picked image's name and bytes, null when it couldn't be read. */
@Composable
fun rememberAttachPickers(onImage: (name: String, data: ByteArray?) -> Unit): AttachPickers {
    val resolver = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    fun take(uris: List<Uri>) {
        scope.launch {
            for (uri in uris) {
                val type = MimeTypeMap.getSingleton().getExtensionFromMimeType(resolver.getType(uri)).orEmpty()
                onImage("${UUID.randomUUID().toString().take(8)}.$type", withContext(Dispatchers.IO) { read(resolver, uri) })
            }
        }
    }
    val photos = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(4), ::take)
    val files = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments(), ::take)
    return AttachPickers(
        photos = { photos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        files = { files.launch(arrayOf("image/*")) },
    )
}

private fun read(resolver: ContentResolver, uri: Uri): ByteArray? = try {
    resolver.openInputStream(uri)?.use { readImage(it) }
} catch (_: IOException) {
    null
} catch (_: SecurityException) {
    null
}
