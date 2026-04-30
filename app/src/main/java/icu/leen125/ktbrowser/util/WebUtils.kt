package icu.leen125.ktbrowser.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.webkit.URLUtil
import android.webkit.WebView
import androidx.core.graphics.drawable.RoundedBitmapDrawable
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.net.URL

object WebUtils {
    
    fun isValidUrl(input: String): Boolean {
        return try {
            val url = if (!input.contains("://")) "https://$input" else input
            URL(url)
            URLUtil.isValidUrl(url)
        } catch (e: Exception) {
            false
        }
    }
    
    fun formatUrl(input: String, defaultSearchUrl: String = "https://www.google.com/search?q=%s"): String {
        val trimmed = input.trim()
        
        if (trimmed.isEmpty()) return defaultSearchUrl.format("")
        
        val withScheme = if (!trimmed.contains("://")) "https://$trimmed" else trimmed
        
        return if (URLUtil.isValidUrl(withScheme)) {
            withScheme
        } else {
            defaultSearchUrl.format(trimmed.replace(" ", "+"))
        }
    }
    
    fun getDomain(url: String): String {
        return try {
            val uri = URI(url)
            uri.host ?: url
        } catch (e: Exception) {
            url
        }
    }
    
    fun drawableToBytes(drawable: Drawable?, size: Int = 64): ByteArray? {
        if (drawable == null) return null
        return try {
            val bitmap = if (drawable is BitmapDrawable) {
                drawable.bitmap
            } else {
                val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else size
                val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else size
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                drawable.setBounds(0, 0, canvas.width, canvas.height)
                drawable.draw(canvas)
                bitmap
            }
            
            val outputStream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
            outputStream.toByteArray()
        } catch (e: Exception) {
            null
        }
    }
    
    fun bytesToRoundedDrawable(context: Context, bytes: ByteArray?, size: Int = 24): Drawable? {
        if (bytes == null) return null
        return try {
            val bitmap = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            val drawable = RoundedBitmapDrawableFactory.create(context.resources, bitmap)
            drawable.cornerRadius = 6f
            drawable
        } catch (e: Exception) {
            null
        }
    }
    
    fun clearWebViewCache(webView: WebView) {
        webView.apply {
            clearCache(true)
            clearFormData()
            clearHistory()
            clearSslPreferences()
        }
        
        // Clear HTTP cache
        try {
            val cacheDir = webView.context.cacheDir
            deleteDir(cacheDir)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    private fun deleteDir(dir: File?): Boolean {
        if (dir == null || !dir.exists()) return false
        return try {
            if (dir.isDirectory) {
                dir.listFiles()?.forEach { child ->
                    deleteDir(child)
                }
            }
            dir.delete()
        } catch (e: Exception) {
            false
        }
    }
    
    fun setDarkMode(webView: WebView, enabled: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            webView.settings.forceDark = if (enabled) {
                android.webkit.WebSettings.FORCE_DARK_ON
            } else {
                android.webkit.WebSettings.FORCE_DARK_OFF
            }
        }
    }
}