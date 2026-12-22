package com.dividendsolo.ifruity

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView

class AppAdapter(
    private val apps: List<AppInfo>,
    private val iconSizePx: Int,
    private val dots: Set<String> = emptySet(),
    private val onSelect: (AppInfo) -> Unit,
    private val onLaunch: (AppInfo) -> Unit
) : RecyclerView.Adapter<AppAdapter.VH>() {

    private val cache = HashMap<String, android.graphics.Bitmap>()
    var selectedKey: String? = null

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
        val hasDot = app.key in dots || NotificationStore.count(app.packageName) > 0
        holder.dot.visibility = if (hasDot) View.VISIBLE else View.GONE
        holder.ring.visibility = if (app.key == selectedKey) View.VISIBLE else View.GONE
        holder.itemView.setOnClickListener {
            selectedKey = app.key
            notifyDataSetChanged()
            onSelect(app)
            onLaunch(app)
        }
        holder.itemView.setOnFocusChangeListener { _, has ->
            if (has) {
                selectedKey = app.key
                notifyDataSetChanged()
                onSelect(app)
            }
        }
    }
}
