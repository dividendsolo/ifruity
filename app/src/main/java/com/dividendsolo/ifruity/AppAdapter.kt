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
    private val onLaunch: (AppInfo) -> Unit,
    private val onLongPress: ((AppInfo) -> Unit)? = null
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

    private fun refreshRings(anchor: View?) {
        val rv = anchor?.parent as? RecyclerView ?: return
        for (i in 0 until rv.childCount) {
            val child = rv.getChildAt(i)
            val ring = child.findViewById<View>(R.id.ring) ?: continue
            ring.visibility = if (child.tag == selectedKey) View.VISIBLE else View.GONE
        }
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val app = apps[position]
        val bmp = cache.getOrPut(app.key) {
            val art = app.art?.let { holder.itemView.context.getDrawable(it) }
            if (art != null) AppRepository.toBitmap(art, iconSizePx)
            else if (app.letter != null) IconFactory.circle(app.letter, app.color, iconSizePx)
            else IconFactory.iconCircle(app.icon, app.color, iconSizePx)
        }
        holder.icon.setImageBitmap(bmp)
        holder.itemView.tag = app.key
        val hasDot = app.key in dots || NotificationStore.count(app.packageName) > 0
        holder.dot.visibility = if (hasDot) View.VISIBLE else View.GONE
        holder.ring.visibility = if (app.key == selectedKey) View.VISIBLE else View.GONE
        holder.itemView.setOnClickListener {
            selectedKey = app.key
            refreshRings(holder.itemView)
            onSelect(app)
            onLaunch(app)
        }
        holder.itemView.setOnLongClickListener {
            onLongPress?.invoke(app)
            true
        }
        holder.itemView.setOnFocusChangeListener { v, has ->
            if (has) {
                selectedKey = app.key
                refreshRings(v)
                onSelect(app)
            }
        }
    }
}
