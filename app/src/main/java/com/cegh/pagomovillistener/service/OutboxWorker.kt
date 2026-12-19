package com.cegh.pagomovillistener.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.cegh.pagomovillistener.data.repository.PaymentRepository
import kotlinx.coroutines.CancellationException

class OutboxWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    private val repository = PaymentRepository(appContext)

    override suspend fun doWork(): Result {
        return try {
            val success = repository.syncPendingPayments()
            if (success) {
                Result.success()
            } else {
                Result.retry()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
