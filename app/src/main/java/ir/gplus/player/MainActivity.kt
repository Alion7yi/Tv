package ir.gplus.player

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.format.Formatter
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.io.File

private val VIDEO = setOf("mp4", "mkv", "avi", "mov", "wmv", "flv", "webm", "ts", "m2ts", "mts", "mpg", "mpeg", "m4v", "3gp", "vob", "ogv", "divx")
private class Item(val file: File, val label: String)

private fun roots(): List<Item> = (File("/storage").listFiles() ?: emptyArray())
    .filter { it.name != "self" && it.canRead() }
    .map { if (it.name == "emulated") Item(File("/storage/emulated/0"), "حافظه‌ی داخلی") else Item(it, "USB · ${it.name}") }

private fun list(d: File): List<Item> = (d.listFiles() ?: emptyArray())
    .filter { !it.name.startsWith(".") && (it.isDirectory || it.extension.lowercase() in VIDEO) }
    .sortedWith(compareBy<File>({ !it.isDirectory }, { it.name.lowercase() }))
    .map { Item(it, it.name) }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val p = Manifest.permission.READ_EXTERNAL_STORAGE
        if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) requestPermissions(arrayOf(p), 1)
        setContent { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Browser() } }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        recreate()
    }
}

@Composable
private fun Browser() {
    val ctx = LocalContext.current
    var dir by remember { mutableStateOf<File?>(null) }
    val entries = remember(dir) { dir?.let { list(it) } ?: roots() }
    val fr = remember { FocusRequester() }
    BackHandler(enabled = dir != null) {
        val p = dir!!.parentFile
        dir = if (p == null || p.path == "/storage" || p.path == "/storage/emulated") null else p
    }
    LaunchedEffect(dir) { delay(150); runCatching { fr.requestFocus() } }
    Column(Modifier.fillMaxSize().background(Color.Black).padding(horizontal = 56.dp, vertical = 32.dp)) {
        Text("ویدیو پلیر", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraLight)
        Text(dir?.path ?: "حافظه‌ها", color = Color.White.copy(0.55f), fontSize = 13.sp, fontWeight = FontWeight.Light, modifier = Modifier.padding(vertical = 8.dp))
        if (entries.isEmpty()) Text("پوشه خالی است، یا فلش/هارد وصل نیست", color = Color.White.copy(0.6f), fontWeight = FontWeight.Light)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(entries) { i, item ->
                var f by remember { mutableStateOf(false) }
                val shape = RoundedCornerShape(14.dp)
                Row(
                    Modifier.fillMaxWidth()
                        .then(if (i == 0) Modifier.focusRequester(fr) else Modifier)
                        .clip(shape)
                        .border(if (f) 1.5.dp else 1.dp, Color.White.copy(if (f) 1f else 0.25f), shape)
                        .onFocusChanged { f = it.isFocused }
                        .clickable {
                            if (item.file.isDirectory) dir = item.file
                            else ctx.startActivity(Intent(ctx, PlayerActivity::class.java).putExtra("p", item.file.absolutePath))
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.file.isDirectory) FolderIcon() else PlayIcon()
                    Spacer(Modifier.width(14.dp))
                    Text(item.label, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Light, maxLines = 1, modifier = Modifier.weight(1f))
                    if (item.file.isFile) Text(Formatter.formatFileSize(ctx, item.file.length()), color = Color.White.copy(0.55f), fontSize = 12.sp, fontWeight = FontWeight.Light)
                }
            }
        }
    }
}

@Composable
fun FolderIcon() = Canvas(Modifier.size(28.dp)) {
    val w = size.width; val h = size.height
    val p = Path().apply {
        moveTo(0f, h * .2f); lineTo(w * .38f, h * .2f); lineTo(w * .5f, h * .32f)
        lineTo(w, h * .32f); lineTo(w, h * .88f); lineTo(0f, h * .88f); close()
    }
    drawPath(p, Color.White, style = Stroke(1.2.dp.toPx()))
}

@Composable
fun PlayIcon(modifier: Modifier = Modifier.size(28.dp)) = Canvas(modifier) {
    val p = Path().apply { moveTo(size.width * .25f, size.height * .15f); lineTo(size.width * .85f, size.height * .5f); lineTo(size.width * .25f, size.height * .85f); close() }
    drawPath(p, Color.White, style = Stroke(1.2.dp.toPx()))
}

@Composable
fun PauseIcon(modifier: Modifier = Modifier.size(28.dp)) = Canvas(modifier) {
    val sw = 1.6.dp.toPx()
    drawLine(Color.White, Offset(size.width * .32f, size.height * .18f), Offset(size.width * .32f, size.height * .82f), sw)
    drawLine(Color.White, Offset(size.width * .68f, size.height * .18f), Offset(size.width * .68f, size.height * .82f), sw)
}
