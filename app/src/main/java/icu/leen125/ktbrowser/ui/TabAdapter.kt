package icu.leen125.ktbrowser.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import icu.leen125.ktbrowser.R
import icu.leen125.ktbrowser.data.Tab
import icu.leen125.ktbrowser.util.ViewUtils

class TabAdapter(
    private var tabs: MutableList<Tab>,
    private val onTabClick: (Int) -> Unit,
    private val onCloseClick: (Int) -> Unit
) : RecyclerView.Adapter<TabAdapter.TabViewHolder>() {
    
    inner class TabViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val favicon: ImageView = itemView.findViewById(R.id.tabFavicon)
        val title: TextView = itemView.findViewById(R.id.tabTitle)
        val url: TextView = itemView.findViewById(R.id.tabUrl)
        val closeButton: ImageButton = itemView.findViewById(R.id.closeButton)
        
        init {
            itemView.setOnClickListener {
                onTabClick(adapterPosition)
            }
            closeButton.setOnClickListener {
                onCloseClick(adapterPosition)
            }
        }
    }
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TabViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.layout_tab_item, parent, false)
        return TabViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: TabViewHolder, position: Int) {
        val tab = tabs[position]
        holder.title.text = tab.title.ifEmpty { "新标签页" }
        holder.url.text = tab.url.ifEmpty { "" }
        
        if (tab.favicon.isNotEmpty()) {
            try {
                val bytes = android.util.Base64.decode(tab.favicon, android.util.Base64.DEFAULT)
                val bitmap = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                holder.favicon.setImageBitmap(bitmap)
            } catch (e: Exception) {
                holder.favicon.setImageResource(R.drawable.ic_tabs)
            }
        } else {
            holder.favicon.setImageResource(R.drawable.ic_tabs)
        }
    }
    
    override fun getItemCount(): Int = tabs.size
    
    fun updateTabs(newTabs: MutableList<Tab>) {
        tabs = newTabs
        notifyDataSetChanged()
    }
}