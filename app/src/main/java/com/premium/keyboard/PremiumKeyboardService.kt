package com.premium.keyboard

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

class PremiumKeyboardService : InputMethodService() {

    private lateinit var keysContainer: LinearLayout
    private lateinit var animatedBg: View
    private lateinit var lockedMsg: TextView
    private var isRuLayout = true
    private var isCaps = false

    private val colors = intArrayOf(
        Color.parseColor("#1A0B2E"),
        Color.parseColor("#2B0F3B"),
        Color.parseColor("#0F0C29"),
        Color.parseColor("#1A0B2E")
    )

    override fun onCreateInputView(): View {
        val view = LayoutInflater.from(this).inflate(R.layout.keyboard_layout, null)
        keysContainer = view.findViewById(R.id.keysContainer)
        animatedBg = view.findViewById(R.id.animatedBg)
        lockedMsg = view.findViewById(R.id.lockedMsg)

        val prefs = getSharedPreferences("keyboard_prefs", Context.MODE_PRIVATE)
        val isActivated = prefs.getBoolean("is_activated", false)
        val heightDp = prefs.getInt("keyboard_height", 300) // Читаем высоту (по умолчанию 300)
        
        // Конвертируем dp в пиксели и применяем к клавиатуре
        val heightPx = (heightDp * resources.displayMetrics.density).toInt()
        view.layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            heightPx
        )

        if (!isActivated) {
            keysContainer.visibility = View.GONE
            lockedMsg.visibility = View.VISIBLE
        } else {
            keysContainer.visibility = View.VISIBLE
            lockedMsg.visibility = View.GONE
            startGradientAnimation()
            buildKeyboard()
        }
        return view
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    private fun startGradientAnimation() {
        val animator = ValueAnimator.ofFloat(0f, 1f)
        animator.duration = 6000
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
            
            val bg = GradientDrawable().apply {
                setColor(Color.parseColor("#44FFFFFF")) 
                cornerRadius = 50f 
                setStroke(2, Color.parseColor("#66FFFFFF"))
            }
            background = bg
            // Немного уменьшили отступы и сделали wrap_content для высоты
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(4, 4, 4, 4)
            }
            setPadding(0, 24, 0, 24) 
        }
        
        key.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    v.animate().scaleX(0.85f).scaleY(0.85f).setDuration(50).start()
                    v.setBackgroundColor(Color.parseColor("#88FFFFFF"))
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(50).start()
                    val bg = GradientDrawable().apply {
                        setColor(Color.parseColor("#44FFFFFF"))
                        cornerRadius = 50f
                        setStroke(2, Color.parseColor("#66FFFFFF"))
                    }
                    v.background = bg
                    
                    if (event.action == MotionEvent.ACTION_UP) {
                        vibrate()
                        onPress()
                    }
                    true
                }
                else -> false
            }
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

        val row1Layout = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        r1.forEach { char ->
            val c = if (isCaps) char.uppercaseChar() else char
            row1Layout.addView(createKey(c.toString()) {
                currentInputConnection?.commitText(c.toString(), 1)
            })
        }
        keysContainer.addView(row1Layout)

        val row2Layout = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        r2.forEach { char ->
            val c = if (isCaps) char.uppercaseChar() else char
            row2Layout.addView(createKey(c.toString()) {
                currentInputConnection?.commitText(c.toString(), 1)
            })
        }
        keysContainer.addView(row2Layout)

        val row3Layout = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        
        row3Layout.addView(createKey("⬆") {
            isCaps = !isCaps
            buildKeyboard()
        })

        r3.forEach { char ->
            val c = if (isCaps) char.uppercaseChar() else char
            row3Layout.addView(createKey(c.toString()) {
                currentInputConnection?.commitText(c.toString(), 1)
            })
        }

        row3Layout.addView(createKey("⌫") {
            currentInputConnection?.deleteSurroundingText(1, 0)
        })
        keysContainer.addView(row3Layout)

        val bottomRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

        val langBtn = createKey("RU/EN") {
            isRuLayout = !isRuLayout
            buildKeyboard()
        }
        bottomRow.addView(langBtn)

        val clipboardBtn = createKey("📋") {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = clipboard.primaryClip
            if (clip != null && clip.itemCount > 0) {
                val text = clip.getItemAt(0).text
                if (!text.isNullOrEmpty()) {
                    currentInputConnection?.commitText(text, 1)
                }
            }
        }
        bottomRow.addView(clipboardBtn)

        val spaceBtn = createKey("ПРОБЕЛ") {
            currentInputConnection?.commitText(" ", 1)
        }
        spaceBtn.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 2f).apply {
            setMargins(4, 4, 4, 4)
        }
        bottomRow.addView(spaceBtn)

        val enterBtn = createKey("ENTER") {
            val ic = currentInputConnection
            if (ic != null) {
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
        try {
            val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(15, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(15)
                }
            }
        } catch (e: Exception) { }
    }
}
