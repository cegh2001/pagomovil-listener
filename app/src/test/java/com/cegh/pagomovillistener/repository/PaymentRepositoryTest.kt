package com.cegh.pagomovillistener.repository

import com.cegh.pagomovillistener.data.local.PaymentDao
import com.cegh.pagomovillistener.data.local.PaymentEntity
import com.cegh.pagomovillistener.data.remote.PaymentApi
import com.cegh.pagomovillistener.data.repository.OutboxScheduler
import com.cegh.pagomovillistener.data.repository.PaymentRepository
import com.cegh.pagomovillistener.data.settings.PaymentSettings
import com.cegh.pagomovillistener.domain.model.BankType
import com.cegh.pagomovillistener.domain.model.PaymentNotification
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class PaymentRepositoryTest {

    @Test
    fun saveAndProcessPersistsBeforeSchedulingWithoutPostingInline() = runBlocking {
        val dao = FakePaymentDao()
        val api = FakePaymentApi()
        val scheduler = FakeOutboxScheduler()
        val repository = repository(dao, api, scheduler)

        val id = repository.saveAndProcess(payment())

        assertEquals(1L, id)
        assertEquals(1, dao.insertCalls)
        assertEquals(1, scheduler.scheduleCalls)
        assertEquals(0, api.postCalls)
        assertEquals("PENDING", dao.payment(id)?.syncStatus)
    }

    @Test
    fun saveAndProcessDeduplicatesAndReschedulesPendingPayment() = runBlocking {
        val dao = FakePaymentDao().apply {
            insert(existingPendingPayment())
        }
        val scheduler = FakeOutboxScheduler()
        val repository = repository(dao, FakePaymentApi(), scheduler)

        val id = repository.saveAndProcess(payment())

        assertEquals(1L, id)
        assertEquals(1, dao.insertCalls)
        assertEquals(1, scheduler.scheduleCalls)
    }

    @Test
    fun syncPendingPaymentsKeepsFailedPaymentRetryable() = runBlocking {
        val dao = FakePaymentDao().apply {
            insert(existingPendingPayment())
        }
        val repository = repository(
            dao,
            FakePaymentApi(Result.failure(IllegalStateException("offline"))),
            FakeOutboxScheduler()
        )

        val succeeded = repository.syncPendingPayments()

        assertEquals(false, succeeded)
        assertEquals("FAILED", dao.payment(1L)?.syncStatus)
        assertEquals("offline", dao.payment(1L)?.lastSyncError)
        assertEquals(1, dao.payment(1L)?.syncAttempts)
    }

    private fun repository(
        dao: FakePaymentDao,
        api: FakePaymentApi,
        scheduler: FakeOutboxScheduler
    ) = PaymentRepository(
        paymentDao = dao,
        apiClient = api,
        preferences = FakePaymentSettings(),
        outboxScheduler = scheduler
    )

    private fun payment() = PaymentNotification(
        bank = BankType.BDV,
        amountBs = 10.0,
        rawAmount = "10,00",
        phoneNumber = "04129897838",
        phonePrefix = "0412",
        phoneLastDigits = "7838",
        reference = "1234567890",
        date = "19-12-26",
        time = "15:00",
        rawTitle = "PagomovilBDV recibido",
        rawBody = "payment body",
        receivedAt = 1L
    )

    private fun existingPendingPayment() = PaymentEntity.fromDomain(payment())
}

private class FakePaymentSettings : PaymentSettings {
    override val webhookUrl = "https://example.test/payments"
    override val webhookSecret = "secret"
}

private class FakeOutboxScheduler : OutboxScheduler {
    var scheduleCalls = 0

    override fun schedule() {
        scheduleCalls++
    }
}

private class FakePaymentApi(
    private val result: Result<Unit> = Result.success(Unit)
) : PaymentApi {
    var postCalls = 0

    override suspend fun postPayment(
        targetUrl: String,
        secretToken: String?,
        payment: PaymentNotification
    ): Result<Unit> {
        postCalls++
        return result
    }
}

private class FakePaymentDao : PaymentDao {
    private val payments = linkedMapOf<Long, PaymentEntity>()
    private val paymentsFlow = MutableStateFlow<List<PaymentEntity>>(emptyList())

    var insertCalls = 0

    override suspend fun insert(payment: PaymentEntity): Long {
        insertCalls++
        val id = if (payment.id == 0L) (payments.keys.maxOrNull() ?: 0L) + 1 else payment.id
        payments[id] = payment.copy(id = id)
        emitPayments()
        return id
    }

    override suspend fun update(payment: PaymentEntity) {
        payments[payment.id] = payment
        emitPayments()
    }

    override suspend fun getById(id: Long) = payments[id]

    override suspend fun findByReference(reference: String) =
        payments.values.firstOrNull { it.reference == reference }

    override suspend fun findByRawBody(rawBody: String) =
        payments.values.firstOrNull { it.rawBody == rawBody }

    override suspend fun getPendingPayments() =
        payments.values.filter { it.syncStatus == "PENDING" || it.syncStatus == "FAILED" }

    override fun getAllPaymentsFlow(): Flow<List<PaymentEntity>> = paymentsFlow

    override suspend fun markAsSynced(id: Long) {
        payments[id]?.let {
            payments[id] = it.copy(syncStatus = "SYNCED", lastSyncError = null)
            emitPayments()
        }
    }

    override suspend fun markAsFailed(id: Long, error: String) {
        payments[id]?.let {
            payments[id] = it.copy(
                syncStatus = "FAILED",
                syncAttempts = it.syncAttempts + 1,
                lastSyncError = error
            )
            emitPayments()
        }
    }

    override suspend fun deleteSyncedOlderThan(thresholdEpochMillis: Long): Int {
        val ids = payments.values
            .filter { it.syncStatus == "SYNCED" && it.receivedAt < thresholdEpochMillis }
            .map { it.id }
        ids.forEach(payments::remove)
        emitPayments()
        return ids.size
    }

    fun payment(id: Long) = payments[id]

    private fun emitPayments() {
        paymentsFlow.value = payments.values.toList()
    }
}
