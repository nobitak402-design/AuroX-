package com.aurox.app

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import java.util.concurrent.Executors

class FloatingService : Service() {

    companion object {
        const val ACTION_START = "com.aurox.app.action.START_FLOAT"
        const val ACTION_STOP = "com.aurox.app.action.STOP_FLOAT"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"
        private const val CHANNEL_ID = "aurox_float_channel"
        private const val NOTIF_ID = 2484
    }

    private lateinit var wm: WindowManager
    private var bubbleView: View? = null
    private var panelView: LinearLayout? = null
    private var statusTv: TextView? = null
    private var signalTv: TextView? = null

    private var projection: MediaProjection? = null
    private var imageReader: ImageReader? = null
    private var virtualDisplay: VirtualDisplay? = null

    private val mainHandler = Handler(Looper.getMainLooper())
    private val bgExecutor = Executors.newSingleThreadExecutor()

    private var currentFrame = "1m"
    private var currentMtg = 1
    private var isBusy = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                cleanupAll()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val notif = buildNotification()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIF_ID,
                        notif,
                        android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                    )
                } else {
                    startForeground(NOTIF_ID, notif)
                }

                val code = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                val data: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(EXTRA_RESULT_DATA)
                }

                if (code == Activity.RESULT_OK && data != null) {
                    setupProjection(code, data)
                }
                showFloatingUi()
            }
        }
        return START_STICKY
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(
                CHANNEL_ID,
                "AuroX Floating Bot",
                NotificationManager.IMPORTANCE_LOW
            )
            mgr.createNotificationChannel(ch)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, AssistantActivity::class.java)
        val pi = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder
            .setContentTitle("AuroX Overlay Active")
            .setContentText("Tap to open AuroX assistant")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
    }

    private fun setupProjection(resultCode: Int, data: Intent) {
        try {
            val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection?.stop()
            projection = mgr.getMediaProjection(resultCode, data)

            val metrics = resources.displayMetrics
            val w = (metrics.widthPixels / 2).coerceAtLeast(360)
            val h = (metrics.heightPixels / 2).coerceAtLeast(640)

            imageReader?.close()
            imageReader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2)

            virtualDisplay?.release()
            virtualDisplay = projection?.createVirtualDisplay(
                "AuroXCapture",
                w,
                h,
                metrics.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                imageReader?.surface,
                null,
                mainHandler
            )
        } catch (_: Exception) {
        }
    }

    private fun overlayParams(w: Int, h: Int, x: Int, y: Int): WindowManager.LayoutParams {
        val typeFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        return WindowManager.LayoutParams(
            w,
            h,
            x,
            y,
            typeFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }
    }

    private fun showFloatingUi() {
        if (bubbleView != null) return

        val bubble = TextView(this).apply {
            text = "AX"
            textSize = 15f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = UiKit.sketchBg(
                fillHex = UiKit.INK,
                strokeHex = UiKit.PAPER,
                strokeDp = 2,
                radiusDp = 99,
                context = this@FloatingService
            )
        }

        val size = UiKit.dp(this, 52)
        val params = overlayParams(size, size, UiKit.dp(this, 16), UiKit.dp(this, 180))

        var downRawX = 0f
        var downRawY = 0f
        var startX = 0
        var startY = 0
        var moved = false

        bubble.setOnTouchListener { _, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = ev.rawX
                    downRawY = ev.rawY
                    startX = params.x
                    startY = params.y
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (ev.rawX - downRawX).toInt()
                    val dy = (ev.rawY - downRawY).toInt()
                    if (Math.abs(dx) > 8 || Math.abs(dy) > 8) moved = true
                    params.x = (startX + dx).coerceAtLeast(0)
                    params.y = (startY + dy).coerceAtLeast(0)
                    try {
                        wm.updateViewLayout(bubble, params)
                    } catch (_: Exception) {
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) togglePanel()
                    true
                }
                else -> false
            }
        }

        bubbleView = bubble
        try {
            wm.addView(bubble, params)
        } catch (_: Exception) {
        }
    }

    private fun togglePanel() {
        if (panelView != null) {
            try {
                wm.removeView(panelView)
            } catch (_: Exception) {
            }
            panelView = null
            statusTv = null
            signalTv = null
            return
        }

        val card = UiKit.sketchCard(this, UiKit.PAPER).apply {
            layoutParams = LinearLayout.LayoutParams(
                UiKit.dp(this@FloatingService, 300),
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val header = UiKit.titleText(this, "AuroX Live", 17f)
        val st = UiKit.bodyText(this, "TF: $currentFrame | MTG$currentMtg | Ready", 11f, UiKit.ACCENT_BLUE)
        val sig = UiKit.bodyText(this, "Tap Scan to read chart & plan time.", 12f, UiKit.INK)
        statusTv = st
        signalTv = sig

        val tfRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        listOf("15s", "30s", "1m", "5m").forEach { tf ->
            val b = UiKit.sketchButton(
                this,
                tf,
                if (currentFrame == tf) UiKit.ACCENT_BLUE else UiKit.MUTED
            ) {
                currentFrame = tf
                st.text = "TF: $currentFrame | MTG$currentMtg"
            }
            val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = UiKit.dp(this@FloatingService, 4)
            }
            b.layoutParams = lp
            tfRow.addView(b)
        }

        val mtgRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        listOf(0, 1, 2).forEach { m ->
            val b = UiKit.sketchButton(
                this,
                "MTG$m",
                if (currentMtg == m) UiKit.ACCENT_AMBER else UiKit.MUTED
            ) {
                currentMtg = m
                st.text = "TF: $currentFrame | MTG$currentMtg"
            }
            val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = UiKit.dp(this@FloatingService, 4)
            }
            b.layoutParams = lp
            mtgRow.addView(b)
        }

        val scanBtn = UiKit.sketchButton(this, "Scan Screen", UiKit.ACCENT_GREEN) {
            triggerScan()
        }

        val openAppBtn = UiKit.sketchButton(this, "Open App", UiKit.ACCENT_BLUE) {
            val i = Intent(this, AssistantActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(i)
        }

        val closeBtn = UiKit.sketchButton(this, "Hide / Stop", UiKit.ACCENT_RED) {
            cleanupAll()
            stopSelf()
        }

        card.addView(header)
        card.addView(UiKit.spacer(this, 4))
        card.addView(st)
        card.addView(UiKit.spacer(this, 8))
        card.addView(tfRow)
        card.addView(UiKit.spacer(this, 6))
        card.addView(mtgRow)
        card.addView(UiKit.spacer(this, 8))
        card.addView(scanBtn)
        card.addView(UiKit.spacer(this, 6))
        card.addView(openAppBtn)
        card.addView(UiKit.spacer(this, 6))
        card.addView(closeBtn)

        val p = overlayParams(
            UiKit.dp(this, 300),
            WindowManager.LayoutParams.WRAP_CONTENT,
            UiKit.dp(this, 24),
            UiKit.dp(this, 120)
        )
        panelView = card
        try {
            wm.addView(card, p)
        } catch (_: Exception) {
        }
    }

    private fun captureBitmap(): Bitmap? {
        val reader = imageReader ?: return null
        val img = reader.acquireLatestImage() ?: return null
        return try {
            val plane = img.planes[0]
            val w = img.width
            val h = img.height
            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride
            val rowPadding = rowStride - pixelStride * w
            val bmp = Bitmap.createBitmap(w + rowPadding / pixelStride, h, Bitmap.Config.ARGB_8888)
            bmp.copyPixelsFromBuffer(plane.buffer)
            Bitmap.createBitmap(bmp, 0, 0, w, h)
        } catch (_: Exception) {
            null
        } finally {
            img.close()
        }
    }

    private fun triggerScan() {
        if (isBusy) return
        val key = Prefs.apiKey(this)
        if (key.isBlank()) {
            signalTv?.text = "Set Gemini API key in Assistant first."
            return
        }

        isBusy = true
        statusTv?.text = "Capturing & analyzing..."

        val plan = TimeCalc.buildPlan(currentFrame, currentMtg)
        val bmp = captureBitmap()
        val b64 = bmp?.let { GeminiClient.bitmapToBase64(it) }

        val strat = Prefs.strategy(this)
        val lessons = Prefs.lessons(this)
        val prompt = buildString {
            append("You are AuroX trading assistant. Analyze chart screenshot if attached.\n")
            append("Timeframe: $currentFrame | Entry: ${plan.entry} | Expiry: ${plan.expiry}\n")
            if (plan.mtgWindows.isNotEmpty()) {
                append("MTG windows: ${plan.mtgWindows.joinToString(", ")}\n")
            }
            if (strat.isNotBlank()) append("Strategy rules:\n$strat\n")
            if (lessons.isNotBlank()) append("Recent lessons:\n$lessons\n")
            append("Reply concisely with: Direction (CALL/PUT/WAIT), Entry ${plan.entry}, Expiry ${plan.expiry}, Confidence %, and 1-line reason.")
        }

        bgExecutor.execute {
            val res = GeminiClient.generate(key, prompt, b64)
            mainHandler.post {
                isBusy = false
                if (res.isSuccess) {
                    val out = res.getOrDefault("")
                    Prefs.setLastSignalRaw(this, out)
                    statusTv?.text = "Entry ${plan.entry} -> ${plan.expiry}"
                    signalTv?.text = out
                } else {
                    statusTv?.text = "Scan error"
                    signalTv?.text = res.exceptionOrNull()?.message ?: "Failed"
                }
            }
        }
    }

    private fun cleanupAll() {
        try {
            panelView?.let { wm.removeView(it) }
        } catch (_: Exception) {
        }
        try {
            bubbleView?.let { wm.removeView(it) }
        } catch (_: Exception) {
        }
        panelView = null
        bubbleView = null
        virtualDisplay?.release()
        virtualDisplay = null
        imageReader?.close()
        imageReader = null
        projection?.stop()
        projection = null
    }

    override fun onDestroy() {
        cleanupAll()
        bgExecutor.shutdownNow()
        super.onDestroy()
    }
}
