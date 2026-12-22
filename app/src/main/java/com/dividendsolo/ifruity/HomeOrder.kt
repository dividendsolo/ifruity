package com.dividendsolo.ifruity

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.MediaStore

object HomeOrder {

    private data class Role(
        val id: String,
        val label: String,
        val color: Int,
        val iconRes: Int,
        val storeUrl: String? = null,
        val packages: List<String> = emptyList(),
        val intents: List<Intent> = emptyList()
    )

    private fun intent(action: String, data: Uri? = null) = Intent(action).apply { if (data != null) setData(data) }

    private fun roles(): List<Role> = listOf(
        Role("messaging", "Messages", 0xFF2FA35C.toInt(), R.drawable.ic_car,
            intents = listOf(
                intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
                intent(Intent.ACTION_SENDTO, Uri.parse("sms:")),
                intent(Intent.ACTION_VIEW, Uri.parse("sms:")))),
        Role("rideshare", "Ride Me", 0xFF2FA35C.toInt(), R.drawable.ic_car,
            storeUrl = "https://play.google.com/store/apps/details?id=com.ubercab",
            packages = listOf("com.ubercab", "com.lyft.android")),
        Role("phone", "Phone", 0xFFD9443C.toInt(), R.drawable.ic_car,
            intents = listOf(intent(Intent.ACTION_DIAL))),
        Role("contacts", "Contacts", 0xFFD9443C.toInt(), R.drawable.ic_car,
            intents = listOf(
                intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI),
                intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI))),
        Role("camera", "Camera", 0xFF2FA35C.toInt(), R.drawable.ic_car,
            intents = listOf(intent(MediaStore.ACTION_IMAGE_CAPTURE))),
        Role("gallery", "Gallery", 0xFF2E7BD6.toInt(), R.drawable.ic_car,
            intents = listOf(
                intent(Intent.ACTION_VIEW, Uri.parse("content://media/external/images/media")),
                intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI))),
        Role("browser", "Browser", 0xFF2E7BD6.toInt(), R.drawable.ic_car,
            intents = listOf(intent(Intent.ACTION_VIEW, Uri.parse("http://")))),
        Role("clock", "Clock", 0xFF7A4FD0.toInt(), R.drawable.ic_car,
            intents = listOf(intent(AlarmClock.ACTION_SHOW_ALARMS))),
        Role("settings", "Settings", 0xFF2B3A55.toInt(), R.drawable.ic_car,
            intents = listOf(intent("android.settings.SETTINGS")))
    )

    fun arrange(context: Context, apps: List<AppInfo>): List<AppInfo> {
        val pm = context.packageManager
        val byPackage = apps.groupBy { it.packageName }
        val picked = ArrayList<AppInfo>()
        val used = HashSet<String>()

        for (role in roles()) {
            var found: AppInfo? = null
            for (pkg in role.packages) {
                val app = byPackage[pkg]?.firstOrNull()
                if (app != null && used.add(app.key)) { found = app; break }
            }
            if (found == null) {
                for (intent in role.intents) {
                    val resolved = pm.resolveActivity(intent, 0) ?: continue
                    val pkg = resolved.activityInfo?.packageName ?: continue
                    val app = byPackage[pkg]?.firstOrNull() ?: continue
                    if (used.add(app.key)) { found = app; break }
                }
            }
            if (found != null) {
                picked.add(found)
            } else if (role.storeUrl != null) {
                val icon = context.getDrawable(role.iconRes)!!
                picked.add(AppInfo(role.label, role.packages.firstOrNull() ?: role.id, "",
                    icon, "placeholder:${role.id}", role.color, role.storeUrl))
            }
        }

        val rest = apps.filter { it.key !in used }.sortedBy { it.label.lowercase() }
        return picked + rest
    }
}
