package com.premium.keyboard

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.widget.LinearLayout
import android.widget.TextView

class PremiumKeyboardService : InputMethodService() {

    private lateinit var keysContainer: LinearLayout
    private lateinit var animatedBg: View
    private lateinit var lockedMsg: TextView
    private var isRuLayout = true
    private var isCaps = false

    // Цвета для переливания (тёмно-синий, фиолетовый, розовый)
    private val colors = intArrayOf(
        Color.parseColor("#0A0A1A"),
        Color.parseColor("#1A0B2E"),
        Color.parseColor("#2B0F3B"),
        Color.parseColor("#0A0A1A")
    )

    override fun onCreateInputView(): View {
        val view = LayoutInflater.from(this).inflate(R.layout.keyboard_layout, null)
        keysContainer = view.findViewById(R.id.keysContainer)
        animatedBg = view.findViewById(R.id.animatedBg)
        lockedMsg = view.findViewById(R.id.lockedMsg)

        val prefs = getSharedPreferences("keyboard_prefs", Context.MODE_PRIVATE)
        val isActivated = prefs.getBoolean("is_activated", false)

        if (!isActivated) {
            // Если ПИН не введен — показываем замок
            keysContainer.visibility = View.GONE
            lockedMsg.visibility = View.VISIBLE
        } else {
            // Если активирована — запускаем красоту
            keysContainer.visibility = View.VISIBLE
            lockedMsg.visibility = View.GONE
            startGradientAnimation()
            buildKeyboard()
        }

        return view
    }

    private fun startGradientAnimation() {
        val animator = ValueAnimator.ofFloat(0f, 1f)
        animator.duration = 5000
        animator.repeatCount = ValueAnimator.INFINITE
        animator.repeatMode = ValueAnimator.REVERSE
        animator.addUpdateListener { animation ->
            val fraction = animation.animatedFraction
            val color = ArgbEvaluator().evaluate(fraction, colors[0], colors[1]) as Int
            val drawable = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(color, colors[2])
            )
            animatedBg.background = drawable
        }
        animator.start()
    }

    private fun createKey(text: String, onPress: () -> Unit): TextView {
        val key = TextView(this).apply {
            this.text = text
            setTextColor(Color.WHITE)
            textSize = if (text.length > 1) 14f else 20f
            gravity = android.view.Gravity.CENTER
            setPadding(0, 30, 0, 30)
            
            // Стеклянный эффект
            val bg = GradientDrawable().apply {
                setColor(Color.parseColor("#33FFFFFF"))
                cornerRadius = 24f
                setStroke(2, Color.parseColor("#44FFFFFF"))
            }
            background = bg
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(6, 6, 6, 6)
            }
        }
        
        key.setOnClickListener {
            vibrate()
            onPress()
        }
        return key
    }
    private fun buildKeyboard() {
        keysContainer.removeAllViews()

        val ruRow1 = "йцукенгшщзхъ".toCharArray()
        val ruRow2 = "фывапролджэ".toCharArray()
        val ruRow3 = "ячсмитьбю".toCharArray()

        val enRow1 = "qwertyuiop".toCharArray()
        val enRow2 = "asdfghjkl".toCharArray()
        val enRow3 = "zxcvbnm".toCharArray()

        val r1 = if (isRuLayout) ruRow1 else enRow1
        val r2 = if (isRuLayout) ruRow2 else enRow2
        val r3 = if (isRuLayout) ruRow3 else enRow3

        // Ряд 1
        val row1Layout = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        r1.forEach { char ->
            val c = if (isCaps) char.uppercaseChar() else char
            row1Layout.addView(createKey(c.toString()) {
                currentInputConnection?.commitText(c.toString(), 1)
            })
        }
        keysContainer.addView(row1Layout)

        // Ряд 2
        val row2Layout = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        r2.forEach { char ->
            val c = if (isCaps) char.uppercaseChar() else char
            row2Layout.addView(createKey(c.toString()) {
                currentInputConnection?.commitText(c.toString(), 1)
            })
        }
        keysContainer.addView(row2Layout)

        // Ряд 3
        val row3Layout = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        
        // Кнопка Caps Lock (Стрелочка вверх)
        row3Layout.addView(createKey("⬆") {
            isCaps = !isCaps
            buildKeyboard() // Перерисовываем клавиатуру
        })

        r3.forEach { char ->
            val c = if (isCaps) char.uppercaseChar() else char
            row3Layout.addView(createKey(c.toString()) {
                currentInputConnection?.commitText(c.toString(), 1)
            })
        }

        // Кнопка Backspace (Стерка)
        row3Layout.addView(createKey("⌫") {
            val ic = currentInputConnection
            val selected = ic?.getSelectedText(0)
            if (selected.isNullOrEmpty()) {
                ic?.deleteSurroundingText(1, 0)
            } else {
                ic?.commitText("", 1)
            }
        })
        keysContainer.addView(row3Layout)

        // Нижний ряд (Пробел, Enter, Смена языка)
        val bottomRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

        val langBtn = createKey("RU/EN") {
            isRuLayout = !isRuLayout
            buildKeyboard()
        }
        bottomRow.addView(langBtn)

        val spaceBtn = createKey("ПРОБЕЛ") {
            currentInputConnection?.commitText(" ", 1)
        }
        // Растягиваем пробел
        spaceBtn.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 3f).apply {
            setMargins(6, 6, 6, 6)
        }
        bottomRow.addView(spaceBtn)

        val enterBtn = createKey("ENTER") {
            val ic = currentInputConnection
            if (ic != null) {
                // ИСПРАВЛЕНО: Добавили ?: EditorInfo.IME_ACTION_NONE
                val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
                if (action != EditorInfo.IME_ACTION_NONE) {
                    ic.performEditorAction(action)
                } else {
                    ic.commitText("\n", 1)
                }
            }
        }
        bottomRow.addView(enterBtn)

        keysContainer.addView(bottomRow)
    }

    private fun vibrate() {
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createOneShot(20, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            vibrator?.vibrate(20)
        }
    }
}
