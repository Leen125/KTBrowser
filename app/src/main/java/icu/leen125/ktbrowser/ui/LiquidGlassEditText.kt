package icu.leen125.ktbrowser.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.appcompat.widget.AppCompatEditText
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.widget.doAfterTextChanged
import icu.leen125.ktbrowser.R
import icu.leen125.ktbrowser.util.ViewUtils

class LiquidGlassEditText @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.editTextStyle
) : AppCompatEditText(context, attrs, defStyleAttr) {
    
    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    
    private var cornerRadius = ViewUtils.dpToPx(context, 12f).toFloat()
    private var isFocused = false
    private var focusAnimation = 0f
    
    private val bgColor = Color.parseColor("#F5F5F7")
    private val bgColorFocused = Color.WHITE
    private val borderColor = Color.parseColor("#E0E0E0")
    private val borderColorFocused = Color.parseColor("#007AFF")
    
    var onSearchSubmit: ((String) -> Unit)? = null
    
    private var searchIcon: Bitmap? = null
    private var clearIcon: Bitmap? = null
    
    init {
        setupIcons()
        setupListeners()
        updatePaints()
    }
    
    private fun setupIcons() {
        setWillNotDraw(false)
        
        val iconSize = ViewUtils.dpToPx(context, 20f)
        
        // Search icon
        ContextCompat.getDrawable(context, R.drawable.ic_search)?.let { drawable ->
            val wrapped = DrawableCompat.wrap(drawable.mutate())
            DrawableCompat.setTint(wrapped, Color.parseColor("#8E8E93"))
            searchIcon = ViewUtils.createRoundedBitmap(wrapped, 4f)
        }
        
        // Clear icon
        ContextCompat.getDrawable(context, R.drawable.ic_close)?.let { drawable ->
            val wrapped = DrawableCompat.wrap(drawable.mutate())
            DrawableCompat.setTint(wrapped, Color.parseColor("#8E8E93"))
            clearIcon = ViewUtils.createRoundedBitmap(wrapped, iconSize / 2f)
        }
    }
    
    private fun setupListeners() {
        onFocusChangeListener = View.OnFocusChangeListener { _, hasFocus ->
            isFocused = hasFocus
            animateFocusChange(hasFocus)
            if (hasFocus) {
                showKeyboard()
            }
        }
        
        doAfterTextChanged { text ->
            postInvalidate()
        }
        
        setOnEditorActionListener { _, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH ||
                (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)) {
                onSearchSubmit?.invoke(text?.toString() ?: "")
                clearFocus()
                true
            } else {
                false
            }
        }
    }
    
    private fun animateFocusChange(focused: Boolean) {
        ValueAnimator.ofFloat(if (focused) 0f else 1f, if (focused) 1f else 0f).apply {
            duration = 200
            addUpdateListener { animation ->
                focusAnimation = animation.animatedValue as Float
                updatePaints()
                invalidate()
            }
            start()
        }
    }
    
    private fun updatePaints() {
        val currentBgColor = blendColor(bgColor, bgColorFocused, focusAnimation)
        val currentBorderColor = blendColor(borderColor, borderColorFocused, focusAnimation)
        
        backgroundPaint.apply {
            color = currentBgColor
            style = Paint.Style.FILL
        }
        
        borderPaint.apply {
            color = currentBorderColor
            style = Paint.Style.STROKE
            strokeWidth = ViewUtils.dpToPx(context, 1.5f * focusAnimation.coerceAtLeast(0.5f)).toFloat()
        }
    }
    
    private fun blendColor(from: Int, to: Int, ratio: Float): Int {
        val inverseRatio = 1f - ratio
        return Color.argb(
            (Color.alpha(from) * inverseRatio + Color.alpha(to) * ratio).toInt(),
            (Color.red(from) * inverseRatio + Color.red(to) * ratio).toInt(),
            (Color.green(from) * inverseRatio + Color.green(to) * ratio).toInt(),
            (Color.blue(from) * inverseRatio + Color.blue(to) * ratio).toInt()
        )
    }
    
    override fun onDraw(canvas: Canvas) {
        val padding = ViewUtils.dpToPx(context, 12f)
        val iconPadding = ViewUtils.dpToPx(context, 36f)
        
        // Draw background
        val rect = RectF(padding.toFloat(), padding.toFloat(),
            (width - padding).toFloat(), (height - padding).toFloat())
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, backgroundPaint)
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, borderPaint)
        
        // Draw search icon
        searchIcon?.let { icon ->
            val iconX = padding + ViewUtils.dpToPx(context, 10f).toFloat()
            val iconY = (height - icon.height) / 2f
            canvas.drawBitmap(icon, iconX, iconY, null)
        }
        
        // Draw clear button
        if (!text.isNullOrEmpty()) {
            clearIcon?.let { icon ->
                val iconX = (width - padding - icon.width - ViewUtils.dpToPx(context, 8f).toFloat())
                val iconY = (height - icon.height) / 2f
                canvas.drawBitmap(icon, iconX, iconY, null)
            }
        }
        
        // Set text padding
        setPadding(iconPadding + padding, padding, padding, padding)
        
        super.onDraw(canvas)
    }
    
    private fun showKeyboard() {
        requestFocus()
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showSoftInput(this, InputMethodManager.SHOW_IMPLICIT)
    }
    
    fun showKeyboardDelayed() {
        postDelayed({
            showKeyboard()
        }, 300)
    }
}