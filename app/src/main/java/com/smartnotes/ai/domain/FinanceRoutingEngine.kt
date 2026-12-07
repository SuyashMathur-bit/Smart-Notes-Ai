package com.smartnotes.ai.domain

import com.smartnotes.ai.data.local.BankRoutingRuleEntity
import com.smartnotes.ai.data.local.TransactionEntity
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

data class RoutingDecision(
    val ledger: String,
    val matchedBankName: String,
    val requiresCategoryPrompt: Boolean,
    val defaultCategory: String,
    val matchedRule: Boolean = false
)

data class ParsedBankNotification(
    val amount: Double?,
    val bankAccount: String,
    val paymentApp: String,
    val merchant: String,
    val paidDateIso: String,
    val billingMonth: String,
    val transactionRef: String?,
    val ledger: String,
    val requiresCategoryPrompt: Boolean,
    val defaultCategory: String,
    val matchedRule: Boolean = false
)

data class CategoryBreakdownRow(
    val category: String,
    val total: Double,
    val count: Int,
    val sharePercent: Double
)

data class MonthExpenditureGroup(
    val monthKey: String,
    val label: String,
    val personalTotal: Double,
    val flatTotal: Double,
    val grandTotal: Double,
    val transactions: List<TransactionEntity>
)

object FinanceRoutingEngine {
    private val amountRegex = Regex("""(?i)(?:rs\.?|inr|₹)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""")
    private val merchantRegex = Regex("""(?i)(?:paid\s+to|sent\s+to|transferred\s+to|to|at)\s+([A-Za-z0-9 &'.-]{2,40}?)(?:\s+(?:utr|ref|on|via|from)|$)""")
    private val iciciCreditedMerchantRegex = Regex("""(?i);\s*([A-Za-z0-9 &'.-]{2,40}?)\s+credited\b""")
    private val refRegex = Regex("""(?i)(?:utr|ref(?:erence)?|txn|upi)[:\s#-]*([A-Za-z0-9]{6,24})""")
    private val ownAccountCreditRegex = Regex(
        """(?i)(?:\b(?:a/c|acct|account)\b[^.;\n]{0,30}\bcredited\b|\bcredited\s+(?:to|in)\s+(?:your|a/c|acct|account)\b|\bcredited\s+(?:with|for|by)\b|\b(?:is|has\s+been)\s+credited\b)"""
    )
    private val incomingCreditPhraseRegex = Regex(
        """(?i)\b(paid\s+you|paid\s+to\s+you|sent\s+you|sent\s+to\s+you|received|money\s+added|added\s+to\s+your|refund|cashback|deposited|salary\s+credited|reversed|reversal|you\s+got)\b"""
    )
    private val strongDebitRegex = Regex(
        """(?i)\b(debited|deducted|spent|withdrawn|purchase|payment\s+of|you\s+paid|paid\s+to)\b"""
    )
    private val debitAmountVerbRegex = Regex("""(?i)\b(sent|paid|transferred)\s+(?:rs\.?|inr|₹)""")
    private val genericCreditRegex = Regex("""(?i)\bcredited\b""")

    /**
     * Returns true only for outgoing (debit) money alerts and ignores incoming credits/refunds.
     * Handles real Indian bank formats where a debit alert says "Acct XX123 debited ...; MERCHANT credited"
     * as well as credit alerts that say "Acct XX123 credited ...; SENDER debited".
     */
    fun isDebitTransaction(rawText: String): Boolean {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return false
        val lower = trimmed.lowercase(Locale.ROOT)

        // 1. Reject explicit incoming-credit / refund / received phrases immediately.
        if (incomingCreditPhraseRegex.containsMatchIn(lower)) return false
        if (ownAccountCreditRegex.containsMatchIn(lower)) return false

        val debitIdx = lower.indexOf("debited")
        val creditIdx = lower.indexOf("credited")
        if (creditIdx >= 0 && debitIdx >= 0 && creditIdx < debitIdx) {
            // e.g. "credited ...; sender debited" -> user's account was credited.
            return false
        }

        val hasStrongDebit = strongDebitRegex.containsMatchIn(lower) || debitAmountVerbRegex.containsMatchIn(lower)
        if (hasStrongDebit) return true

        if (genericCreditRegex.containsMatchIn(lower)) return false
        return Regex("""(?i)\bpaid\b""").containsMatchIn(lower)
    }

    fun resolveBankRouting(
        rawTextOrBank: String,
        rules: List<BankRoutingRuleEntity>
    ): RoutingDecision {
        // Strip UPI VPA handles (e.g. @okicici, @kotak) so payee handles never override the debited bank.
        val sanitized = rawTextOrBank
            .lowercase(Locale.ROOT)
            .replace(Regex("@[a-z0-9._-]+"), " ")

        val bestMatch = rules
            .mapNotNull { rule ->
                val keyword = rule.bankKeyword.trim().lowercase(Locale.ROOT)
                if (keyword.isEmpty()) return@mapNotNull null
                val wordMatch = Regex("""\b${Regex.escape(keyword)}\b""").find(sanitized)
                val index = wordMatch?.range?.first
                    ?: if (keyword.length >= 4) sanitized.indexOf(keyword) else -1
                if (index >= 0) index to rule else null
            }
            .minByOrNull { it.first }
            ?.second

        if (bestMatch != null) {
            return RoutingDecision(
                ledger = bestMatch.targetLedger,
                matchedBankName = bestMatch.displayBankName,
                requiresCategoryPrompt = bestMatch.requiresCategoryPrompt,
                defaultCategory = bestMatch.defaultCategory,
                matchedRule = true
            )
        }
        return RoutingDecision(
            ledger = "Personal Expense",
            matchedBankName = "Primary Bank",
            requiresCategoryPrompt = false,
            defaultCategory = "Shopping",
            matchedRule = false
        )
    }

