package icu.leen125.ktbrowser.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File

class BookmarkManager private constructor(context: Context) {
    
    private val file = File(context.filesDir, "bookmarks.json")
    private val gson = Gson()
    private val prefs = context.getSharedPreferences("browser_prefs", Context.MODE_PRIVATE)
    
    companion object {
        @Volatile
        private var instance: BookmarkManager? = null
        
        fun getInstance(context: Context): BookmarkManager {
            return instance ?: synchronized(this) {
                instance ?: BookmarkManager(context.applicationContext).also { instance = it }
            }
        }
    }
    
    fun getBookmarks(): MutableList<Bookmark> {
        return try {
            if (file.exists()) {
                val json = file.readText()
                val type = object : TypeToken<MutableList<Bookmark>>() {}.type
                gson.fromJson(json, type) ?: mutableListOf()
            } else {
                mutableListOf()
            }
        } catch (e: Exception) {
            mutableListOf()
        }
    }
    
    fun addBookmark(bookmark: Bookmark) {
        val bookmarks = getBookmarks()
        if (!bookmarks.any { it.url == bookmark.url }) {
            bookmarks.add(0, bookmark)
            saveBookmarks(bookmarks)
        }
    }
    
    fun removeBookmark(url: String) {
        val bookmarks = getBookmarks()
        bookmarks.removeAll { it.url == url }
        saveBookmarks(bookmarks)
    }
    
    fun isBookmarked(url: String): Boolean {
        return getBookmarks().any { it.url == url }
    }
    
    private fun saveBookmarks(bookmarks: List<Bookmark>) {
        try {
            file.writeText(gson.toJson(bookmarks))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    fun getHomepage(): String {
        return prefs.getString("homepage", "https://www.bing.com") ?: "https://www.bing.com"
    }
    
    fun setHomepage(url: String) {
        prefs.edit().putString("homepage", url).apply()
    }
    
    fun clearData() {
        if (file.exists()) file.delete()
        prefs.edit().clear().apply()
    }
}