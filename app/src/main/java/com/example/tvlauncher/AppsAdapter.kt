package com.example.tvlauncher

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.TextView

class AppsAdapter(private val items: List<AppInfo>) : BaseAdapter() {
    override fun getCount() = items.size
    override fun getItem(position: Int) = items[position]
    override fun getItemId(position: Int) = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView
            ?: LayoutInflater.from(parent.context).inflate(R.layout.item_app, parent, false)
        val app = items[position]
        view.findViewById<ImageView>(R.id.icon).setImageDrawable(app.icon)
        view.findViewById<TextView>(R.id.label).text = app.label
        return view
    }
}
