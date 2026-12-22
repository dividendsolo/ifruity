package com.dividendsolo.ifruity

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.MediaStore

object HomeOrder {
    private fun intent(action: String, data: Uri? = null) = Intent(action).apply { if (data != null) setData(data) }

    private fun roleIntents(): List<List<Intent>> = listOf(
        listOf(
            intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
            intent(Intent.ACTION_SENDTO, Uri.parse("sms:")),
            intent(Intent.ACTION_VIEW, Uri.parse("sms:"))
        ),
        listOf(intent(Intent.ACTION_DIAL)),
        listOf(
            intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI),
            intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI)
        ),
        listOf(intent(MediaStore.ACTION_IMAGE_CAPTURE)),
        listOf(
            intent(Intent.ACTION_VIEW, Uri.parse("content://media/external/images/media")),
            intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        ),
        listOf(intent(Intent.ACTION_VIEW, Uri.parse("http://"))),
        listOf(intent(AlarmClock.ACTION_SHOW_ALARMS)),
        listOf(intent("android.settings.SETTINGS"))
    )

    fun arrange(context: Context, apps: List<AppInfo>): List<AppInfo> {
        val pm = context.packageManager
        val byPackage = apps.groupBy { it.packageName }
        val picked = ArrayList<AppInfo>()
        val used = HashSet<String>()

        for (roleOptions in roleIntents()) {
            var found: AppInfo? = null
            for (intent in roleOptions) {
                val resolved = pm.resolveActivity(intent, 0) ?: continue
                val pkg = resolved.activityInfo?.packageName ?: continue
                val app = byPackage[pkg]?.firstOrNull() ?: continue
                if (used.add(app.key)) { found = app; break }
            }
            if (found != null) picked.add(found)
        }

        val rest = apps.filter { it.key !in used }.sortedBy { it.label.lowercase() }
        return picked + rest
    }
}
