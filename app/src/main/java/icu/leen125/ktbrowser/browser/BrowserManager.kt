package icu.leen125.ktbrowser.browser

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.webkit.*
import icu.leen125.ktbrowser.data.Tab

class BrowserManager(private val context: Context) {
    
    interface BrowserCallback {
        fun onPageStarted(url: String, title: String)
        fun onPageFinished(url: String, title: String)
        fun onProgressChanged(progress: Int)
        fun onTitleChanged(title: String)
        fun onFaviconChanged(bitmap: Bitmap?)
        fun onUrlChanged(url: String)
        fun onNavigationChanged(canGoBack: Boolean, canGoForward: Boolean)
        fun onLoadingChanged(isLoading: Boolean)
        fun onReceivedError(errorCode: Int, description: String?, failingUrl: String?)
    }
    
    var callback: BrowserCallback? = null
    
    private val mainHandler = Handler(Looper.getMainLooper())
    private var webView: WebView? = null
    
    @SuppressLint("SetJavaScriptEnabled")
    fun attachWebView(webView: WebView) {
        this.webView = webView
        
        val prefs = context.getSharedPreferences("browser_settings", Context.MODE_PRIVATE)
        
        webView.apply {
            settings.apply {
                // Load preferences
                javaScriptEnabled = prefs.getBoolean("javascript_enabled", true)
                domStorageEnabled = true
                databaseEnabled = true
                
                // Performance optimizations
                cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK
                loadWithOverviewMode = true
                useWideViewPort = true
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                
                // Block popups if enabled
                setSupportMultipleWindows(prefs.getBoolean("block_popups", false))
                
                // Security settings
                allowFileAccess = false
                allowContentAccess = false
                setGeolocationEnabled(false)
                
                // Enable hardware acceleration
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    safeBrowsingEnabled = true
                }
                
                // Optimize rendering
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                    mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                }
                
                // Enable automatic image loading
                blockNetworkImage = false
                loadsImagesAutomatically = true
                
                // Set text zoom to 100%
                textZoom = 100
            }
            
            // Enable hardware acceleration for better performance
            setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
            
            webViewClient = createWebViewClient()
            webChromeClient = createChromeClient()
            
            setBackgroundColor(android.graphics.Color.WHITE)
        }
    }
    
    private fun createWebViewClient(): WebViewClient {
        return object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                url?.let { callback?.onPageStarted(it, view?.title ?: "") }
                favicon?.let { callback?.onFaviconChanged(it) }
            }
            
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                url?.let { callback?.onPageFinished(it, view?.title ?: "") }
                updateNavigationState()
            }
            
            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true) {
                    callback?.onReceivedError(
                        error?.errorCode ?: -1,
                        error?.description?.toString(),
                        request.url.toString()
                    )
                }
            }
            
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                request?.url?.let { url ->
                    // Handle external URLs
                    val scheme = url.scheme
                    if (scheme == "http" || scheme == "https") {
                        return false
                    }
                    // Try to open other schemes externally
                    try {
                        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, url)
                        context.startActivity(intent)
                    } catch (e: Exception) {
                        // Ignore
                    }
                    return true
                }
                return false
            }
        }
    }
    
    private fun createChromeClient(): WebChromeClient {
        return object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                super.onProgressChanged(view, newProgress)
                callback?.onProgressChanged(newProgress)
            }
            
            override fun onReceivedTitle(view: WebView?, title: String?) {
                super.onReceivedTitle(view, title)
                title?.let { callback?.onTitleChanged(it) }
            }
            
            override fun onReceivedIcon(view: WebView?, icon: Bitmap?) {
                super.onReceivedIcon(view, icon)
                icon?.let { callback?.onFaviconChanged(it) }
            }
        }
    }
    
    fun loadUrl(url: String) {
        webView?.loadUrl(url)
    }
    
    fun loadUrlWithHeaders(url: String, headers: Map<String, String>) {
        webView?.loadUrl(url, headers)
    }
    
    fun loadData(data: String, mimeType: String = "text/html", encoding: String = "utf-8") {
        webView?.loadData(data, mimeType, encoding)
    }
    
    fun goBack() {
        webView?.goBack()
    }
    
    fun goForward() {
        webView?.goForward()
    }
    
    fun reload() {
        webView?.reload()
    }
    
    fun stopLoading() {
        webView?.stopLoading()
    }
    
    fun canGoBack(): Boolean = webView?.canGoBack() == true
    
    fun canGoForward(): Boolean = webView?.canGoForward() == true
    
    fun getCurrentUrl(): String? = webView?.url
    
    fun getCurrentTitle(): String? = webView?.title
    
    fun clearHistory() {
        webView?.clearHistory()
    }
    
    fun clearCache(includeDisk: Boolean) {
        webView?.clearCache(includeDisk)
    }
    
    fun clearSslPreferences() {
        webView?.clearSslPreferences()
    }
    
    fun destroy() {
        webView?.apply {
            clearHistory()
            clearCache(true)
            clearFormData()
            clearSslPreferences()
            loadUrl("about:blank")
            removeAllViews()
            destroy()
        }
        webView = null
    }
    
    private fun updateNavigationState() {
        mainHandler.post {
            callback?.onNavigationChanged(canGoBack(), canGoForward())
        }
    }
    
    fun captureBitmap(callback: (Bitmap?) -> Unit) {
        webView?.post {
            try {
                val bitmap = webView?.capturePicture()?.let { picture ->
                    if (picture.width > 0 && picture.height > 0) {
                        val scaledBitmap = Bitmap.createBitmap(
                            picture.width,
                            picture.height,
                            Bitmap.Config.ARGB_8888
                        )
                        val canvas = android.graphics.Canvas(scaledBitmap)
                        picture.draw(canvas)
                        scaledBitmap
                    } else null
                }
                callback(bitmap)
            } catch (e: Exception) {
                callback(null)
            }
        }
    }
}