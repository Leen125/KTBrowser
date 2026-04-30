package icu.leen125.ktbrowser

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import icu.leen125.ktbrowser.browser.BrowserManager
import icu.leen125.ktbrowser.data.Bookmark
import icu.leen125.ktbrowser.data.BookmarkManager
import icu.leen125.ktbrowser.data.Tab
import icu.leen125.ktbrowser.databinding.ActivityMainBinding
import icu.leen125.ktbrowser.databinding.LayoutMenuPopupBinding
import icu.leen125.ktbrowser.databinding.LayoutTabSheetBinding
import icu.leen125.ktbrowser.ui.LiquidGlassToolbar
import icu.leen125.ktbrowser.ui.TabAdapter
import icu.leen125.ktbrowser.util.WebUtils
import java.util.Base64

class MainActivity : AppCompatActivity(), LiquidGlassToolbar.OnToolbarClickListener, BrowserManager.BrowserCallback {
    
    private lateinit var binding: ActivityMainBinding
    private lateinit var browserManager: BrowserManager
    private lateinit var bookmarkManager: BookmarkManager
    private lateinit var tabAdapter: TabAdapter
    
    private val tabs = mutableListOf<Tab>()
    private var currentTabIndex = 0
    private var isLoading = false
    
    private lateinit var menuBinding: LayoutMenuPopupBinding
    private lateinit var tabSheetBinding: LayoutTabSheetBinding
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        // Initialize managers
        browserManager = BrowserManager(this)
        bookmarkManager = BookmarkManager.getInstance(this)
        
        // Setup views
        setupWebView()
        setupAddressBar()
        setupToolbar()
        setupTabSheet()
        setupMenu()
        
