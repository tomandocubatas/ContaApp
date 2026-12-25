package com.contaapp.android.domain

data class UserSession(
    val name: String,
    val email: String,
    val accessToken: String,
    val refreshToken: String
)

data class DashboardSummary(
    val totalBalance: Double,
    val totalDebts: Double,
    val income: Double,
    val expense: Double,
    val net: Double,
    val reviewedPct: Double,
    val categorizedPct: Double,
    val expenseCategories: List<CategoryBreakdown> = emptyList(),
    val incomeCategories: List<CategoryBreakdown> = emptyList()
)

data class CategoryBreakdown(
    val name: String,
    val total: Double,
    val count: Int,
    val budgetPct: Double?
)

data class CategoryOption(
    val id: String,
    val name: String,
    val color: String?,
    val icon: String?,
    val type: String,
    val excludeFromAccounting: Boolean = false
)

data class MovementTotal(
    val currency: String,
    val count: Int,
    val income: Double,
    val expense: Double,
    val net: Double
)

data class MovementResult(
    val items: List<Movement>,
    val totals: List<MovementTotal>
)

data class BankAccountBalance(
    val id: String,
    val bankName: String,
    val accountName: String,
    val balance: Double,
    val currency: String
)

data class Movement(
    val id: String,
    val date: String,
    val description: String,
    val amount: Double,
    val type: String,
    val accountId: String?,
    val categoryId: String?,
    val categoryName: String?,
    val accountName: String?,
    val reviewed: Boolean,
    val notes: String?,
    val parentMovementId: String?,
    val financingId: String?,
    val loanId: String?,
    val propertyId: String?,
    val insuranceId: String?,
    val hasSplits: Boolean,
    val isDuplicate: Boolean
)

data class DebtSummary(
    val title: String,
    val pending: Double,
    /** null cuando el backend no informa lo pagado (p. ej. el resumen global de prestamos). */
    val paid: Double?,
    val interest: Double?
)

data class DebtDetail(
    val id: String,
    val name: String,
    val entity: String,
    val type: String,
    val source: String,
    val pendingAmount: Double,
    val monthlyPayment: Double,
    val nextPaymentDate: String?,
    val status: String,
    val daysUntilPayment: Int?
)

data class InsuranceSummary(
    val activeCount: Int,
    val annualPremium: Double,
    val expiringSoon: Int
)

data class InsurancePolicy(
    val id: String,
    val name: String,
    val company: String?,
    val type: String,
    val renewalDate: String?,
    val endDate: String?,
    val annualPremium: Double,
    val policyNumber: String? = null,
    val coverage: String? = null,
    val status: String? = null,
    val periodicity: String? = null
)

data class InsuranceCoverage(
    val type: String,
    val maxCoverage: Double,
    val totalPremium: Double,
    val ratio: Double
)

data class InsuranceRenewal(
    val date: String,
    val count: Int,
    val names: List<String>
)

data class RentalSummary(
    val income: Double,
    val expense: Double,
    val profit: Double,
    val profitability: Double,
    val activeProperties: Int
)

data class RentalProperty(
    val id: String,
    val name: String,
    val income: Double,
    val expense: Double,
    val profit: Double,
    val profitability: Double
)

data class RentalMonth(
    val month: Int,
    val monthName: String,
    val income: Double,
    val expense: Double,
    val profit: Double,
    val profitability: Double,
    val categories: List<RentalCategoryMonth> = emptyList()
)

data class ChartPoint(
    val label: String,
    val value: Double
)

data class FinancialSeriesPoint(
    val label: String,
    val income: Double,
    val expense: Double,
    val net: Double
)

data class RentalCategoryMonth(
    val period: String,
    val categoryId: String?,
    val categoryName: String,
    val total: Double
)

data class ChartsSnapshot(
    val granularity: String = "month",
    val financialSeries: List<FinancialSeriesPoint> = emptyList(),
    val incomeTrend: List<ChartPoint> = emptyList(),
    val expenseTrend: List<ChartPoint> = emptyList(),
    val debtTrend: List<ChartPoint> = emptyList(),
    val rentalCashflow: List<ChartPoint> = emptyList(),
    val balanceTrend: List<ChartPoint> = emptyList()
)

