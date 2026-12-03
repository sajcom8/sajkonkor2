package com.example.studystreak

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** دکمه‌ی «شرکت نکردم» توی نوتیف */
class ResultReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action != ACTION_NO) return
        val key = i.getStringExtra("key") ?: return
        Store.setResult(c, key, false, null)
        c.getSystemService(NotificationManager::class.java).cancel(3)
        StudyWidget.refresh(c)
    }

    companion object { const val ACTION_NO = "com.konkooryar.app.RESULT_NO" }
}
