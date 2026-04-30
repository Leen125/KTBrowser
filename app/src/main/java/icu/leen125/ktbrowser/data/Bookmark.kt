package icu.leen125.ktbrowser.data

data class Bookmark(
    val id: String = System.currentTimeMillis().toString(),
    val title: String,
    val url: String,
    val favicon: String = "",
    val timestamp: Long = System.currentTimeMillis()
)