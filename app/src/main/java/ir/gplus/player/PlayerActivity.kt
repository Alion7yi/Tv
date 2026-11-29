package ir.gplus.player

import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.util.VLCVideoLayout
import java.io.File

class PlayerActivity : ComponentActivity() {
    private lateinit var lib: LibVLC
    private lateinit var mp: MediaPlayer
    private val tick = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val path = intent.getStringExtra("p") ?: return finish()
        lib = LibVLC(this, arrayListOf<String>())
        mp = MediaPlayer(lib)
        val m = Media(lib, Uri.fromFile(File(path)))
        m.setHWDecoderEnabled(true, false) // شتاب سخت‌افزاری؛ اگر نشد خودکار نرم‌افزاری
        mp.media = m
        m.release()
        setContent { Player(File(path).name) }
    }

    @Composable
    private fun Player(title: String) {
        var shown by remember { mutableStateOf(true) }
        var pos by remember { mutableStateOf(0f) }
        var t by remember { mutableStateOf(0L) }
        var len by remember { mutableStateOf(0L) }
        var playing by remember { mutableStateOf(true) }
        LaunchedEffect(tick.intValue) { shown = true; delay(3500); shown = false }
        LaunchedEffect(Unit) {
            while (true) { pos = mp.position; t = mp.time; len = mp.length; playing = mp.isPlaying; delay(400) }
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                AndroidView(
                    factory = { c -> VLCVideoLayout(c).also { mp.attachViews(it, null, true, false); mp.play() } },
                    modifier = Modifier.fillMaxSize()
                )
                if (shown) {
                    Column(
                        Modifier.fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color(0xAA000000), Color.Transparent, Color(0xCC000000))))
                            .padding(40.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraLight, maxLines = 1)
                        Column {
                            Box(Modifier.fillMaxWidth().height(3.dp)) {
                                Box(Modifier.fillMaxWidth().height(1.dp).align(Alignment.CenterStart).background(Color.White.copy(0.35f)))
                                Box(Modifier.fillMaxWidth(pos.coerceIn(0f, 1f)).height(3.dp).background(Color.White))
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (playing) PauseIcon() else PlayIcon()
                                Spacer(Modifier.width(16.dp))
                                Text(fmt(t) + " / " + fmt(len), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Light)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun fmt(ms: Long): String {
        val s = (ms / 1000).coerceAtLeast(0)
        return "%02d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE ->
                if (mp.isPlaying) mp.pause() else mp.play()
            KeyEvent.KEYCODE_MEDIA_PLAY -> mp.play()
            KeyEvent.KEYCODE_MEDIA_PAUSE -> mp.pause()
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> mp.setTime(mp.time + 10_000)
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_MEDIA_REWIND -> mp.setTime((mp.time - 10_000).coerceAtLeast(0))
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN -> {}
            else -> return super.onKeyDown(keyCode, event)
        }
        tick.intValue++
        return true
    }

    override fun onPause() { super.onPause(); if (::mp.isInitialized) mp.pause() }

    override fun onDestroy() {
        if (::mp.isInitialized) { mp.stop(); mp.detachViews(); mp.release() }
        if (::lib.isInitialized) lib.release()
        super.onDestroy()
    }
}
