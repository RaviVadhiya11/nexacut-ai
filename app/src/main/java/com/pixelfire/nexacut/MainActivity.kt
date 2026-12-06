package com.pixelfire.nexacut

import android.content.ContentValues
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.transformer.Composition as ExportComposition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@UnstableApi
class MainActivity : ComponentActivity() {
    private lateinit var player: ExoPlayer
    private var transformer: Transformer? = null
    private var temp: File? = null
    private var input by mutableStateOf<Uri?>(null)
    private var clips by mutableStateOf<List<Uri>>(emptyList())
    private val isMaker: Boolean get() = clips.size > 1
    private var duration by mutableLongStateOf(0L)
    private var range by mutableStateOf(0f..1f)
    private var ratio by mutableStateOf("Original")
    private var muted by mutableStateOf(false)
    private var busy by mutableStateOf(false)
    private var message by mutableStateOf("Import a video to begin.")
    private var saved by mutableStateOf<Uri?>(null)
    private var loading by mutableStateOf(false)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        player = ExoPlayer.Builder(this).build()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFFBBA5FF), secondary = Color(0xFF5EEAD4), background = Color(0xFF10111B), surface = Color(0xFF1B1D2B))) {
                Studio()
            }
        }
    }
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable private fun Studio() {
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null && !busy && !loading) load(uri) }
        val multiPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            if (uris.isNotEmpty() && !busy && !loading) {
                if (uris.size == 1) load(uris.first()) else loadClips(uris.take(20))
            }
        }
        Scaffold(topBar = { TopAppBar(title = { Column { Text("NexaCut AI"); Text("PROFESSIONAL VIDEO STUDIO", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary) } }) }) { pad ->
            Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Card { Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF35276E), Color(0xFF182A43)))).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Create without limits", style = MaterialTheme.typography.headlineSmall)
                    Text("Video editor · Shorts · Reels", color = Color(0xFFE0D9FF))
                    Button(onClick = { picker.launch(arrayOf("video/*")) }, enabled = !busy && !loading) { Text(if (input == null) "+ Import video" else "Replace video") }
                    OutlinedButton(onClick = { multiPicker.launch(arrayOf("video/*")) }, enabled = !busy && !loading) { Text("+ Video Maker · Multiple clips") }
                } }
                if (input != null) {
                    AndroidView(factory = { ctx -> PlayerView(ctx).apply { player = this@MainActivity.player; useController = true } }, modifier = Modifier.fillMaxWidth().height(240.dp))
                    if (isMaker) {
                        Card { Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Video Maker · ${clips.size} clips", style = MaterialTheme.typography.titleMedium)
                            Text("Arrange clips in the order you want. Export joins them into one video.", style = MaterialTheme.typography.bodySmall)
                            clips.forEachIndexed { index, uri ->
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text("${index + 1}. " + (uri.lastPathSegment?.substringAfterLast('/') ?: "Video"), Modifier.weight(1f), maxLines = 1)
                                    TextButton(onClick = { moveClip(index, index - 1) }, enabled = !busy && index > 0) { Text("↑") }
                                    TextButton(onClick = { moveClip(index, index + 1) }, enabled = !busy && index < clips.lastIndex) { Text("↓") }
                                }
                            }
                            OutlinedButton(onClick = { preview() }, enabled = !busy) { Text("Preview all clips") }
                        } }
                    } else Card { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Trim timeline", style = MaterialTheme.typography.titleMedium)
                        Text("${stamp(startMs())} – ${stamp(endMs())}  /  ${stamp(duration)}")
                        RangeSlider(value = range, onValueChange = { range = it }, enabled = !busy && !loading, valueRange = 0f..1f)
                        OutlinedButton(onClick = { preview() }, enabled = !busy && validRange()) { Text("Preview selection") }
                    } }
                    Text("Canvas", style = MaterialTheme.typography.titleMedium)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) { (if (isMaker) listOf("9:16", "16:9", "1:1") else listOf("Original", "9:16", "16:9", "1:1")).forEach { item -> FilterChip(selected = ratio == item, onClick = { ratio = item }, enabled = !busy, label = { Text(item) }) } }
                    Text(if (isMaker) "Video Maker exports at a shared HD canvas size. Preview uses original framing." else "Canvas uses center crop on export; preview shows the original framing.", style = MaterialTheme.typography.bodySmall)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) { Text("Remove original audio"); Switch(checked = muted, onCheckedChange = { muted = it; player.volume = if (it) 0f else 1f }, enabled = !busy) }
                    Button(onClick = { export() }, modifier = Modifier.fillMaxWidth(), enabled = !busy && validRange()) { Text(if (busy) "Exporting…" else if (isMaker) "Merge & export MP4" else "Export MP4") }
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                Text(message, style = MaterialTheme.typography.bodyMedium)
                saved?.let { uri -> OutlinedButton(onClick = { val i = Intent(Intent.ACTION_SEND).apply { type = "video/mp4"; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }; startActivity(Intent.createChooser(i, "Share video")) }) { Text("Share exported video") } }
                HorizontalDivider()
                Text("Studio roadmap", style = MaterialTheme.typography.titleMedium)
                Text("Multi-track editor · Photo video maker · Auto captions · AI enhancement", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Planned features — not available in this build.", style = MaterialTheme.typography.labelSmall)
                Text("PixelFire Studio • v0.2", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
    private fun load(uri: Uri) {
        loading = true
        message = "Reading video…"
        lifecycleScope.launch {
            val length = withContext(Dispatchers.IO) { runCatching { MediaMetadataRetriever().let { r -> try { r.setDataSource(this@MainActivity, uri); r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L } finally { r.release() } } }.getOrDefault(0L) }
            loading = false
            if (length <= 0) { message = "Cannot read this video. Try another file."; return@launch }
            clips = listOf(uri); input = uri; duration = length; range = 0f..1f; saved = null; ratio = "Original"; muted = false; player.volume = 1f
            player.setMediaItem(MediaItem.fromUri(uri)); player.prepare(); player.pause(); message = "Video ready. Set the trim range and export."
        }
    }
    private fun loadClips(uris: List<Uri>) {
        loading = true
        message = "Checking selected videos…"
        lifecycleScope.launch {
            val lengths = withContext(Dispatchers.IO) {
                uris.map { uri -> runCatching {
                    MediaMetadataRetriever().let { r ->
                        try { r.setDataSource(this@MainActivity, uri)
                            if (r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) != "yes") 0L
                            else r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                        } finally { r.release() }
                    }
                }.getOrDefault(0L) }
            }
            loading = false
            if (lengths.any { it <= 0L }) { message = "One or more videos could not be read. Choose supported videos."; return@launch }
            clips = uris.toList(); input = uris.first(); duration = lengths.sum(); range = 0f..1f
            ratio = "9:16"; saved = null; muted = false; player.volume = 1f
            preparePlaylist(); message = "Video Maker ready. Arrange clips and export."
        }
    }
    private fun preparePlaylist() {
        player.setMediaItems(clips.map { MediaItem.fromUri(it) })
        player.prepare(); player.pause()
    }
    private fun moveClip(from: Int, to: Int) {
        if (busy || to !in clips.indices || from !in clips.indices) return
        clips = clips.toMutableList().apply { add(to, removeAt(from)) }.toList()
        input = clips.first(); saved = null; preparePlaylist()
    }
    private fun startMs() = (range.start.toDouble() * duration).toLong().coerceIn(0L, duration)
    private fun endMs() = (range.endInclusive.toDouble() * duration).toLong().coerceIn(0L, duration)
    private fun validRange() = !loading && input != null && (isMaker || endMs() > startMs())
    private fun stamp(ms: Long): String = String.format(Locale.ROOT, "%d:%02d.%01d", ms / 60000, (ms / 1000) % 60, (ms / 100) % 10)
    private fun selectedItem() = MediaItem.Builder().setUri(requireNotNull(input)).setClippingConfiguration(MediaItem.ClippingConfiguration.Builder().setStartPositionMs(startMs()).setEndPositionMs(endMs()).build()).build()
    private fun preview() { if (isMaker) preparePlaylist() else { player.setMediaItem(selectedItem()); player.prepare() }; player.play() }
    private fun export() {
        if (busy || !validRange()) return
        player.pause(); busy = true; saved = null; message = "Rendering video on device. Keep the app open."
        val file = File(cacheDir, "nexacut_${System.currentTimeMillis()}.mp4"); temp = file
        try {
            val ar = when (ratio) { "9:16" -> 9f/16f; "16:9" -> 16f/9f; "1:1" -> 1f; else -> null }
            val effects = if (ar == null) Effects(emptyList(), emptyList()) else Effects(emptyList(), listOf(Presentation.createForAspectRatio(ar, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP)))
            val mergeEffects = if (isMaker) {
                val (w, h) = when (ratio) { "16:9" -> 1280 to 720; "1:1" -> 720 to 720; else -> 720 to 1280 }
                Effects(emptyList(), listOf(Presentation.createForWidthAndHeight(w, h, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP)))
            } else effects
            val editedItems = (if (isMaker) clips.map { MediaItem.fromUri(it) } else listOf(selectedItem())).map { item ->
                EditedMediaItem.Builder(item).setRemoveAudio(muted).setEffects(mergeEffects).build()
            }
            transformer = Transformer.Builder(this).setVideoMimeType(MimeTypes.VIDEO_H264).setAudioMimeType(MimeTypes.AUDIO_AAC).addListener(object : Transformer.Listener {
                override fun onCompleted(composition: ExportComposition, exportResult: ExportResult) { transformer = null; publish(file) }
                override fun onError(composition: ExportComposition, exportResult: ExportResult, exportException: ExportException) { transformer = null; file.delete(); temp = null; busy = false; message = "Export failed: ${exportException.message ?: "Unsupported media"}" }
            }).build()
            if (isMaker) {
                val sequence = EditedMediaItemSequence.Builder(editedItems).build()
                val composition = ExportComposition.Builder(sequence).experimentalSetForceAudioTrack(!muted).build()
                transformer!!.start(composition, file.absolutePath)
            } else transformer!!.start(editedItems.single(), file.absolutePath)
        } catch (e: Exception) { transformer?.cancel(); transformer = null; file.delete(); temp = null; busy = false; message = "Export could not start: ${e.message}" }
    }
    private fun publish(file: File) {
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching {
                val values = ContentValues().apply { put(MediaStore.Video.Media.DISPLAY_NAME, file.name); put(MediaStore.Video.Media.MIME_TYPE, "video/mp4"); put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/NexaCut"); put(MediaStore.Video.Media.IS_PENDING, 1) }
                val dest = contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: error("Unable to create gallery file")
                try { contentResolver.openOutputStream(dest)?.use { out -> file.inputStream().use { it.copyTo(out) } } ?: error("Unable to write video"); contentResolver.update(dest, ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }, null, null); dest } catch (e: Exception) { contentResolver.delete(dest, null, null); throw e }
            } }
            file.delete(); temp = null; busy = false
            result.onSuccess { saved = it; message = "Export saved in Movies/NexaCut." }.onFailure { message = "Could not save video: ${it.message}" }
        }
    }
    override fun onStop() { player.pause(); super.onStop() }
    override fun onDestroy() { transformer?.cancel(); transformer = null; if (busy) temp?.delete(); player.release(); super.onDestroy() }
}