data class CalendarMonth(
    val year: Int,
    val month: Int,
    val days: List<CalendarDay> = emptyList()
)

data class CalendarDay(
    val date: String,
    val events: List<CalendarEvent>,
    val totalExpense: Double,
    val totalIncome: Double
)

data class CalendarEvent(
    val id: String,
    val type: String,
    val date: String,
    val label: String,
    val amount: Double,
    val currency: String,
    val direction: String,
    val sourceId: String,
    val confirmed: Boolean
)

data class BudgetCategoryProgress(
    val categoryId: String,
    val categoryName: String,
    val budgetedAmount: Double,
    val spentAmount: Double,
    val percentageUsed: Double,
    val status: String,
    val reservedAmount: Double = 0.0
)

data class BudgetItem(
    val id: String,
    val name: String,
    val description: String?,
    val startDate: String,
    val endDate: String,
    val status: String,
    val method: String,
    val tag: String?,
    val totalBudgeted: Double,
    val totalSpent: Double,
    val alertThreshold1: Double,
    val alertThreshold2: Double,
    val categories: List<BudgetCategoryProgress> = emptyList()
)

data class SavingsGoalItem(
    val id: String,
    val name: String,
    val targetAmount: Double,
    val targetDate: String?,
    val accountName: String?,
    val currency: String,
    val saved: Double,
    val left: Double,
    val percentage: Double,
    val monthsLeft: Int?,
    val monthlyNeeded: Double?,
    val monthlyPace: Double,
    val estimatedDate: String?,
    val status: String
)

data class EmergencyFundSummary(
    val currency: String,
    val targetMonths: Int,
    val saved: Double,
    val target: Double,
    val monthlyExpense: Double,
    val basis: String,
    val monthsCovered: Double?,
    val missing: Double
)

data class AnnualExpenseItem(
    val id: String,
    val name: String,
    val amount: Double,
    val nextDate: String,
    val monthly: Double,
    val shouldHave: Double,
    val daysLeft: Int
)

data class AnnualExpensesSummary(
    val items: List<AnnualExpenseItem> = emptyList(),
    val monthly: Double = 0.0,
    val shouldHave: Double = 0.0
)

data class SavingsOverview(
    val goals: List<SavingsGoalItem> = emptyList(),
    val emergency: EmergencyFundSummary? = null,
    val annual: AnnualExpensesSummary = AnnualExpensesSummary(),
    val loaded: Boolean = false
)

data class RemoteNotification(
    val id: String,
    val type: String,
    val priority: String,
    val title: String,
    val message: String,
    val read: Boolean,
    val times: Int,
    val createdAt: String,
    val snoozedUntil: String?
)

data class FxWealthPart(
    val currency: String,
    val accountsTotal: Double,
    val count: Int,
    val converted: Double?,
    val rate: Double?,
    val date: String?
)

data class FxWealthSummary(
    val base: String,
    val total: Double?,
    val properties: Double?,
    val debts: Double?,
    val parts: List<FxWealthPart> = emptyList()
)

data class HealthFactorSummary(
    val name: String,
    val score: Double?,
    val detail: String?
)

data class FinancialHealthSummary(
    val score: Double?,
    val level: String,
    val factors: List<HealthFactorSummary> = emptyList(),
    val recommendations: List<String> = emptyList()
)

data class InsightSubscription(
    val name: String,
    val amount: Double,
    val monthly: Double,
    val frequency: String,
    val nextDate: String?,
    val cancelled: Boolean = false
)

data class InsightSignal(
    val id: String,
    val title: String,
    val detail: String,
    val severity: String
)

data class InsightsOverview(
    val currency: String = "EUR",
    val health: FinancialHealthSummary? = null,
    val wealth: FxWealthSummary? = null,
    val subscriptions: List<InsightSubscription> = emptyList(),
    val subscriptionsMonthly: Double = 0.0,
    val subscriptionsYearly: Double = 0.0,
    val signals: List<InsightSignal> = emptyList(),
    val loaded: Boolean = false
)
