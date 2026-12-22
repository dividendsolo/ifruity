package com.dividendsolo.ifruity

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView

class AppAdapter(
    private val apps: List<AppInfo>,
    private val iconSizePx: Int,
    private val onSelect: (AppInfo) -> Unit,
    private val onLaunch: (AppInfo) -> Unit
) : RecyclerView.Adapter<AppAdapter.VH>() {

    private val cache = HashMap<String, android.graphics.Bitmap>()

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val icon: ImageView = v.findViewById(R.id.icon)
        val ring: View = v.findViewById(R.id.ring)
        val dot: View = v.findViewById(R.id.dot)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_app, parent, false)
        return VH(v)
    }

    override fun getItemCount(): Int = apps.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val app = apps[position]
        val bmp = cache.getOrPut(app.key) {
            if (app.letter != null) IconFactory.circle(app.letter, app.color, iconSizePx)
            else IconFactory.iconCircle(app.icon, app.color, iconSizePx)
        }
        holder.icon.setImageBitmap(bmp)
        holder.dot.visibility = if (NotificationStore.count(app.packageName) > 0) View.VISIBLE else View.GONE
        holder.ring.visibility = View.GONE
        holder.itemView.setOnClickListener {
            holder.ring.visibility = View.VISIBLE
            onSelect(app)
            onLaunch(app)
        }
        holder.itemView.setOnFocusChangeListener { _, has ->
            holder.ring.visibility = if (has) View.VISIBLE else View.GONE
            if (has) onSelect(app)
        }
    }
}
