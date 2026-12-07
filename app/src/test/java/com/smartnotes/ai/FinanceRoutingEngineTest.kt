package com.smartnotes.ai

import com.smartnotes.ai.data.local.BankRoutingRuleEntity
import com.smartnotes.ai.data.local.TransactionEntity
import com.smartnotes.ai.domain.FinanceRoutingEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FinanceRoutingEngineTest {

    private val defaultRules = listOf(
        BankRoutingRuleEntity("r1", "icici", "ICICI Bank", "Personal Expense", true, "Shopping"),
        BankRoutingRuleEntity("r2", "kotak", "Kotak Mahindra Bank", "Flat Expense", true, "Miscellaneous")
    )

    @Test
    fun kotakOverGooglePayRoutesToFlatExpenseWithCategoryPrompt() {
        val parsed = FinanceRoutingEngine.parseNotification(
            rawText = "Rs. 500 debited from Kotak Bank A/c XX4821 via Google Pay to Swiggy Kitchen UTR 5019283746",
            rules = defaultRules,
            today = LocalDate.of(2026, 12, 5)
        )
        assertEquals(500.0, parsed.amount!!, 0.01)
        assertEquals("Flat Expense", parsed.ledger)
        assertEquals("Google Pay", parsed.paymentApp)
        assertTrue(parsed.requiresCategoryPrompt)
    }

    @Test
    fun billingMonthAttributesDecPaidBillStrictlyToNovember() {
        val decPaidNovBill = TransactionEntity(
            id = "t1",
            amount = 2180.0,
            bankAccount = "Kotak Mahindra Bank",
            paymentApp = "PhonePe",
            merchant = "BESCOM Electricity",
            paidDateIso = "2026-12-03",
            billingMonth = "2026-11",
            ledger = "Flat Expense",
            category = "Electricity",
            pendingCategorySelection = false,
            detectedAtEpochMs = 0L
        )
        val decRent = TransactionEntity(
            id = "t2",
            amount = 18500.0,
            bankAccount = "Kotak Mahindra Bank",
            paymentApp = "Google Pay",
            merchant = "Apartment Rent",
            paidDateIso = "2026-12-02",
            billingMonth = "2026-12",
            ledger = "Flat Expense",
            category = "Rent",
            pendingCategorySelection = false,
            detectedAtEpochMs = 0L
        )

        val groups = FinanceRoutingEngine.computeMonthlyExpenditures(listOf(decPaidNovBill, decRent))
        assertEquals(2, groups.size)
        assertEquals("2026-12", groups[0].monthKey)
        assertEquals(18500.0, groups[0].grandTotal, 0.01)
        assertEquals("2026-11", groups[1].monthKey)
        assertEquals(2180.0, groups[1].grandTotal, 0.01)
    }

    @Test
    fun debitDetectionTriggersOnDebitsAndIgnoresCredits() {
        assertTrue(FinanceRoutingEngine.isDebitTransaction("Rs. 500 debited from Kotak Bank A/c XX4821 via Google Pay to Swiggy"))
        assertTrue(FinanceRoutingEngine.isDebitTransaction("Sent Rs.1,200.00 from ICICI Bank A/c XX1234 to Amazon"))
        assertTrue(FinanceRoutingEngine.isDebitTransaction("Your A/c XX4821 is debited for Rs 500.00 and credited to merchant@okaxis"))
        assertTrue(FinanceRoutingEngine.isDebitTransaction("ICICI Bank Acct XX123 debited for Rs 500.00 on 05-Dec-26; SWIGGY credited. UPI:612345678901."))
        assertFalse(FinanceRoutingEngine.isDebitTransaction("ICICI Bank Acct XX123 credited for Rs 5000.00 on 05-Dec-26; RAHUL SHARMA debited. UPI:612345678901."))
        assertFalse(FinanceRoutingEngine.isDebitTransaction("Your ICICI Bank A/c XX1234 is credited with Rs. 5000.00 against payment of invoice"))
        assertFalse(FinanceRoutingEngine.isDebitTransaction("Rahul paid you ₹500 on Google Pay"))
        assertFalse(FinanceRoutingEngine.isDebitTransaction("You received ₹250.00 from Priya"))
        assertFalse(FinanceRoutingEngine.isDebitTransaction("Refund of Rs. 399 credited to your Kotak Bank account"))
    }

    @Test
    fun iciciDebitRoutesToPersonalExpenseWithCategoryPromptAndMerchant() {
        val parsed = FinanceRoutingEngine.parseNotification(
            rawText = "ICICI Bank Acct XX123 debited for Rs 500.00 on 05-Dec-26; SWIGGY credited. UPI:612345678901.",
            rules = defaultRules,
            today = LocalDate.of(2026, 12, 5)
        )
        assertEquals(500.0, parsed.amount!!, 0.01)
        assertEquals("Personal Expense", parsed.ledger)
        assertEquals("ICICI Bank", parsed.bankAccount)
        assertEquals("SWIGGY", parsed.merchant)
        assertTrue(parsed.requiresCategoryPrompt)
        assertTrue(parsed.matchedRule)
    }

    @Test
    fun unattributedPhonePeNotificationDoesNotMatchAnyBankRule() {
        val phonePeGeneric = FinanceRoutingEngine.parseNotification(
            rawText = "Paid ₹500 to Swiggy via PhonePe",
            rules = defaultRules,
            today = LocalDate.of(2026, 12, 7)
        )
        assertFalse(phonePeGeneric.matchedRule)
    }

    @Test
    fun payeeUpiHandleNeverOverridesSourceBankInEitherDirection() {
        val kotakToIciciHandle = FinanceRoutingEngine.parseNotification(
            rawText = "Rs. 500 debited from Kotak Bank A/c XX4821 via PhonePe to shop@okicici",
            rules = defaultRules,
            today = LocalDate.of(2026, 12, 7)
        )
        assertTrue(kotakToIciciHandle.matchedRule)
        assertEquals("Flat Expense", kotakToIciciHandle.ledger)
        assertEquals("Kotak Mahindra Bank", kotakToIciciHandle.bankAccount)

        val iciciToKotakHandle = FinanceRoutingEngine.parseNotification(
            rawText = "Rs. 500 debited from ICICI Bank A/c XX1234 via PhonePe to flatowner@kotak",
            rules = defaultRules,
            today = LocalDate.of(2026, 12, 7)
        )
        assertTrue(iciciToKotakHandle.matchedRule)
        assertEquals("Personal Expense", iciciToKotakHandle.ledger)
        assertEquals("ICICI Bank", iciciToKotakHandle.bankAccount)
    }

    @Test
    fun duplicateBankAndPhonePeAlertsWithinWindowAreDeduplicated() {
        val now = 1_796_600_000_000L
        val existing = listOf(
            TransactionEntity(
                id = "t1",
                amount = 500.0,
                bankAccount = "Kotak Mahindra Bank",
                paymentApp = "PhonePe",
                merchant = "Swiggy",
                paidDateIso = "2026-12-07",
                billingMonth = "2026-12",
                ledger = "Flat Expense",
                category = "Pending",
                pendingCategorySelection = true,
                detectedAtEpochMs = now - 15_000L,
                transactionRef = null
            )
        )

        val dupSameAmountSameLedger = FinanceRoutingEngine.findDuplicateRecentTransaction(
            amount = 500.0,
            ledger = "Flat Expense",
            transactionRef = "5019283746",
            recentTransactions = existing,
            nowEpochMs = now
        )
        assertNotNull(dupSameAmountSameLedger)

        val differentLedgerSameAmount = FinanceRoutingEngine.findDuplicateRecentTransaction(
            amount = 500.0,
            ledger = "Personal Expense",
            transactionRef = "9999888877",
            recentTransactions = existing,
            nowEpochMs = now
        )
        assertNull(differentLedgerSameAmount)
    }
}
