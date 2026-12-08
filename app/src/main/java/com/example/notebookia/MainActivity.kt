package com.example.notebookia
import com.example.notebookia._1_Arayuz_Ekranlar.Tema.NotebookIATheme
import android.os.Build
import android.os.Bundle
import android.view.KeyboardShortcutGroup
import android.view.KeyboardShortcutInfo
import android.view.KeyEvent
import android.view.Menu
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
class MainActivity : ComponentActivity() {
    private var editorMode = false
    private var protectDocument = false
    private var windowModeInitialized = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NotebookIATheme {
                NotebookApp()
            }
        }
    }
    override fun onProvideKeyboardShortcuts(
        data: MutableList<KeyboardShortcutGroup>,
        menu: Menu?,
        deviceId: Int,
    ) {
        super.onProvideKeyboardShortcuts(data, menu, deviceId)
        val shortcuts = listOf(
            KeyboardShortcutInfo("Yeni belge", KeyEvent.KEYCODE_N, KeyEvent.META_CTRL_ON),
            KeyboardShortcutInfo("Dosya aç", KeyEvent.KEYCODE_O, KeyEvent.META_CTRL_ON),
            KeyboardShortcutInfo("Kaydet", KeyEvent.KEYCODE_S, KeyEvent.META_CTRL_ON),
            KeyboardShortcutInfo("Bul / değiştir", KeyEvent.KEYCODE_F, KeyEvent.META_CTRL_ON),
            KeyboardShortcutInfo("Kalın", KeyEvent.KEYCODE_B, KeyEvent.META_CTRL_ON),
            KeyboardShortcutInfo("İtalik", KeyEvent.KEYCODE_I, KeyEvent.META_CTRL_ON),
            KeyboardShortcutInfo("Altı çizili", KeyEvent.KEYCODE_U, KeyEvent.META_CTRL_ON),
            KeyboardShortcutInfo("Geri al", KeyEvent.KEYCODE_Z, KeyEvent.META_CTRL_ON),
            KeyboardShortcutInfo("Yinele", KeyEvent.KEYCODE_Y, KeyEvent.META_CTRL_ON),
            KeyboardShortcutInfo("Sayfa sonu", KeyEvent.KEYCODE_ENTER, KeyEvent.META_CTRL_ON),
        )
        data += KeyboardShortcutGroup("NotebookIA", shortcuts)
    }
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyWindowMode()
    }
    internal fun setWindowMode(editorMode: Boolean, protectDocument: Boolean) {
        if (
            windowModeInitialized &&
            this.editorMode == editorMode &&
            this.protectDocument == protectDocument
        ) return
        this.editorMode = editorMode
        this.protectDocument = protectDocument
        windowModeInitialized = true
        applyWindowMode()
    }
    private fun applyWindowMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        if (protectDocument) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        val hideSystemBars =
            editorMode && (resources.configuration.smallestScreenWidthDp < 600)
        if (hideSystemBars) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}
