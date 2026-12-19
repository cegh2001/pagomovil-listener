package com.cegh.pagomovillistener

import android.app.Application
import android.util.Log
import com.cegh.pagomovillistener.data.repository.PaymentRepository

class PagoMovilApp : Application() {
    override fun onCreate() {
        super.onCreate()
        PaymentRepository(this).scheduleOutboxWorker()
        Log.i("PagoMovilApp", "Application initialized")
    }
}
