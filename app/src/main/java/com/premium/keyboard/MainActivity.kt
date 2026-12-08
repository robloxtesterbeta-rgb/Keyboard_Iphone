package com.premium.keyboard

import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val prefs = getSharedPreferences("keyboard_prefs", Context.MODE_PRIVATE)
        val isActivated = prefs.getBoolean("is_activated", false)

        val statusText = findViewById<TextView>(R.id.statusText)
        if (isActivated) {
            statusText.text = "Клавиатура активирована!"
            statusText.setTextColor(android.graphics.Color.GREEN)
        }

        val pinEditText = findViewById<EditText>(R.id.pinEditText)
        val activateBtn = findViewById<Button>(R.id.activateBtn)
        val heightSeekBar = findViewById<SeekBar>(R.id.heightSeekBar)
        val heightLabel = findViewById<TextView>(R.id.heightLabel)

        // Загружаем сохраненную высоту
        val savedHeight = prefs.getInt("keyboard_height", 300)
        heightSeekBar.progress = savedHeight
        heightLabel.text = "Высота клавиатуры: ${savedHeight}dp"

        // Слушаем движение ползунка
        heightSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                heightLabel.text = "Высота клавиатуры: ${progress}dp"
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                // Сохраняем высоту в память
                prefs.edit().putInt("keyboard_height", seekBar?.progress ?: 300).apply()
                Toast.makeText(this@MainActivity, "Высота сохранена!", Toast.LENGTH_SHORT).show()
            }
        })

        activateBtn.setOnClickListener {
            val enteredCode = pinEditText.text.toString().trim()
            if (enteredCode == "PREMIUM___666888@@") {
                prefs.edit().putBoolean("is_activated", true).apply()
                statusText.text = "Клавиатура активирована!"
                statusText.setTextColor(android.graphics.Color.GREEN)
                Toast.makeText(this, "УСПЕХ! Клавиатура разблокирована.", Toast.LENGTH_LONG).show()
                pinEditText.setText("")
            } else {
                Toast.makeText(this, "Неверный код!", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
