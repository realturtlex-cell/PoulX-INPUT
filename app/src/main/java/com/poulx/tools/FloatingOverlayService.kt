package com.poulx.tools

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class FloatingOverlayService : Service() {
    companion object { const val ACTION_PHYSICAL_KEY = "com.poulx.tools.PHYSICAL_KEY" }
    private val keyViews = mutableMapOf<String, TextView>()
    private val keyReceiver = object : BroadcastReceiver() { override fun onReceive(c: Context?, i: Intent?) { val k=i?.getStringExtra("key") ?: return; val down=i.getBooleanExtra("down",false); val v=keyViews[k] ?: return; if(down){v.setBackgroundColor(accent);v.setTextColor(Color.BLACK); if(soundOn && !i.getBooleanExtra("repeat",false)) playTone()} else {v.setBackgroundColor(keyBg);v.setTextColor(Color.WHITE)}; root?.findViewWithTag<TextView>("status")?.text=if(down) "KEY: $k" else "READY" } }
    private lateinit var wm: WindowManager
    private var root: LinearLayout? = null
    private var collapsed = false
    private var soundOn = true
    private var tone: ToneGenerator? = null
    private val bg = Color.rgb(15, 13, 22)
    private val keyBg = Color.rgb(37, 34, 46)
    private val accent = Color.rgb(32, 218, 185)
    private val keyRows = listOf(
        listOf("ESC", "1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("TAB", "Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"),
        listOf("CAPS", "A", "S", "D", "F", "G", "H", "J", "K", "L"),
        listOf("SHIFT", "Z", "X", "C", "V", "B", "N", "M", "←"),
        listOf("CTRL", "ALT", "SPACE", "ENTER")
    )

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        createChannel()
        val notification = if (Build.VERSION.SDK_INT >= 26)
            Notification.Builder(this, "poulx_overlay").setContentTitle("PoulX aktif").setContentText("Keyboard dan mouse overlay berjalan").setSmallIcon(android.R.drawable.ic_menu_view).build()
        else Notification.Builder(this).setContentTitle("PoulX aktif").setSmallIcon(android.R.drawable.ic_menu_view).build()
        startForeground(41, notification)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(keyReceiver, IntentFilter(ACTION_PHYSICAL_KEY), RECEIVER_NOT_EXPORTED) else registerReceiver(keyReceiver, IntentFilter(ACTION_PHYSICAL_KEY))
        showPanel()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel("poulx_overlay", "PoulX Overlay", NotificationManager.IMPORTANCE_LOW))
        }
    }

    private fun text(value: String, size: Float, color: Int = Color.WHITE): TextView = TextView(this).apply {
        text = value; textSize = size; setTextColor(color); gravity = Gravity.CENTER
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
    }

    private fun showPanel() {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(9, 8, 9, 9)
            setBackgroundColor(bg)
        }
        root = panel
        keyViews.clear()
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val title = text("P   POULX", 14f, accent).apply { setPadding(8, 8, 8, 8) }
        val collapse = Button(this).apply { text = "—"; setOnClickListener { toggleCollapsed() } }
        val close = Button(this).apply { text = "×"; setOnClickListener { stopSelf() } }
        header.addView(title, LinearLayout.LayoutParams(0, -2, 1f)); header.addView(collapse); header.addView(close)
        panel.addView(header); makeDraggable(header, panel)

        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; tag = "overlay_content" }
        val board = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; tag = "board" }
        val keyboard = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; tag = "keyboard" }
        keyRows.forEachIndexed { rowIndex, row ->
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
            row.forEach { key ->
                val weight = when (key) { "SPACE" -> 3.2f; "SHIFT", "CAPS", "TAB" -> 1.55f; "CTRL", "ALT", "ENTER" -> 1.25f; else -> 1f }
                val keyView = text(key, if (key.length > 3) 8f else 10f).apply {
                    setBackgroundColor(keyBg); setPadding(2, 0, 2, 0); minHeight = 37
                    tag = "key_$key"
                    keyViews[key] = this
                    setOnClickListener { pressKey(this, key) }
                    contentDescription = "Key $key"
                }
                val lp = LinearLayout.LayoutParams(0, 39, weight); lp.setMargins(2, 2, 2, 2)
                line.addView(keyView, lp)
            }
            keyboard.addView(line)
        }
        board.addView(keyboard, LinearLayout.LayoutParams(0, -2, 4.5f))
        val mouse = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(5, 0, 0, 0) }
        val mouseShape = text("╭────╮\n│  │  │\n│  │  │\n│  │  │\n╰────╯", 19f, Color.LTGRAY)
        mouse.addView(mouseShape)
        board.addView(mouse, LinearLayout.LayoutParams(0, -2, 1.15f))
        board.scaleX = 0.40f; board.scaleY = 0.40f
        content.addView(board, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 120))

        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        listOf("LEFT", "SCROLL", "RIGHT", "SOUND ON").forEach { label ->
            val button = Button(this).apply { text = label; textSize = 8f; isAllCaps = false }
            button.setOnClickListener {
                if (label == "SOUND ON") { soundOn = !soundOn; button.text = if (soundOn) "SOUND ON" else "SOUND OFF" }
                else { if (soundOn) playTone(); root?.findViewWithTag<TextView>("status")?.text = when(label) { "LEFT" -> "LEFT CLICK"; "RIGHT" -> "RIGHT CLICK"; else -> "SCROLL" } }
            }
            controls.addView(button, LinearLayout.LayoutParams(0, -2, 1f))
        }
        content.addView(controls)
        content.addView(text("READY", 9f, accent).apply { tag = "status"; setPadding(4, 5, 4, 2) })
        panel.addView(content)

        val lp = WindowManager.LayoutParams(
            (resources.displayMetrics.widthPixels * 0.92f).toInt(), WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.CENTER; y = 0 }
        wm.addView(panel, lp)
    }

    private fun pressKey(view: TextView, key: String) {
        view.setBackgroundColor(accent)
        view.setTextColor(Color.BLACK)
        root?.findViewWithTag<TextView>("status")?.text = "KEY: $key"
        if (soundOn) playTone()
        view.postDelayed({ view.setBackgroundColor(keyBg); view.setTextColor(Color.WHITE) }, 150)
    }

    private fun playTone() {
        try {
            if (tone == null) tone = ToneGenerator(AudioManager.STREAM_MUSIC, 75)
            tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 55)
        } catch (_: Exception) { }
    }

    private fun toggleCollapsed() {
        val p = root ?: return
        collapsed = !collapsed
        p.findViewWithTag<View>("overlay_content")?.visibility = if (collapsed) View.GONE else View.VISIBLE
    }

    private fun makeDraggable(handle: View, panel: View) {
        var sx = 0f; var sy = 0f; var wx = 0; var wy = 0
        handle.setOnTouchListener { _, e ->
            val params = panel.layoutParams as WindowManager.LayoutParams
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx = e.rawX; sy = e.rawY; wx = params.x; wy = params.y; true }
                MotionEvent.ACTION_MOVE -> { params.x = wx + (e.rawX - sx).toInt(); params.y = wy + (e.rawY - sy).toInt(); wm.updateViewLayout(panel, params); true }
                else -> false
            }
        }
    }

    override fun onDestroy() {
        root?.let { try { wm.removeView(it) } catch (_: Exception) { } }
        try { unregisterReceiver(keyReceiver) } catch (_: Exception) {}
        root = null; keyViews.clear(); tone?.release(); tone = null
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}
