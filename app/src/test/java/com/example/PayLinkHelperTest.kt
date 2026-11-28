package com.example

import com.example.data.util.PayLinkHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PayLinkHelperTest {

    @Test
    fun `accepts valid https payment links and trims whitespace`() {
        assertEquals(
            "https://paypal.me/sunnywalks",
            PayLinkHelper.normalizePayLink("  https://paypal.me/sunnywalks  ")
        )
        assertEquals(
            "https://buy.stripe.com/test_abc123",
            PayLinkHelper.normalizePayLink("https://buy.stripe.com/test_abc123")
        )
        assertTrue(PayLinkHelper.isValidPayLink("https://venmo.com/u/maya-pups"))
    }

    @Test
    fun `rejects non-https schemes, private hosts, and malformed URLs`() {
        assertNull(PayLinkHelper.normalizePayLink("http://paypal.me/sunnywalks"))
        assertNull(PayLinkHelper.normalizePayLink("javascript:alert(1)"))
        assertNull(PayLinkHelper.normalizePayLink("data:text/html,<script>"))
        assertNull(PayLinkHelper.normalizePayLink("https://localhost/pay"))
        assertNull(PayLinkHelper.normalizePayLink("https://127.0.0.1/pay"))
        assertNull(PayLinkHelper.normalizePayLink("https://192.168.1.10/pay"))
        assertNull(PayLinkHelper.normalizePayLink("https://user:pass@paypal.me/sunny"))
        assertFalse(PayLinkHelper.isValidPayLink("not a link"))
        assertFalse(PayLinkHelper.isValidPayLink(""))
    }

    @Test
    fun `detects common payment providers`() {
        assertEquals("Stripe", PayLinkHelper.detectProviderLabel("https://buy.stripe.com/abc"))
        assertEquals("PayPal", PayLinkHelper.detectProviderLabel("https://paypal.me/sunny"))
        assertEquals("Venmo", PayLinkHelper.detectProviderLabel("https://venmo.com/u/sunny"))
        assertEquals("Cash App", PayLinkHelper.detectProviderLabel("https://cash.app/\$sunny"))
        assertEquals("Payment Link", PayLinkHelper.detectProviderLabel("https://example.org/tips"))
    }
}
