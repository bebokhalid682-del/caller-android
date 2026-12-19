package com.mekky.caller

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import kotlin.concurrent.thread

class CallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        if (intent.getStringExtra(TelephonyManager.EXTRA_STATE) != TelephonyManager.EXTRA_STATE_RINGING) return
        // الإشعار الأول قد يأتي بلا رقم؛ نتجاهله ولا نرسل رقمًا وهميًا
        val number = Sender.normalize(intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)) ?: return
        val pending = goAsync()
        thread {
            try { Sender.request(context.applicationContext, "/api/caller-id/events", number) } finally { pending.finish() }
        }
    }
}
