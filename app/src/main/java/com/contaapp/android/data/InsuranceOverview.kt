package com.contaapp.android.data

import com.contaapp.android.core.AppConfig
import com.contaapp.android.domain.InsurancePolicy
import com.contaapp.android.domain.InsuranceRenewal
import com.contaapp.android.domain.InsuranceSummary
import java.time.LocalDate

data class InsuranceOverview(
    val policies: List<InsurancePolicy>,
    val summary: InsuranceSummary,
    val renewals: List<InsuranceRenewal>
)

internal fun buildInsuranceOverview(policies: List<InsurancePolicy>, today: LocalDate): InsuranceOverview {
    val inForce = policies.filter { it.status == "active" || it.status == "pending_renewal" }
    val dated = inForce.mapNotNull { policy ->
        val date = runCatching { LocalDate.parse((policy.renewalDate ?: policy.endDate)?.take(10)) }.getOrNull()
        date?.let { policy to it }
    }
    val windowEnd = today.plusDays(AppConfig.EXPIRING_INSURANCE_DAYS.toLong())
    return InsuranceOverview(
        policies = policies,
        summary = InsuranceSummary(
            activeCount = inForce.size,
            annualPremium = Math.round(inForce.sumOf { it.annualPremium } * 100.0) / 100.0,
            expiringSoon = dated.count { (_, date) -> !date.isBefore(today) && !date.isAfter(windowEnd) }
        ),
        renewals = dated.filter { (_, date) -> !date.isBefore(today) }
            .groupBy { (_, date) -> date }
            .toSortedMap()
            .map { (date, entries) ->
                InsuranceRenewal(date.toString(), entries.size, entries.map { it.first.name }.sorted())
            }
    )
}
