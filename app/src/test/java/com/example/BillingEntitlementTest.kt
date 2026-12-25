package com.example

import com.example.billing.BennuBillingProducts.ENTERPRISE_LIFETIME
import com.example.billing.BennuBillingProducts.PRO_MONTHLY
import com.example.billing.PurchaseRecord
import com.example.billing.activePlanOf
import com.example.billing.combinePurchaseQueries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BillingEntitlementTest {
    private val monthly = PurchaseRecord(listOf(PRO_MONTHLY), isPurchased = true)
    private val lifetime = PurchaseRecord(listOf(ENTERPRISE_LIFETIME), isPurchased = true)

    @Test
    fun `a failed Play query leaves ownership unknown instead of empty`() {
        assertNull(combinePurchaseQueries(null, emptyList<PurchaseRecord>()))
        assertNull(combinePurchaseQueries(emptyList<PurchaseRecord>(), null))
        assertNull(combinePurchaseQueries(listOf(monthly), null))
    }

    @Test
    fun `two successful empty queries mean nothing is owned`() {
        val owned = combinePurchaseQueries(emptyList<PurchaseRecord>(), emptyList())
        assertEquals(emptyList<PurchaseRecord>(), owned)
        assertNull(activePlanOf(owned!!))
    }

    @Test
    fun `pending purchases do not unlock Pro`() {
        assertNull(activePlanOf(listOf(monthly.copy(isPurchased = false))))
    }

    @Test
    fun `lifetime license wins over a subscription`() {
        assertEquals(PRO_MONTHLY, activePlanOf(listOf(monthly)))
        assertEquals(ENTERPRISE_LIFETIME, activePlanOf(listOf(monthly, lifetime)))
    }
}
