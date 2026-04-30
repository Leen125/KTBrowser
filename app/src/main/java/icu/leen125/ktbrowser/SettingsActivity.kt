package icu.leen125.ktbrowser

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.webkit.CookieManager
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import icu.leen125.ktbrowser.databinding.ActivitySettingsBinding
import icu.leen125.ktbrowser.data.BookmarkManager
import icu.leen125.ktbrowser.util.WebUtils
import java.io.File

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var bookmarkManager: BookmarkManager

    companion object {
        private const val AUTHOR_WEBSITE = "https://www.leen125.icu"
        private const val AUTHOR_EMAIL = "3485706096@qq.com"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        bookmarkManager = BookmarkManager.getInstance(this)

        setupAboutSection()
        setupBrowserSettings()
        setupDataManagement()
        updateCacheSize()
        updateVersionInfo()
    }

    private fun setupAboutSection() {
        binding.emailRow.setOnClickListener {
            copyToClipboard(AUTHOR_EMAIL)
            Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show()
        }

        binding.websiteRow.setOnClickListener {
            openWebsite(AUTHOR_WEBSITE)
        }
    }

    private fun setupBrowserSettings() {
        val prefs = getSharedPreferences("browser_settings", Context.MODE_PRIVATE)

        binding.switchJavascript.isChecked = prefs.getBoolean("javascript_enabled", true)
        binding.switchBlockPopups.isChecked = prefs.getBoolean("block_popups", true)

        binding.switchJavascript.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("javascript_enabled", isChecked).apply()
        }

        binding.switchBlockPopups.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("block_popups", isChecked).apply()
        }

        // Homepage setting
        updateHomepageDisplay()
        binding.homepageRow.setOnClickListener {
            showHomepageDialog()
        }
    }

    private fun updateHomepageDisplay() {
        binding.homepageValue.text = bookmarkManager.getHomepage()
    }

    private fun showHomepageDialog() {
        val editText = EditText(this).apply {
            hint = getString(R.string.enter_homepage)
            setText(bookmarkManager.getHomepage())
            setPadding(48, 32, 48, 32)
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.homepage_setting)
            .setView(editText)
            .setPositiveButton(R.string.save) { _, _ ->
                var url = editText.text.toString().trim()
                if (url.isNotEmpty()) {
                    // Add https:// if no scheme specified
                    if (!url.startsWith("http://") && !url.startsWith("https://")) {
                        url = "https://$url"
                    }
                    // Validate URL
                    if (WebUtils.isValidUrl(url)) {
                        bookmarkManager.setHomepage(url)
                        updateHomepageDisplay()
                        Toast.makeText(this, R.string.homepage_saved, Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this, R.string.error_page, Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun setupDataManagement() {
        binding.clearCacheRow.setOnClickListener {
            clearCache()
        }

        binding.clearCookiesRow.setOnClickListener {
            clearCookies()
        }
    }

    private fun updateCacheSize() {
        Thread {
            val cacheDir = cacheDir
            val size = getFolderSize(cacheDir)
            val sizeText = formatFileSize(size)

            runOnUiThread {
                binding.cacheSizeText.text = sizeText
            }
        }.start()
    }

    private fun updateVersionInfo() {
        try {
            val packageInfo = packageManager.getPackageInfo(packageName, 0)
            val versionName = packageInfo.versionName
            binding.versionText.text = "版本 $versionName"
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun clearCache() {
        Thread {
            val cacheDir = cacheDir
            deleteDir(cacheDir)

            try {
                val webViewCacheDir = File(cacheDir, "webview_cache")
                if (webViewCacheDir.exists()) {
                    deleteDir(webViewCacheDir)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            runOnUiThread {
                Toast.makeText(this, R.string.cache_cleared, Toast.LENGTH_SHORT).show()
                updateCacheSize()
            }
        }.start()
    }

    private fun clearCookies() {
        try {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            Toast.makeText(this, R.string.cookies_cleared, Toast.LENGTH_SHORT).show()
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

    private fun getFolderSize(dir: File): Long {
        var size: Long = 0
        if (dir.isDirectory) {
            dir.listFiles()?.forEach { file ->
                size += if (file.isDirectory) getFolderSize(file) else file.length()
            }
        } else {
            size = dir.length()
        }
        return size
    }

    private fun formatFileSize(size: Long): String {
        return when {
            size < 1024 -> "$size B"
            size < 1024 * 1024 -> String.format("%.1f KB", size / 1024.0)
            size < 1024 * 1024 * 1024 -> String.format("%.1f MB", size / (1024.0 * 1024))
            else -> String.format("%.1f GB", size / (1024.0 * 1024 * 1024))
        }
    }

    private fun copyToClipboard(text: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("KTBrowser", text)
        clipboard.setPrimaryClip(clip)
    }

    private fun openWebsite(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, R.string.error_network, Toast.LENGTH_SHORT).show()
        }
    }
}
