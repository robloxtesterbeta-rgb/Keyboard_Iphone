package com.premium.keyboard

import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val prefs = getSharedPreferences("keyboard_prefs", Context.MODE_PRIVATE)
        val isActivated = prefs.getBoolean("is_activated", false)

        if (isActivated) {
            Toast.makeText(this, "Клавиатура уже активирована!", Toast.LENGTH_SHORT).show()
        }

        val pinEditText = findViewById<EditText>(R.id.pinEditText)
        val activateBtn = findViewById<Button>(R.id.activateBtn)

        activateBtn.setOnClickListener {
            val enteredCode = pinEditText.text.toString().trim()
            if (enteredCode == "PREMIUM___666888@@") {
                prefs.edit().putBoolean("is_activated", true).apply()
                Toast.makeText(this, "УСПЕХ! Клавиатура разблокирована.", Toast.LENGTH_LONG).show()
                pinEditText.setText("")
            } else {
                Toast.makeText(this, "Неверный код!", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
