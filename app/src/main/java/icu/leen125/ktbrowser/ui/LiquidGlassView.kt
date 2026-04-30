package icu.leen125.ktbrowser.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.core.graphics.ColorUtils

class LiquidGlassView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {
    
    private val glassPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    
    private var cornerRadius = 24f
    private var glassAlpha = 0.15f
    private var animationProgress = 0f
    
    private val glassColor = Color.parseColor("#FFFFFF")
    private val borderColor = Color.parseColor("#30FFFFFF")
    
    private var gradientMatrix = Matrix()
    private var glassGradient: LinearGradient? = null
    
    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        
        borderPaint.apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            color = borderColor
        }
        
        highlightPaint.apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.5f
            color = Color.argb(80, 255, 255, 255)
        }
        
        startAmbientAnimation()
    }
    
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateGradient()
    }
    
    private fun updateGradient() {
        if (width <= 0 || height <= 0) return
        
        val glassColorWithAlpha = ColorUtils.setAlphaComponent(glassColor, (glassAlpha * 255).toInt())
        
        glassGradient = LinearGradient(
            0f, 0f,
            width * 0.8f, height * 0.6f,
            intArrayOf(
                ColorUtils.setAlphaComponent(glassColorWithAlpha, 180),
                ColorUtils.setAlphaComponent(glassColorWithAlpha, 100),
                ColorUtils.setAlphaComponent(glassColorWithAlpha, 40)
            ),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        
        glassPaint.shader = glassGradient
    }
    
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        val rect = RectF(
            2f, 2f,
            width - 2f, height - 2f
        )
        
        // Draw shadow
        canvas.save()
        canvas.clipRect(rect)
        
        // Main glass effect
        glassPaint.alpha = (glassAlpha * 255 * (0.9f + 0.1f * animationProgress)).toInt()
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, glassPaint)
        
        // Border
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, borderPaint)
        
        // Top highlight
        val highlightRect = RectF(
            4f, 4f,
            width - 4f, cornerRadius + 4f
        )
        canvas.drawRoundRect(highlightRect, cornerRadius, cornerRadius, highlightPaint)
        
        canvas.restore()
        
        // Ambient light animation
        if (animationProgress > 0) {
            val animRect = RectF(
                (width * 0.2f * animationProgress), 0f,
                (width * 0.6f * animationProgress), height.toFloat()
            )
            val animPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    animRect.left, 0f, animRect.right, 0f,
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.argb(30, 255, 255, 255),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(animRect, animPaint)
        }
    }
    
    private fun startAmbientAnimation() {
        ValueAnimator.ofFloat(0f, 1f, 0f).apply {
            duration = 3000
            repeatCount = ValueAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { animation ->
                animationProgress = animation.animatedValue as Float
                invalidate()
            }
            start()
        }
    }
    
    fun setGlassAlpha(alpha: Float) {
        this.glassAlpha = alpha.coerceIn(0f, 1f)
        updateGradient()
        invalidate()
    }
    
    fun setCornerRadius(radius: Float) {
        this.cornerRadius = radius
        invalidate()
    }
}