        // Create initial tab
        if (tabs.isEmpty()) {
            createNewTab()
        }
    }
    
    private fun setupWebView() {
        browserManager.callback = this
        browserManager.attachWebView(binding.webView)
    }
    
    private fun setupAddressBar() {
        binding.addressBar.onSearchSubmit = { query ->
            val url = WebUtils.formatUrl(query, bookmarkManager.getHomepage().let {
                it + "/search?q=%s"
            })
            loadUrl(url)
            hideKeyboard()
        }
        
        binding.addressBar.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                binding.addressBar.showKeyboardDelayed()
            }
        }
    }
    
    private fun setupToolbar() {
        binding.toolbar.listener = this
    }
    
    private fun setupTabSheet() {
        tabSheetBinding = LayoutTabSheetBinding.bind(binding.tabSheet.root)
        
        tabAdapter = TabAdapter(tabs,
            onTabClick = { position ->
                switchToTab(position)
                hideTabSheet()
            },
            onCloseClick = { position ->
                closeTab(position)
            }
        )
        
        tabSheetBinding.tabsRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = tabAdapter
        }
        
        tabSheetBinding.addTabButton.setOnClickListener {
            createNewTab()
            tabAdapter.updateTabs(tabs)
            updateTabCount()
        }
        
        binding.tabSheetDim.setOnClickListener {
            hideTabSheet()
        }
        
        binding.tabSheet.root.setOnClickListener { /* consume click */ }
    }
    
    private fun setupMenu() {
        menuBinding = LayoutMenuPopupBinding.bind(binding.menuPopup.root)
        
        menuBinding.menuBookmarks.setOnClickListener {
            val url = browserManager.getCurrentUrl()
            if (url != null) {
                toggleBookmark(url)
            }
            hideMenu()
        }
        
        menuBinding.menuShare.setOnClickListener {
            shareCurrentPage()
            hideMenu()
        }
        
        menuBinding.menuSettings.setOnClickListener {
            hideMenu()
            startActivity(Intent(this, SettingsActivity::class.java))
        }
    }
    
    // Tab Management
    private fun createNewTab(homepage: String? = null): Tab {
        val tab = Tab.newTab(homepage ?: bookmarkManager.getHomepage())
        tabs.add(tab)
        currentTabIndex = tabs.size - 1
        updateCurrentTab()
        return tab
    }
    
    private fun switchToTab(index: Int) {
        if (index in tabs.indices) {
            // Save current tab state
            saveCurrentTabState()
            
            currentTabIndex = index
            updateCurrentTab()
        }
    }
    
    private fun closeTab(position: Int) {
        if (position in tabs.indices) {
            val wasCurrentTab = position == currentTabIndex
            tabs.removeAt(position)
            
            if (tabs.isEmpty()) {
                createNewTab()
            } else if (wasCurrentTab) {
                currentTabIndex = position.coerceIn(0, tabs.size - 1)
            } else if (position < currentTabIndex) {
                currentTabIndex--
            }
            
            updateCurrentTab()
            tabAdapter.updateTabs(tabs)
            updateTabCount()
        }
    }
    
    private fun saveCurrentTabState() {
        if (currentTabIndex in tabs.indices) {
            val tab = tabs[currentTabIndex]
            tab.url = browserManager.getCurrentUrl() ?: ""
            tab.title = browserManager.getCurrentTitle() ?: ""
            browserManager.captureBitmap { bitmap ->
                tab.favicon = bitmap?.let { encodeBitmap(it) } ?: ""
            }
        }
    }
    
    private fun updateCurrentTab() {
        val tab = tabs.getOrNull(currentTabIndex) ?: return
        
        binding.addressBar.setText(tab.url)
        binding.webViewContainer.visibility = View.VISIBLE
        
        if (tab.url.isNotEmpty()) {
            browserManager.loadUrl(tab.url)
        } else {
            browserManager.loadUrl(tab.url.ifEmpty { bookmarkManager.getHomepage() })
        }
    }
    
    private fun updateTabCount() {
        tabSheetBinding.tabCount.text = "${tabs.size} 个标签页"
    }
    
    // Navigation
    private fun loadUrl(url: String) {
        saveCurrentTabState()
        if (currentTabIndex in tabs.indices) {
            tabs[currentTabIndex].url = url
        }
        browserManager.loadUrl(url)
    }
    
    // BrowserManager.Callback
    override fun onPageStarted(url: String, title: String) {
        runOnUiThread {
            binding.addressBar.setText(url)
            isLoading = true
            binding.loadingOverlay.visibility = View.VISIBLE
            binding.toolbar.setRefreshIcon(true)
            
            if (currentTabIndex in tabs.indices) {
                tabs[currentTabIndex].apply {
                    this.url = url
                    this.title = title
                    this.isLoading = true
                }
            }
        }
    }
    
    override fun onPageFinished(url: String, title: String) {
        runOnUiThread {
            binding.addressBar.setText(url)
            binding.loadingOverlay.visibility = View.GONE
            isLoading = false
            binding.toolbar.setRefreshIcon(false)
            
            if (currentTabIndex in tabs.indices) {
                tabs[currentTabIndex].apply {
                    this.url = url
                    this.title = title
                    this.isLoading = false
                }
            }
        }
    }
    
    override fun onProgressChanged(progress: Int) {
        runOnUiThread {
            if (progress < 100) {
                binding.progressBar.visibility = View.VISIBLE
                binding.progressBar.progress = progress
            } else {
                binding.progressBar.visibility = View.GONE
                binding.progressBar.progress = 0
            }
        }
    }
    
    override fun onTitleChanged(title: String) {
        runOnUiThread {
            if (currentTabIndex in tabs.indices) {
                tabs[currentTabIndex].title = title
            }
        }
    }
    
    override fun onFaviconChanged(bitmap: Bitmap?) {
        runOnUiThread {
            if (currentTabIndex in tabs.indices && bitmap != null) {
                tabs[currentTabIndex].favicon = encodeBitmap(bitmap)
            }
        }
    }
    
    override fun onUrlChanged(url: String) {
        runOnUiThread {
            binding.addressBar.setText(url)
        }
    }
    
    override fun onNavigationChanged(canGoBack: Boolean, canGoForward: Boolean) {
        runOnUiThread {
            binding.toolbar.setBackEnabled(canGoBack)
            binding.toolbar.setForwardEnabled(canGoForward)
            
            if (currentTabIndex in tabs.indices) {
                tabs[currentTabIndex].apply {
                    this.canGoBack = canGoBack
                    this.canGoForward = canGoForward
                }
            }
        }
    }
    
    override fun onLoadingChanged(isLoading: Boolean) {
        this.isLoading = isLoading
    }
    
    override fun onReceivedError(errorCode: Int, description: String?, failingUrl: String?) {
        runOnUiThread {
            Toast.makeText(this, "页面加载失败", Toast.LENGTH_SHORT).show()
        }
    }
    
    // Toolbar Listener
    override fun onBackClick() {
        if (browserManager.canGoBack()) {
            browserManager.goBack()
        }
    }
    
    override fun onForwardClick() {
        if (browserManager.canGoForward()) {
            browserManager.goForward()
        }
    }
    
    override fun onRefreshClick() {
        if (isLoading) {
            browserManager.stopLoading()
        } else {
            browserManager.reload()
        }
    }
    
    override fun onHomeClick() {
        loadUrl(bookmarkManager.getHomepage())
    }
    
    override fun onTabsClick() {
        showTabSheet()
    }
    
    override fun onMenuClick() {
        toggleMenu()
    }
    
    // Tab Sheet Animation
    private fun showTabSheet() {
        tabAdapter.updateTabs(tabs)
        updateTabCount()
        
        val screenHeight = resources.displayMetrics.heightPixels.toFloat()
        val dimHeight = binding.tabSheetDim.layoutParams.height.coerceAtLeast(screenHeight.toInt())
        
        binding.tabSheetDim.visibility = View.VISIBLE
        binding.tabSheet.root.visibility = View.VISIBLE
        binding.tabSheet.root.translationY = screenHeight
        
        binding.tabSheetDim.animate()
            .alpha(1f)
            .setDuration(300)
            .start()
        
        binding.tabSheet.root.animate()
            .translationY(0f)
            .setDuration(300)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()
    }
    
    private fun hideTabSheet() {
        val screenHeight = resources.displayMetrics.heightPixels.toFloat()
        
        binding.tabSheetDim.animate()
            .alpha(0f)
            .setDuration(250)
            .setListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    binding.tabSheetDim.visibility = View.GONE
                }
            })
            .start()
        
        binding.tabSheet.root.animate()
            .translationY(screenHeight)
            .setDuration(250)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .setListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    binding.tabSheet.root.visibility = View.GONE
                }
            })
            .start()
    }
    
    // Menu Animation
    private fun toggleMenu() {
        if (binding.menuPopup.root.visibility == View.VISIBLE) {
            hideMenu()
        } else {
            showMenu()
        }
    }
    
    private fun showMenu() {
        binding.menuPopup.root.visibility = View.VISIBLE
        binding.menuPopup.root.alpha = 0f
        binding.menuPopup.root.scaleX = 0.8f
        binding.menuPopup.root.scaleY = 0.8f
        
        binding.menuPopup.root.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(200)
            .start()
    }
    
    private fun hideMenu() {
        binding.menuPopup.root.animate()
            .alpha(0f)
            .scaleX(0.8f)
            .scaleY(0.8f)
            .setDuration(150)
            .withEndAction {
                binding.menuPopup.root.visibility = View.GONE
            }
            .start()
    }
    
    // Menu Actions
    private fun toggleBookmark(url: String) {
        val title = browserManager.getCurrentTitle() ?: url
        
        if (bookmarkManager.isBookmarked(url)) {
            bookmarkManager.removeBookmark(url)
            Toast.makeText(this, R.string.bookmark_removed, Toast.LENGTH_SHORT).show()
        } else {
            bookmarkManager.addBookmark(Bookmark(title = title, url = url))
            Toast.makeText(this, R.string.bookmark_added, Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun shareCurrentPage() {
        val url = browserManager.getCurrentUrl() ?: return
        val title = browserManager.getCurrentTitle() ?: url
        
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, url)
        }
        
        startActivity(Intent.createChooser(intent, getString(R.string.share)))
    }
    
    // Utilities
    private fun hideKeyboard() {
        binding.addressBar.clearFocus()
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        imm.hideSoftInputFromWindow(binding.addressBar.windowToken, 0)
    }

    private fun encodeBitmap(bitmap: Bitmap): String {
        val stream = java.io.ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 80, stream)
        return Base64.getEncoder().encodeToString(stream.toByteArray())
    }
    
    // Handle back press
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        when {
            binding.menuPopup.root.visibility == View.VISIBLE -> hideMenu()
            binding.tabSheet.root.visibility == View.VISIBLE -> hideTabSheet()
            browserManager.canGoBack() -> browserManager.goBack()
            tabs.size > 1 -> {
                closeTab(currentTabIndex)
                tabAdapter.updateTabs(tabs)
            }
            else -> super.onBackPressed()
        }
    }
    
    override fun onResume() {
        super.onResume()
        browserManager.attachWebView(binding.webView)
    }
    
    override fun onPause() {
        super.onPause()
        saveCurrentTabState()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        browserManager.destroy()
    }
    
    // Handle intents
    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        intent?.data?.let { uri ->
            loadUrl(uri.toString())
        }
    }
}