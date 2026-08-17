package com.zhk.faraid.feature.calculator

import com.zhk.faraid.core.money.CurrencyCode
import com.zhk.faraid.core.money.Money
import java.util.UUID

enum class EstateDebtKind {
    MORTGAGE,
    CAR_LOAN,
    PERSONAL,
}

fun defaultEstateDebts(): List<EstateDebt> = listOf(
    EstateDebt(kind = EstateDebtKind.MORTGAGE),
    EstateDebt(kind = EstateDebtKind.CAR_LOAN),
    EstateDebt(kind = EstateDebtKind.PERSONAL),
)

/**
 * A liability of the deceased, entered in the wizard.
 *
 * Debts are paid from the estate before anyone inherits. The engine still receives a single
 * [Money] total; these rows exist so a family can name the mortgage, the car loan and money
 * owed to people, then see why the amount to divide is smaller than the assets.
 */
data class EstateDebt(
    val id: String = UUID.randomUUID().toString(),
    val kind: EstateDebtKind,
    val label: String = "",
    val amountInput: String = "",
    val belonging: AssetBelonging = AssetBelonging.JOINT,
) {
    fun hasAnyInput(): Boolean = amountInput.isNotBlank() || label.isNotBlank()

    fun resolve(currency: CurrencyCode): Result<Money> {
        val raw = amountInput.trim()
        return if (raw.isBlank()) Result.success(Money.zero(currency))
        else runCatching { Money.parse(raw, currency) }
    }
}

data class ResolvedEstateDebt(
    val id: String,
    val kind: EstateDebtKind,
    val label: String,
    val amount: Money,
    val belonging: AssetBelonging = AssetBelonging.JOINT,
)

fun EstateDebt.toResolvedOrNull(currency: CurrencyCode): ResolvedEstateDebt? {
    val amount = resolve(currency).getOrNull() ?: return null
    if (amount.isZero && !hasAnyInput()) return null
    return ResolvedEstateDebt(
        id = id,
        kind = kind,
        label = label.trim(),
        amount = amount,
        belonging = belonging,
    )
}

fun CalculatorUiState.resolvedDebts(): List<ResolvedEstateDebt> =
    debts.mapNotNull { it.toResolvedOrNull(currency) }.filter { !it.amount.isZero || it.label.isNotEmpty() }

fun CalculatorUiState.debtComposition(): List<ResolvedEstateDebt> =
    resolvedDebts().filter { !it.amount.isZero }

fun CalculatorUiState.grossEstateOrError(): Result<Money> {
    val assetResults = assets.map { it.id to it.resolve(currency) }
    val failed = assetResults.firstOrNull { it.second.isFailure }
    if (failed != null) {
        return Result.failure(failed.second.exceptionOrNull() ?: IllegalArgumentException("Invalid asset"))
    }
    val assetTotal = assetResults.fold(Money.zero(currency)) { acc, (_, result) ->
        acc + result.getOrThrow()
    }
    val cash = runCatching { Money.parse(estateInput.ifBlank { "0" }, currency) }
    if (cash.isFailure) return cash
    return Result.success(cash.getOrThrow() + assetTotal)
}

fun CalculatorUiState.debtsTotalOrError(): Result<Money> {
    val debtResults = debts.map { it.id to it.resolve(currency) }
    val failed = debtResults.firstOrNull { it.second.isFailure }
    if (failed != null) {
        return Result.failure(failed.second.exceptionOrNull() ?: IllegalArgumentException("Invalid debt"))
    }
    val total = debtResults.fold(Money.zero(currency)) { acc, (_, result) ->
        acc + result.getOrThrow()
    }
    return Result.success(total)
}

fun CalculatorUiState.nothingLeftAfterDebts(): Boolean {
    val net = netEstateOrError().getOrNull() ?: return false
    val owed = debtsTotalOrError().getOrNull() ?: return false
    return net.isZero && !owed.isZero
}
