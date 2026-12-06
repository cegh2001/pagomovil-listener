package com.cegh.pagomovillistener.parser

import com.cegh.pagomovillistener.domain.model.BankType
import com.cegh.pagomovillistener.domain.parser.BancamigaPaymentParser
import com.cegh.pagomovillistener.domain.parser.BdvPaymentParser
import com.cegh.pagomovillistener.domain.parser.BfcPaymentParser
import com.cegh.pagomovillistener.domain.parser.CompositePaymentParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompositePaymentParserTest {

    private val parser = CompositePaymentParser(
        listOf(
            BdvPaymentParser { 1731450000000L },
            BfcPaymentParser { 1731450000000L },
            BancamigaPaymentParser { 1731450000000L }
        )
    )

    @Test
    fun parseBdvNotificationFromRealScreenshot() {
        val title = "PagomovilBDV recibido"
        val body = "Recibiste un PagomovilBDV por Bs.1,00 del 0412-9897838 Ref: 334023334023 en fecha 11-11-26 hora: 22:29."

        assertTrue(parser.canParse(title, body))
        val payment = parser.parse(title, body)

        assertNotNull(payment)
        assertEquals(BankType.BDV, payment?.bank)
        assertEquals(1.00, payment?.amountBs ?: 0.0, 0.001)
        assertEquals("1,00", payment?.rawAmount)
        assertEquals("0412-9897838", payment?.phoneNumber)
        assertEquals("0412", payment?.phonePrefix)
        assertEquals("7838", payment?.phoneLastDigits)
        assertEquals("334023334023", payment?.reference)
        assertEquals("11-11-26", payment?.date)
        assertEquals("22:29", payment?.time)
    }

    @Test
    fun parseBdvNotificationWithThousandsAmount() {
        val title = "PagomovilBDV recibido"
        val body = "Recibiste un PagomovilBDV por Bs. 1.550,50 del 0424-1112233 Ref: 987654321 en fecha 12-11-26 hora: 14:05."

        val payment = parser.parse(title, body)

        assertNotNull(payment)
        assertEquals(1550.50, payment?.amountBs ?: 0.0, 0.001)
        assertEquals("0424-1112233", payment?.phoneNumber)
        assertEquals("0424", payment?.phonePrefix)
        assertEquals("2233", payment?.phoneLastDigits)
        assertEquals("987654321", payment?.reference)
    }

    @Test
    fun parseBdvNamedSenderNotificationFromRealScreenshot() {
        val title = "PagomóvilBDV recibido"
        val body = "\"Recibiste un PagomovilBDV de ZELENIS BEATRIZ AGUILAR SANCHEZ por Bs.13.797,34 bajo el numero de operacion 008111758337\""

        assertTrue(parser.canParse(title, body))
        val payment = parser.parse(title, body)

        assertNotNull(payment)
        assertEquals(BankType.BDV, payment?.bank)
        assertEquals(13797.34, payment?.amountBs ?: 0.0, 0.001)
        assertEquals("13.797,34", payment?.rawAmount)
        assertEquals("", payment?.phoneNumber)
        assertNull(payment?.phonePrefix)
        assertNull(payment?.phoneLastDigits)
        assertEquals("008111758337", payment?.reference)
        assertNotNull(payment?.date)
        assertTrue(payment?.date?.isNotBlank() == true)
        assertNotNull(payment?.time)
        assertTrue(payment?.time?.isNotBlank() == true)
        assertEquals(1731450000000L, payment?.receivedAt)
    }

    @Test
    fun parseBdvNamedSenderNotificationWithAccents() {
        val title = "PagomóvilBDV recibido"
        val body = "Recibiste un PagomovilBDV de JUAN PEREZ por Bs. 250,00 bajo el número de operación 009988776655"

        assertTrue(parser.canParse(title, body))
        val payment = parser.parse(title, body)

        assertNotNull(payment)
        assertEquals(BankType.BDV, payment?.bank)
        assertEquals(250.00, payment?.amountBs ?: 0.0, 0.001)
        assertEquals("250,00", payment?.rawAmount)
        assertEquals("", payment?.phoneNumber)
        assertEquals("009988776655", payment?.reference)
    }

    @Test
    fun parseBdvTransferNotificationFromRealScreenshot() {
        val title = "Transferencia BDV recibida"
        val body = "\"Recibiste una transferencia BDV de EDUARDO RAFAEL DE MORGADO MARCANO por Bs.21.595,00 bajo el numero de operacion 059132130901\""

        assertTrue(parser.canParse(title, body))
        val payment = parser.parse(title, body)

        assertNotNull(payment)
        assertEquals(BankType.BDV, payment?.bank)
        assertEquals(21595.0, payment?.amountBs ?: 0.0, 0.001)
        assertEquals("21.595,00", payment?.rawAmount)
        assertEquals("", payment?.phoneNumber)
        assertNull(payment?.phonePrefix)
        assertNull(payment?.phoneLastDigits)
        assertEquals("059132130901", payment?.reference)
        assertNotNull(payment?.date)
        assertTrue(payment?.date?.isNotBlank() == true)
        assertNotNull(payment?.time)
        assertTrue(payment?.time?.isNotBlank() == true)
        assertEquals(1731450000000L, payment?.receivedAt)
    }

    @Test
    fun parseBfcNotificationFromRealScreenshot() {
        val title = "Pago recibido"
        val body = "Ha recibido un Pago por Bs. 35,00 del Celular 0414***9152 a traves del servicio TUBFC 11/11/2026"

        assertTrue(parser.canParse(title, body))
        val payment = parser.parse(title, body)

        assertNotNull(payment)
        assertEquals(BankType.BFC, payment?.bank)
        assertEquals(35.00, payment?.amountBs ?: 0.0, 0.001)
        assertEquals("35,00", payment?.rawAmount)
        assertEquals("0414***9152", payment?.phoneNumber)
        assertEquals("0414", payment?.phonePrefix)
        assertEquals("9152", payment?.phoneLastDigits)
        assertNull(payment?.reference)
        assertEquals("11/11/2026", payment?.date)
    }

    @Test
    fun parseBfcOtherBanksTransferFromRealScreenshot() {
        val title = "Transferencia recibida Otros Bancos"
        val body = "Has recibido una Transferencia Otros Bancos de Bs. 20.000,00 a tu cuenta 0151*********20 el dia 21/11/2026. La referencia del pago es 57677639"

        assertTrue(parser.canParse(title, body))
        val payment = parser.parse(title, body)

        assertNotNull(payment)
        assertEquals(BankType.BFC, payment?.bank)
        assertEquals(20000.0, payment?.amountBs ?: 0.0, 0.001)
        assertEquals("20.000,00", payment?.rawAmount)
        assertEquals("", payment?.phoneNumber)
        assertNull(payment?.phonePrefix)
        assertNull(payment?.phoneLastDigits)
        assertEquals("57677639", payment?.reference)
        assertEquals("21/11/2026", payment?.date)
        assertNotNull(payment?.time)
        assertTrue(payment?.time?.isNotBlank() == true)
        assertEquals(1731450000000L, payment?.receivedAt)
    }

    @Test
    fun parseBfcSameBankTransferWithAccent() {
        val title = "Transferencia recibida"
        val body = "Has recibido una Transferencia de Bs. 500,50 a tu cuenta 0151*********20 el día 21/11/2026. La referencia del pago es 99887766"

        assertTrue(parser.canParse(title, body))
        val payment = parser.parse(title, body)

        assertNotNull(payment)
        assertEquals(BankType.BFC, payment?.bank)
        assertEquals(500.50, payment?.amountBs ?: 0.0, 0.001)
        assertEquals("500,50", payment?.rawAmount)
        assertEquals("", payment?.phoneNumber)
        assertEquals("99887766", payment?.reference)
        assertEquals("21/11/2026", payment?.date)
    }

    @Test
    fun parseBancamigaNotificationFromRealScreenshot() {
        val title = "Bancamiga Suite"
        val body = "Has recibido un Pago Móvil desde el 04129897838 por Bs. 100,00."

        assertTrue(parser.canParse(title, body))
        val payment = parser.parse(title, body)

        assertNotNull(payment)
        assertEquals(BankType.BANCAMIGA, payment?.bank)
        assertEquals(100.00, payment?.amountBs ?: 0.0, 0.001)
        assertEquals("100,00", payment?.rawAmount)
        assertEquals("04129897838", payment?.phoneNumber)
        assertEquals("0412", payment?.phonePrefix)
        assertEquals("7838", payment?.phoneLastDigits)
        assertNull(payment?.reference)
        assertNotNull(payment?.date)
        assertTrue(payment?.date?.isNotBlank() == true)
        assertNotNull(payment?.time)
        assertEquals(1731450000000L, payment?.receivedAt)
    }

    @Test
    fun parseUnrelatedNotificationShouldReturnNull() {
        val title = "Dana Mi Princesa"
        val body = "Ya"

        val canParse = parser.canParse(title, body)
        val payment = parser.parse(title, body)

        assertEquals(false, canParse)
        assertNull(payment)
    }
}
