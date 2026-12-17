package com.aurox.app

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val ownerPin = "2484"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val assigned = Prefs.assignedPin(this)

        val scroll = UiKit.screenContainer(this)
        val col = UiKit.pageColumn(this)
        scroll.addView(col)
        setContentView(scroll)

        col.addView(UiKit.titleText(this, "AuroX", 28f))
        col.addView(UiKit.spacer(this, 4))
        col.addView(UiKit.bodyText(this, "Hand-drawn Trading Bot • PIN Gate", 13f, UiKit.MUTED))
        col.addView(UiKit.spacer(this, 16))

        val card = UiKit.sketchCard(this)
        card.addView(UiKit.titleText(this, "Access PIN", 18f))
        card.addView(UiKit.spacer(this, 6))
        card.addView(
            UiKit.bodyText(
                this,
                "Your generated PIN: $assigned\nOwner PIN: $ownerPin",
                12f,
                UiKit.ACCENT_BLUE
            )
        )
        card.addView(UiKit.spacer(this, 10))

        val pinInput = UiKit.sketchInput(this, "Enter 4-digit PIN", singleLine = true).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        card.addView(pinInput)
        card.addView(UiKit.spacer(this, 10))

        val msgTv: TextView = UiKit.bodyText(this, "", 12f, UiKit.ACCENT_RED)
        card.addView(msgTv)
        card.addView(UiKit.spacer(this, 6))

        card.addView(
            UiKit.sketchButton(this, "Unlock AuroX", UiKit.ACCENT_GREEN) {
                val entered = pinInput.text.toString().trim()
                when {
                    entered == ownerPin -> {
                        Prefs.lockPinToOwner(this)
                        openAssistant()
                    }
                    entered == assigned -> {
                        openAssistant()
                    }
                    entered.isEmpty() -> {
                        msgTv.text = "Please enter your PIN."
                    }
                    else -> {
                        msgTv.text = "Invalid PIN. Use $assigned or owner PIN."
                    }
                }
            }
        )

        col.addView(card)
    }

    private fun openAssistant() {
        startActivity(Intent(this, AssistantActivity::class.java))
        finish()
    }
}
