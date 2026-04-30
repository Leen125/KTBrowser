package icu.leen125.ktbrowser.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import icu.leen125.ktbrowser.R
import icu.leen125.ktbrowser.util.ViewUtils

class LiquidGlassToolbar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {
    
    interface OnToolbarClickListener {
        fun onBackClick()
        fun onForwardClick()
        fun onRefreshClick()
        fun onHomeClick()
        fun onTabsClick()
        fun onMenuClick()
    }
    
    var listener: OnToolbarClickListener? = null
    
    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    
    private val buttons = mutableListOf<ToolbarButton>()
    private var pressedButton: ToolbarButton? = null
    private var pressAnimation = 0f
    
    private val cornerRadius = ViewUtils.dpToPx(context, 24f).toFloat()
    
    data class ToolbarButton(
        val type: Type,
        var icon: Bitmap,
        var enabled: Boolean = true,
        var bounds: RectF = RectF()
    )
    
    enum class Type {
        BACK, FORWARD, REFRESH, HOME, TABS, MENU
    }
    
    init {
        setWillNotDraw(false)
        setupButtons()
        setupBackground()
        isClickable = true
    }
    
    private fun setupButtons() {
        val iconSize = ViewUtils.dpToPx(context, 24f)
        val padding = ViewUtils.dpToPx(context, 16f)
        
        val iconConfigs = listOf(
            Type.BACK to R.drawable.ic_back,
            Type.FORWARD to R.drawable.ic_forward,
            Type.REFRESH to R.drawable.ic_refresh,
            Type.HOME to R.drawable.ic_home,
            Type.TABS to R.drawable.ic_tabs,
            Type.MENU to R.drawable.ic_menu
        )
        
        iconConfigs.forEach { (type, iconRes) ->
            ContextCompat.getDrawable(context, iconRes)?.let { drawable ->
                val wrapped = DrawableCompat.wrap(drawable.mutate())
                DrawableCompat.setTint(wrapped, Color.parseColor("#3C3C43"))
                val icon = ViewUtils.createRoundedBitmap(wrapped, 4f)
                buttons.add(ToolbarButton(type, icon))
            }
        }
        
        post { layoutButtons() }
    }
    
    private fun layoutButtons() {
        val count = buttons.size
        if (count == 0 || width == 0) return
        
        val padding = ViewUtils.dpToPx(context, 16f)
        val spacing = ViewUtils.dpToPx(context, 8f)
        val iconSize = ViewUtils.dpToPx(context, 24f)
        
        val totalWidth = count * iconSize + (count - 1) * spacing
        val startX = (width - totalWidth) / 2f
        val iconY = (height - iconSize) / 2f
        
        buttons.forEachIndexed { index, button ->
            val x = startX + index * (iconSize + spacing)
            button.bounds = RectF(x, iconY, x + iconSize, iconY + iconSize)
        }
    }
    
    private fun setupBackground() {
        backgroundPaint.apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                intArrayOf(
                    Color.parseColor("#F5F5F7"),
                    Color.parseColor("#F0F0F0")
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            style = Paint.Style.FILL
        }
        
        highlightPaint.apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), 0f,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(20, 255, 255, 255),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            style = Paint.Style.FILL
        }
    }
    
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        setupBackground()
        layoutButtons()
    }
    
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        // Draw background with rounded corners
        val rect = RectF(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, backgroundPaint)
        
        // Draw highlight
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, highlightPaint)
        
        // Draw buttons
        buttons.forEach { button ->
            val alpha = if (button.enabled) 255 else 80
            val scale = if (button == pressedButton) 0.9f else 1f
            
            canvas.save()
            canvas.scale(scale, scale, button.bounds.centerX(), button.bounds.centerY())
            
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                colorFilter = if (button.enabled) null else PorterDuffColorFilter(
                    Color.argb(80, 0, 0, 0), PorterDuff.Mode.SRC_IN
                )
            }
            
            val scaledRect = RectF(button.bounds)
            if (scale != 1f) {
                val diffX = (scaledRect.width() * (1 - scale)) / 2
                val diffY = (scaledRect.height() * (1 - scale)) / 2
                scaledRect.inset(diffX, diffY)
            }
            
            canvas.drawBitmap(button.icon, null, scaledRect, paint)
            canvas.restore()
        }
    }
    
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                pressedButton = findButtonAt(event.x, event.y)
                pressedButton?.let {
                    if (it.enabled) {
                        animatePress(it)
                        return true
                    }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                pressedButton?.let { button ->
                    if (button.enabled && button.bounds.contains(event.x, event.y)) {
                        performClick()
                        listener?.let { l ->
                            when (button.type) {
                                Type.BACK -> l.onBackClick()
                                Type.FORWARD -> l.onForwardClick()
                                Type.REFRESH -> l.onRefreshClick()
                                Type.HOME -> l.onHomeClick()
                                Type.TABS -> l.onTabsClick()
                                Type.MENU -> l.onMenuClick()
                            }
                        }
                    }
                }
                pressedButton = null
                invalidate()
            }
        }
        return super.onTouchEvent(event) || (pressedButton != null)
    }
    
    private fun findButtonAt(x: Float, y: Float): ToolbarButton? {
        return buttons.find { it.bounds.contains(x, y) }
    }
    
    private fun animatePress(button: ToolbarButton) {
        ValueAnimator.ofFloat(1f, 0.9f, 1f).apply {
            duration = 150
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                pressAnimation = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }
    
    fun setBackEnabled(enabled: Boolean) {
        buttons.find { it.type == Type.BACK }?.enabled = enabled
        invalidate()
    }
    
    fun setForwardEnabled(enabled: Boolean) {
        buttons.find { it.type == Type.FORWARD }?.enabled = enabled
        invalidate()
    }
    
    fun setRefreshIcon(isLoading: Boolean) {
        buttons.find { it.type == Type.REFRESH }?.let { button ->
            val iconRes = if (isLoading) R.drawable.ic_close else R.drawable.ic_refresh
            ContextCompat.getDrawable(context, iconRes)?.let { drawable ->
                val wrapped = DrawableCompat.wrap(drawable.mutate())
                DrawableCompat.setTint(wrapped, Color.parseColor("#3C3C43"))
                button.icon = ViewUtils.createRoundedBitmap(wrapped, 4f)
                invalidate()
            }
        }
    }
    
    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}