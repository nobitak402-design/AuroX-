package com.aurox.app

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.util.concurrent.Executors

class AssistantActivity : AppCompatActivity() {

    private val bg = Executors.newSingleThreadExecutor()
    private var statusTv: TextView? = null
    private var signalPreviewTv: TextView? = null

    private val projectionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
                        val data: Intent? = res.data
            if (res.resultCode == Activity.RESULT_OK && data != null) {
                startFloatingWithProjection(res.resultCode, data)

                statusTv?.text = "Screen capture permission cancelled."
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = UiKit.screenContainer(this)
        val col = UiKit.pageColumn(this)
        scroll.addView(col)
        setContentView(scroll)

        col.addView(UiKit.titleText(this, "AuroX Assistant", 24f))
        col.addView(UiKit.spacer(this, 4))
        val st = UiKit.bodyText(this, "Ready. Configure key, strategy & overlay.", 12f, UiKit.ACCENT_BLUE)
        statusTv = st
        col.addView(st)
        col.addView(UiKit.spacer(this, 12))

        // Overlay & Floating controls card
        val floatCard = UiKit.sketchCard(this)
        floatCard.addView(UiKit.titleText(this, "Floating Bot & Screen Scan", 17f))
        floatCard.addView(UiKit.spacer(this, 6))
        floatCard.addView(
            UiKit.bodyText(
                this,
                "Grant Overlay permission first, then start Floating Bot with screen capture.",
                12f
            )
        )
        floatCard.addView(UiKit.spacer(this, 10))

        floatCard.addView(
            UiKit.sketchButton(this, "1. Allow Overlay Permission", UiKit.ACCENT_AMBER) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    startActivity(intent)
                } else {
                    st.text = "Overlay permission is already granted."
                }
            }
        )
        floatCard.addView(UiKit.spacer(this, 8))

        floatCard.addView(
            UiKit.sketchButton(this, "2. Start Floating Bot", UiKit.ACCENT_GREEN) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
                    st.text = "Please allow Overlay permission first."
                    return@sketchButton
                }
                val mgr = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                projectionLauncher.launch(mgr.createScreenCaptureIntent())
            }
        )
        floatCard.addView(UiKit.spacer(this, 8))

        floatCard.addView(
            UiKit.sketchButton(this, "Stop Floating Bot", UiKit.ACCENT_RED) {
                val stopIntent = Intent(this, FloatingService::class.java).apply {
                    action = FloatingService.ACTION_STOP
                }
                startService(stopIntent)
                st.text = "Floating Bot stopped."
            }
        )
        col.addView(floatCard)
        col.addView(UiKit.spacer(this, 12))

        // API Key card
        val keyCard = UiKit.sketchCard(this)
        keyCard.addView(UiKit.titleText(this, "Gemini API Key", 17f))
        keyCard.addView(UiKit.spacer(this, 6))
        val keyInput = UiKit.sketchInput(this, "Paste Gemini API key here", singleLine = true).apply {
            setText(Prefs.apiKey(this@AssistantActivity))
        }
        keyCard.addView(keyInput)
        keyCard.addView(UiKit.spacer(this, 8))
        keyCard.addView(
            UiKit.sketchButton(this, "Save API Key", UiKit.ACCENT_BLUE) {
                Prefs.setApiKey(this, keyInput.text.toString())
                st.text = "API Key saved."
            }
        )
        col.addView(keyCard)
        col.addView(UiKit.spacer(this, 12))

        // Strategy & Lessons card
        val stratCard = UiKit.sketchCard(this)
        stratCard.addView(UiKit.titleText(this, "Strategy & Lessons", 17f))
        stratCard.addView(UiKit.spacer(this, 6))
        val stratInput = UiKit.sketchInput(this, "Enter trading rules / setup notes", singleLine = false).apply {
            minLines = 3
            setText(Prefs.strategy(this@AssistantActivity))
        }
        stratCard.addView(stratInput)
        stratCard.addView(UiKit.spacer(this, 8))
        stratCard.addView(
            UiKit.sketchButton(this, "Save Strategy", UiKit.INK) {
                Prefs.setStrategy(this, stratInput.text.toString())
                st.text = "Strategy rules saved."
            }
        )
        stratCard.addView(UiKit.spacer(this, 8))

        val lessonInput = UiKit.sketchInput(this, "Add a lesson (e.g., Avoid choppy OTC)", singleLine = true)
        stratCard.addView(lessonInput)
        stratCard.addView(UiKit.spacer(this, 6))

        val lessonBtnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val addLessonBtn = UiKit.sketchButton(this, "Add Lesson", UiKit.ACCENT_GREEN) {
            val txt = lessonInput.text.toString().trim()
            if (txt.isNotEmpty()) {
                Prefs.addLesson(this, txt)
                lessonInput.setText("")
                st.text = "Lesson added."
            }
        }
        val clearLessonBtn = UiKit.sketchButton(this, "Clear", UiKit.ACCENT_RED) {
            Prefs.clearLessons(this)
            st.text = "Lessons cleared."
        }
        lessonBtnRow.addView(
            addLessonBtn,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = UiKit.dp(this@AssistantActivity, 6)
            }
        )
        lessonBtnRow.addView(
            clearLessonBtn,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        )
        stratCard.addView(lessonBtnRow)
        col.addView(stratCard)
        col.addView(UiKit.spacer(this, 12))

        // Money Management card
        val mmCard = UiKit.sketchCard(this)
        mmCard.addView(UiKit.titleText(this, "Money Management", 17f))
        mmCard.addView(UiKit.spacer(this, 6))
        val balInput = UiKit.sketchInput(this, "Balance (e.g. 10000)", singleLine = true).apply {
            val b = Prefs.balance(this@AssistantActivity)
            if (b > 0.0) setText(b.toString())
        }
        mmCard.addView(balInput)
        mmCard.addView(UiKit.spacer(this, 6))

        val planInput = UiKit.sketchInput(this, "Risk / MTG plan notes", singleLine = false).apply {
            minLines = 2
            setText(Prefs.moneyPlan(this@AssistantActivity))
        }
        mmCard.addView(planInput)
        mmCard.addView(UiKit.spacer(this, 8))

        mmCard.addView(
            UiKit.sketchButton(this, "Save Money Plan", UiKit.ACCENT_BLUE) {
                val parsed = balInput.text.toString().trim().toDoubleOrNull() ?: 0.0
                Prefs.setBalance(this, parsed)
                Prefs.setMoneyPlan(this, planInput.text.toString())
                st.text = "Money management saved."
            }
        )
        col.addView(mmCard)
        col.addView(UiKit.spacer(this, 12))

        // Last Signal Preview card
        val sigCard = UiKit.sketchCard(this)
        sigCard.addView(UiKit.titleText(this, "Last Signal", 17f))
        sigCard.addView(UiKit.spacer(this, 6))
        val prev = UiKit.bodyText(
            this,
            Prefs.lastSignalRaw(this).ifBlank { "No signal scanned yet." },
            12f,
            UiKit.INK
        )
        signalPreviewTv = prev
        sigCard.addView(prev)
        col.addView(sigCard)
    }

    override fun onResume() {
        super.onResume()
        signalPreviewTv?.text = Prefs.lastSignalRaw(this).ifBlank { "No signal scanned yet." }
    }

    private fun startFloatingWithProjection(resultCode: Int, data: Intent) {
        val intent = Intent(this, FloatingService::class.java).apply {
            action = FloatingService.ACTION_START
            putExtra(FloatingService.EXTRA_RESULT_CODE, resultCode)
            putExtra(FloatingService.EXTRA_RESULT_DATA, data)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        statusTv?.text = "Floating Bot started!"
    }

    override fun onDestroy() {
        bg.shutdownNow()
        super.onDestroy()
    }
}
