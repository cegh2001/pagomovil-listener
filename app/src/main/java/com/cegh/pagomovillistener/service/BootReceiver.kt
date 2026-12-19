package com.cegh.pagomovillistener.service

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.service.notification.NotificationListenerService
import com.cegh.pagomovillistener.data.repository.PaymentRepository

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return

        PaymentRepository(context.applicationContext).scheduleOutboxWorker()
        NotificationListenerService.requestRebind(
            ComponentName(context, PaymentNotificationListenerService::class.java)
        )
    }
}
