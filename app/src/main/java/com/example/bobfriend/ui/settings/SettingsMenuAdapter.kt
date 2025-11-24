package com.example.bobfriend.ui.settings

import android.view.*
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.bobfriend.R
import com.example.bobfriend.data.model.SettingsMenuItem

class SettingsMenuAdapter(
    private val items: List<SettingsMenuItem>,
    private val onClick: (SettingsMenuItem) -> Unit
) : RecyclerView.Adapter<SettingsMenuAdapter.MenuViewHolder>() {

    inner class MenuViewHolder(val view: View) : RecyclerView.ViewHolder(view) {
        fun bind(item: SettingsMenuItem) {
            view.findViewById<ImageView>(R.id.ivMenuIcon).setImageResource(item.iconResId)
            view.findViewById<TextView>(R.id.tvMenuTitle).text = item.title

            view.setOnClickListener { onClick(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MenuViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_settings_menu, parent, false)
        return MenuViewHolder(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: MenuViewHolder, position: Int) {
        holder.bind(items[position])
    }
}