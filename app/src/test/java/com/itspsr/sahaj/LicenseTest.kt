package com.itspsr.sahaj

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** License decision logic — pure, no network (fake API bodies). */
class LicenseTest {

    @Test fun proNeedsKeyAndInstance() {
        assertTrue(LicenseLogic.isProState("KEY-1234", "inst_1"))
        assertFalse(LicenseLogic.isProState(null, "inst_1"))
        assertFalse(LicenseLogic.isProState("KEY-1234", null))
        assertFalse(LicenseLogic.isProState("", ""))
        assertFalse(LicenseLogic.isProState("  ", "inst_1"))
    }

    @Test fun activateSuccessWithOurBusiness() {
        val body = """{"customer":{"id":"customer"},"product":{"product_id":"${LicenseLogic.PRODUCT_ID}"},"id":"lki_abc","business_id":"${LicenseLogic.BUSINESS_ID}","license_key_id":"lk_1"}"""
        val out = LicenseLogic.parseActivate(200, body)
        assertTrue(out is LicenseLogic.ActivateOutcome.Success)
        assertEquals("lki_abc",
            (out as LicenseLogic.ActivateOutcome.Success).instanceId)
    }

    @Test fun missingAndUnrelatedProductsDoNotActivate() {
        for (product in listOf("{}", """{"product_id":"unrelated"}""")) {
            val body = """{"id":"lki_2","business_id":"${LicenseLogic.BUSINESS_ID}","product":$product}"""
            assertTrue(LicenseLogic.parseActivate(201,body) is LicenseLogic.ActivateOutcome.WrongBusiness)
        }
        assertEquals(LicenseLogic.ValidateOutcome.UNKNOWN,
            LicenseLogic.parseValidate(200,"""{"customer":{"valid":true}}"""))
    }

    @Test fun activateRejectsOtherBusiness() {
        val body = """{"id":"lki_xyz","business_id":"bus_someone_else"}"""
        val out = LicenseLogic.parseActivate(200, body)
        assertTrue(out is LicenseLogic.ActivateOutcome.WrongBusiness)
        assertEquals("lki_xyz",
            (out as LicenseLogic.ActivateOutcome.WrongBusiness).instanceId)
    }

    @Test fun activateInvalidOrLimit() {
        assertEquals(LicenseLogic.ActivateOutcome.InvalidOrLimit,
            LicenseLogic.parseActivate(404, """{"error":"not found"}"""))
        assertEquals(LicenseLogic.ActivateOutcome.InvalidOrLimit,
            LicenseLogic.parseActivate(400, """{"error":"limit reached"}"""))
        assertEquals(LicenseLogic.ActivateOutcome.InvalidOrLimit,
            LicenseLogic.parseActivate(200, """{}"""))
    }

    @Test fun activateServerError() {
        assertEquals(LicenseLogic.ActivateOutcome.ServerError,
            LicenseLogic.parseActivate(500, "oops"))
        assertEquals(LicenseLogic.ActivateOutcome.ServerError,
            LicenseLogic.parseActivate(503, ""))
    }

    @Test fun validateDecisions() {
        assertEquals(LicenseLogic.ValidateOutcome.VALID,
            LicenseLogic.parseValidate(200, """{"valid":true}"""))
        assertEquals(LicenseLogic.ValidateOutcome.INVALID,
            LicenseLogic.parseValidate(200, """{"valid": false}"""))
        // Ambiguous/offline-ish answers keep Pro.
        assertEquals(LicenseLogic.ValidateOutcome.UNKNOWN,
            LicenseLogic.parseValidate(500, """{"valid":false}"""))
        assertEquals(LicenseLogic.ValidateOutcome.UNKNOWN,
            LicenseLogic.parseValidate(200, """{}"""))
        assertEquals(LicenseLogic.ValidateOutcome.UNKNOWN,
            LicenseLogic.parseValidate(404, ""))
    }

    @Test fun revalidateAtMostDaily() {
        val day = LicenseLogic.REVALIDATE_AFTER_MS
        assertFalse(LicenseLogic.shouldRevalidate(1_000_000L, 1_000_000L + day - 1))
        assertTrue(LicenseLogic.shouldRevalidate(1_000_000L, 1_000_000L + day))
        assertTrue(LicenseLogic.shouldRevalidate(0L, day))
    }

    @Test fun keyNormaliseAndMask() {
        assertEquals("ABCD-1234", LicenseLogic.normalizeKey("  ABCD-1234 "))
        assertEquals("••••1234", LicenseLogic.maskKey("ABCD-1234"))
        assertEquals("••••", LicenseLogic.maskKey("AB"))
    }

    @Test fun checkoutUrlAndPrice() {
        assertEquals("https://checkout.dodopayments.com/buy/pdt_0NvDmmw6aqJfzewKWClSp?quantity=1", LicenseLogic.CHECKOUT_URL)
        assertEquals("₹499", LicenseLogic.PRICE_LABEL)
    }
}