    fun findDuplicateRecentTransaction(
        amount: Double,
        ledger: String,
        transactionRef: String?,
        recentTransactions: List<TransactionEntity>,
        nowEpochMs: Long,
        windowMs: Long = 120_000L
    ): TransactionEntity? {
        if (!transactionRef.isNullOrBlank()) {
            recentTransactions.firstOrNull {
                it.transactionRef.equals(transactionRef, ignoreCase = true)
            }?.let { return it }
        }
        return recentTransactions.firstOrNull { existing ->
            existing.ledger == ledger &&
                kotlin.math.abs(existing.amount - amount) < 0.01 &&
                kotlin.math.abs(nowEpochMs - existing.detectedAtEpochMs) <= windowMs
        }
    }

    fun parseNotification(
        rawText: String,
        rules: List<BankRoutingRuleEntity>,
        today: LocalDate = LocalDate.now()
    ): ParsedBankNotification {
        val parsedAmount = amountRegex.find(rawText)?.groupValues?.getOrNull(1)
            ?.replace(",", "")?.toDoubleOrNull()
        val lower = rawText.lowercase(Locale.ROOT)

        val paymentApp = when {
            lower.contains("google pay") || lower.contains("gpay") -> "Google Pay"
            lower.contains("phonepe") -> "PhonePe"
            lower.contains("paytm") -> "Paytm"
            lower.contains("card") -> "Bank Card"
            else -> "UPI Direct"
        }

        val merchant = merchantRegex.find(rawText)?.groupValues?.getOrNull(1)?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: iciciCreditedMerchantRegex.find(rawText)?.groupValues?.getOrNull(1)?.trim()
                ?.takeIf { it.isNotEmpty() }
            ?: "Detected Payment"
        val ref = refRegex.find(rawText)?.groupValues?.getOrNull(1)?.trim()
        val routing = resolveBankRouting(rawText, rules)
        val paidIso = today.toString()

        return ParsedBankNotification(
            amount = parsedAmount,
            bankAccount = routing.matchedBankName,
            paymentApp = paymentApp,
            merchant = merchant,
            paidDateIso = paidIso,
            billingMonth = paidIso.take(7),
            transactionRef = ref,
            ledger = routing.ledger,
            requiresCategoryPrompt = routing.requiresCategoryPrompt,
            defaultCategory = routing.defaultCategory,
            matchedRule = routing.matchedRule
        )
    }

    fun formatMonthLabel(monthKey: String): String {
        return runCatching {
            val ym = YearMonth.parse(monthKey)
            val monthName = ym.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
            "$monthName ${ym.year}"
        }.getOrDefault(monthKey)
    }

    fun getPreviousMonthKey(monthKey: String): String {
        return runCatching {
            YearMonth.parse(monthKey).minusMonths(1).toString()
        }.getOrDefault(monthKey)
    }

    fun computeMonthlyExpenditures(transactions: List<TransactionEntity>): List<MonthExpenditureGroup> {
        return transactions
            .groupBy { it.billingMonth.ifBlank { it.paidDateIso.take(7) } }
            .entries
            .sortedByDescending { it.key }
            .map { (monthKey, items) ->
                val personal = items.filter { it.ledger == "Personal Expense" }.sumOf { it.amount }
                val flat = items.filter { it.ledger == "Flat Expense" }.sumOf { it.amount }
                MonthExpenditureGroup(
                    monthKey = monthKey,
                    label = formatMonthLabel(monthKey),
                    personalTotal = personal,
                    flatTotal = flat,
                    grandTotal = personal + flat,
                    transactions = items.sortedByDescending { it.paidDateIso }
                )
            }
    }

    fun computeLedgerCategoryBreakdown(
        transactions: List<TransactionEntity>,
        ledger: String,
        monthFilter: String? = null
    ): Pair<Double, List<CategoryBreakdownRow>> {
        val scoped = transactions.filter { txn ->
            txn.ledger == ledger && (monthFilter == null || txn.billingMonth == monthFilter)
        }
        val total = scoped.sumOf { it.amount }
        val rows = scoped
            .groupBy { if (it.pendingCategorySelection) "Uncategorized" else it.category }
            .map { (cat, list) ->
                val sum = list.sumOf { it.amount }
                CategoryBreakdownRow(
                    category = cat,
                    total = sum,
                    count = list.size,
                    sharePercent = if (total > 0.0) (sum / total) * 100.0 else 0.0
                )
            }
            .sortedByDescending { it.total }
        return total to rows
    }
}
