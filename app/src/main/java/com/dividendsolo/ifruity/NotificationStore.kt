package com.dividendsolo.ifruity

import android.os.Handler
import android.os.Looper
import java.util.concurrent.ConcurrentHashMap

object NotificationStore {
    private val counts = ConcurrentHashMap<String, Int>()
    private val main = Handler(Looper.getMainLooper())
    var onChange: (() -> Unit)? = null

    fun set(pkg: String, count: Int) {
        if (count <= 0) counts.remove(pkg) else counts[pkg] = count
        fire()
    }

    private val known = java.util.Collections.synchronizedSet(HashSet<String>())
    fun setKnown(list: Collection<String>) { synchronized(known) { known.clear(); known.addAll(list) } }
    fun knownPackages(): List<String> = synchronized(known) { known.toList() }

    fun replaceAll(byPkg: Map<String, Int>) {
        counts.clear()
        for ((k, v) in byPkg) if (v > 0) counts[k] = v
        fire()
    }

    fun count(pkg: String): Int = counts[pkg] ?: 0
    fun total(): Int = counts.values.sum()
    fun clear() { counts.clear(); fire() }

    private fun fire() {
        main.post { onChange?.invoke() }
    }
}
