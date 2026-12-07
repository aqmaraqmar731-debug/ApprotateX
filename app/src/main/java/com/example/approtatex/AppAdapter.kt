package com.example.approtatex

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class AppAdapter(
    private val items: List<AppInfo>,
    initialSelected: Set<String>
) : RecyclerView.Adapter<AppAdapter.VH>() {

    private val selected = initialSelected.toMutableSet()

    class VH(val root: View, val check: CheckBox, val label: TextView) : RecyclerView.ViewHolder(root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_app, parent, false)
        return VH(v, v.findViewById(R.id.checkbox), v.findViewById(R.id.appLabel))
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.label.text = item.label
        holder.check.setOnCheckedChangeListener(null)
        holder.check.isChecked = selected.contains(item.packageName)
        holder.check.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) selected.add(item.packageName) else selected.remove(item.packageName)
        }
        holder.root.setOnClickListener { holder.check.isChecked = !holder.check.isChecked }
    }

    override fun getItemCount() = items.size

    fun getSelected(): List<AppInfo> = items.filter { selected.contains(it.packageName) }
}
