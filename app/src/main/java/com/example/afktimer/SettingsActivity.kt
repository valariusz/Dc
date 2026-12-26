package com.example.afktimer

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

class SettingsActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("afk_settings", MODE_PRIVATE)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 32, 32, 32)
        }

        val title = TextView(this).apply {
            text = "AFK TIMER AYARLARI"
            textSize = 24f
            gravity = Gravity.CENTER
        }

        val value = TextView(this).apply {
            textSize = 22f
            gravity = Gravity.CENTER
        }

        val seekBar = SeekBar(this).apply {
            max = 115
            progress = (prefs.getInt("cooldown_seconds", 15) - 5).coerceIn(0, 115)
        }

        fun updateValue(seconds: Int) {
            value.text = "Cooldown: $seconds saniye"
        }

        updateValue(seekBar.progress + 5)

        seekBar.setOnSeekBarChangeListener(object :
            SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(
                seekBar: SeekBar?,
                progress: Int,
                fromUser: Boolean
            ) {
                updateValue(progress + 5)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                prefs.edit()
                    .putInt("cooldown_seconds", (seekBar?.progress ?: 10) + 5)
                    .apply()
            }
        })

        val save = Button(this).apply {
            text = "KAYDET"
            setOnClickListener {
                prefs.edit()
                    .putInt("cooldown_seconds", seekBar.progress + 5)
                    .apply()
                finish()
            }
        }

        layout.addView(title)
        layout.addView(value)
        layout.addView(seekBar)
        layout.addView(save)

        setContentView(layout)
    }
}

