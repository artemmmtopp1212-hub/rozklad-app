package com.rozklad.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class NotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!ThemeStore.isNotificationsEnabled(context)) return
        val id = intent.getIntExtra("notif_id", 1)
        val title = intent.getStringExtra("title") ?: return
        val body = intent.getStringExtra("body") ?: return
        NotificationHelper.show(context, id, title, body)
    }
}
