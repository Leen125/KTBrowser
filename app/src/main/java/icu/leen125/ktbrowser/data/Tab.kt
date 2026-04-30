package icu.leen125.ktbrowser.data

data class Tab(
    val id: String = System.currentTimeMillis().toString(),
    var title: String = "新标签页",
    var url: String = "",
    var favicon: String = "",
    var isLoading: Boolean = false,
    var canGoBack: Boolean = false,
    var canGoForward: Boolean = false,
    var progress: Int = 0
) {
    companion object {
        fun newTab(homepage: String = "https://www.google.com"): Tab {
            return Tab(url = homepage, title = "新标签页")
        }
    }
}