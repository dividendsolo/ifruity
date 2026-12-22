package com.dividendsolo.ifruity

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.provider.MediaStore

object HomeOrder {

    private data class Slot(
        val id: String,
        val art: Int,
        val label: String,
        val color: Int,
        val letter: String? = null,
        val iconRes: Int = R.drawable.ic_car,
        val storeUrl: String? = null,
        val packages: List<String> = emptyList(),
        val intents: List<Intent> = emptyList()
    )

    private fun intent(action: String, data: Uri? = null) = Intent(action).apply { if (data != null) setData(data) }

    private const val PLAY = "https://play.google.com/store/apps/details?id="

    private fun slots(): List<Slot> = listOf(
        Slot("messages", R.drawable.app_whatup, "WhatUp", 0xFF2E7BD6.toInt(), letter = "M",
            storeUrl = "https://play.google.com/store/search?q=messages&c=apps",
            intents = listOf(
                intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
                intent(Intent.ACTION_SENDTO, Uri.parse("sms:")),
                intent(Intent.ACTION_VIEW, Uri.parse("sms:")))),
        Slot("carmode", R.drawable.app_scooter_bros, "ScooterBros", 0xFF1FA6A0.toInt(), iconRes = R.drawable.ic_car,
            storeUrl = PLAY + "com.google.android.apps.maps",
            packages = listOf("com.google.android.apps.maps")),
        Slot("uber", R.drawable.app_rydeme, "RydeMe", 0xFF1C1F2B.toInt(), letter = "U",
            storeUrl = PLAY + "com.ubercab", packages = listOf("com.ubercab")),
        Slot("contacts", R.drawable.app_phone, "Contacts", 0xFF2FA35C.toInt(), letter = "C",
            storeUrl = "https://play.google.com/store/search?q=contacts&c=apps",
            intents = listOf(
                intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI),
                intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI))),
        Slot("camera", R.drawable.app_camera, "Camera", 0xFF1C1F2B.toInt(), letter = "O",
            storeUrl = "https://play.google.com/store/search?q=camera&c=apps",
            intents = listOf(intent(MediaStore.ACTION_IMAGE_CAPTURE))),
        Slot("bucket", R.drawable.app_buckme, "BuckMe", 0xFFD6538A.toInt(), letter = "B"),
        Slot("health", R.drawable.app_fitness, "Fitness", 0xFF7A4FD0.toInt(), letter = "H",
            storeUrl = "https://play.google.com/store/search?q=google%20health&c=apps",
            packages = listOf(
                "com.google.android.apps.health", "com.google.android.apps.fitness",
                "com.fitbit.FitbitMobile", "com.google.android.apps.healthdata")),
        Slot("photos", R.drawable.app_gallery, "Gallery", 0xFF2BAFD0.toInt(), letter = "P",
            storeUrl = PLAY + "com.google.android.apps.photos",
            packages = listOf("com.google.android.apps.photos")),
        Slot("instagram", R.drawable.app_snapmatic, "Snapmatic", 0xFFD6538A.toInt(), letter = "I",
            storeUrl = PLAY + "com.instagram.android",
            packages = listOf("com.instagram.android")),
        Slot("news", R.drawable.app_news, "News", 0xFFD9443C.toInt(), letter = "N",
            storeUrl = PLAY + "com.google.android.apps.magazines",
            packages = listOf("com.google.android.apps.magazines")),
        Slot("weather", R.drawable.app_weather, "Weather", 0xFF2BAFD0.toInt(), letter = "W",
            storeUrl = PLAY + "com.google.android.apps.weather",
            packages = listOf("com.google.android.apps.weather")),
        Slot("zillow", R.drawable.app_vice_city_real_estate, "ViceCityRealEstate", 0xFF2B3A55.toInt(), letter = "Z",
            storeUrl = PLAY + "com.zillow.android.zillowmap",
            packages = listOf("com.zillow.android.zillowmap")),
        Slot("waink", R.drawable.app_waink, "WAiNK", 0xFF1FA6A0.toInt(), letter = "W"),
        Slot("settings", R.drawable.app_settings, "Settings", 0xFF2B3A55.toInt(), letter = "S",
            storeUrl = "https://play.google.com/store/search?q=settings&c=apps",
            packages = listOf("com.android.settings"),
            intents = listOf(intent("android.settings.SETTINGS")))
    )

    fun storeUrlFor(slotId: String): String? =
        slots().firstOrNull { it.id == slotId }?.storeUrl

    fun arrange(context: Context, apps: List<AppInfo>): List<AppInfo> {
        val pm = context.packageManager
        val byPackage = apps.groupBy { it.packageName }
        val prefs = context.getSharedPreferences("ifruity", Context.MODE_PRIVATE)
        val out = ArrayList<AppInfo>()

        for (slot in slots()) {
            var found: AppInfo? = null
            val assigned = prefs.getString("assign_" + slot.id, null)
            if (assigned != null) {
                found = apps.firstOrNull { "${it.packageName}|${it.activityName}" == assigned }
                    ?: byPackage[assigned.substringBefore("|")]?.firstOrNull()
            }
            if (found == null) {
                for (pkg in slot.packages) {
                    val app = byPackage[pkg]?.firstOrNull()
                    if (app != null) { found = app; break }
                }
                if (found == null) {
                    for (intent in slot.intents) {
                        val resolved = pm.resolveActivity(intent, 0) ?: continue
                        val pkg = resolved.activityInfo?.packageName ?: continue
                        val app = byPackage[pkg]?.firstOrNull() ?: continue
                        found = app
                        break
                    }
                }
            }
            if (found != null) {
                out.add(found.copy(label = slot.label, art = slot.art, color = slot.color,
                    key = "slot:${slot.id}", storeUrl = null, letter = null, slotId = slot.id))
            } else {
                val icon = if (slot.letter == null) context.getDrawable(slot.iconRes) else null
                out.add(AppInfo(slot.label, slot.packages.firstOrNull() ?: slot.id, "", icon,
                    "placeholder:${slot.id}", slot.color, slot.storeUrl, slot.letter, slot.art, slot.id))
            }
        }
        return out
    }
}
