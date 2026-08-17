package com.zhk.faraid.feature.calculator

import com.zhk.faraid.core.fraction.Fraction
import com.zhk.faraid.core.money.CurrencyCode
import com.zhk.faraid.core.money.Money
import java.math.BigInteger
import java.util.UUID

enum class EstateAssetKind {
    SAVINGS,
    PROPERTY,
    JEWELLERY,
    RETIREMENT_401K,
    STOCKS,
    MISC,
}

fun defaultEstateAssets(): List<EstateAsset> = listOf(
    EstateAsset(kind = EstateAssetKind.PROPERTY),
    EstateAsset(kind = EstateAssetKind.JEWELLERY),
    EstateAsset(kind = EstateAssetKind.RETIREMENT_401K),
    EstateAsset(kind = EstateAssetKind.STOCKS),
    EstateAsset(kind = EstateAssetKind.MISC),
)

enum class JewelleryEntryMode {
    VALUE,
    WEIGHT,
}

/**
 * One line of the distributable estate, entered in the wizard.
 *
 * The engine still receives a single [Money] total. These rows exist so a family can name the
 * house, the jewellery and the car, then see each heir's fraction of each item.
 */
data class EstateAsset(
    val id: String = UUID.randomUUID().toString(),
    val kind: EstateAssetKind,
    val label: String = "",
    val amountInput: String = "",
    val jewelleryMode: JewelleryEntryMode = JewelleryEntryMode.VALUE,
    val weightGramsInput: String = "",
    val pricePerGramInput: String = "",
    val belonging: AssetBelonging = AssetBelonging.JOINT,
) {
    val usesWeight: Boolean
        get() = kind == EstateAssetKind.JEWELLERY && jewelleryMode == JewelleryEntryMode.WEIGHT

    fun hasAnyInput(): Boolean = if (usesWeight) {
        weightGramsInput.isNotBlank() || pricePerGramInput.isNotBlank()
    } else {
        amountInput.isNotBlank() || label.isNotBlank()
    }

    /**
     * @return the item's value, or a failure message if the filled fields cannot be read.
     * Blank rows resolve to zero so the user can add a card and fill it in later.
     */
    fun resolve(currency: CurrencyCode): Result<Money> {
        return if (usesWeight) {
            resolveWeight(currency)
        } else {
            val raw = amountInput.trim()
            if (raw.isBlank()) Result.success(Money.zero(currency))
            else runCatching { Money.parse(raw, currency) }
        }
    }

    private fun resolveWeight(currency: CurrencyCode): Result<Money> {
        val gramsRaw = weightGramsInput.trim()
        val priceRaw = pricePerGramInput.trim()
        if (gramsRaw.isBlank() && priceRaw.isBlank()) {
            return Result.success(Money.zero(currency))
        }
        if (gramsRaw.isBlank() || priceRaw.isBlank()) {
            return Result.failure(IllegalArgumentException("Weight and price per gram are both needed."))
        }
        return runCatching {
            val milliGrams = parseFixedDecimal(gramsRaw, maxDecimals = 3, scale = 1_000L)
            val price = Money.parse(priceRaw, currency)
            price.timesMilli(milliGrams)
        }
    }
}

data class ResolvedEstateAsset(
    val id: String,
    val kind: EstateAssetKind,
    val label: String,
    val amount: Money,
    val weightGrams: String? = null,
    val pricePerGram: Money? = null,
    val belonging: AssetBelonging = AssetBelonging.JOINT,
)

fun EstateAsset.toResolvedOrNull(currency: CurrencyCode): ResolvedEstateAsset? {
    val amount = resolve(currency).getOrNull() ?: return null
    if (amount.isZero && !hasAnyInput()) return null
    return ResolvedEstateAsset(
        id = id,
        kind = kind,
        label = label.trim(),
        amount = amount,
        weightGrams = weightGramsInput.trim().ifBlank { null },
        pricePerGram = pricePerGramInput.trim().takeIf { it.isNotBlank() }
            ?.let { runCatching { Money.parse(it, currency) }.getOrNull() },
        belonging = belonging,
    )
}

fun CalculatorUiState.resolvedAssets(): List<ResolvedEstateAsset> =
    assets.mapNotNull { it.toResolvedOrNull(currency) }.filter { !it.amount.isZero || it.label.isNotEmpty() }

fun CalculatorUiState.estateComposition(): List<ResolvedEstateAsset> {
    val cash = runCatching { Money.parse(estateInput.ifBlank { "0" }, currency) }.getOrNull()
    val cashLine = if (cash != null && !cash.isZero) {
        listOf(ResolvedEstateAsset(id = "savings", kind = EstateAssetKind.SAVINGS, label = "", amount = cash, belonging = savingsBelonging))
    } else {
        emptyList()
    }
    return cashLine + resolvedAssets().filter { !it.amount.isZero }
}

fun CalculatorUiState.netEstateOrError(): Result<Money> {
    val gross = grossEstateOrError()
    if (gross.isFailure) return gross
    val owed = debtsTotalOrError()
    if (owed.isFailure) return owed
    val remaining = (gross.getOrThrow().minorUnits - owed.getOrThrow().minorUnits).coerceAtLeast(0L)
    return Result.success(Money(remaining, currency))
}

fun CalculatorUiState.netEstateFor(sex: com.zhk.faraid.core.model.Sex): Result<Money> {
    if (!isBothSpouses) return netEstateOrError()
    val gross = grossEstateFor(sex)
    if (gross.isFailure) return gross
    val owed = debtsTotalFor(sex)
    if (owed.isFailure) return owed
    val remaining = (gross.getOrThrow().minorUnits - owed.getOrThrow().minorUnits).coerceAtLeast(0L)
    return Result.success(Money(remaining, currency))
}

fun CalculatorUiState.grossEstateFor(sex: com.zhk.faraid.core.model.Sex): Result<Money> {
    val assetResults = assets.map { it.id to it.resolve(currency) }
    val failed = assetResults.firstOrNull { it.second.isFailure }
    if (failed != null) {
        return Result.failure(failed.second.exceptionOrNull() ?: IllegalArgumentException("Invalid asset"))
    }
    var total = Money.zero(currency)
    assets.forEach { asset ->
        val amount = asset.resolve(currency).getOrThrow()
        total += amount.shareFor(asset.belonging, sex)
    }
    val cash = runCatching { Money.parse(estateInput.ifBlank { "0" }, currency) }
    if (cash.isFailure) return cash
    total += cash.getOrThrow().shareFor(savingsBelonging, sex)
    return Result.success(total)
}

fun CalculatorUiState.debtsTotalFor(sex: com.zhk.faraid.core.model.Sex): Result<Money> {
    val debtResults = debts.map { it.id to it.resolve(currency) }
    val failed = debtResults.firstOrNull { it.second.isFailure }
    if (failed != null) {
        return Result.failure(failed.second.exceptionOrNull() ?: IllegalArgumentException("Invalid debt"))
    }
    var total = Money.zero(currency)
    debts.forEach { debt ->
        val amount = debt.resolve(currency).getOrThrow()
        total += amount.shareFor(debt.belonging, sex)
    }
    return Result.success(total)
}

fun Money.floorTimes(share: Fraction): Money {
    if (share.isZero || isZero) return Money.zero(currency)
    val units = BigInteger.valueOf(minorUnits)
        .multiply(share.numerator)
        .divide(share.denominator)
        .toLong()
    return Money(units, currency)
}

/** [milli] is the quantity in thousandths (grams to three decimal places). */
internal fun Money.timesMilli(milli: Long): Money {
    require(milli >= 0) { "Quantity must not be negative" }
    val product = Math.multiplyExact(minorUnits, milli)
    val units = Math.addExact(product, 500L) / 1_000L
    return Money(units, currency)
}

internal fun parseFixedDecimal(input: String, maxDecimals: Int, scale: Long): Long {
    val cleaned = input.trim().replace(",", "").replace("٫", ".").replace("٬", "")
    require(cleaned.isNotEmpty()) { "Empty quantity" }
    require(cleaned.matches(Regex("^\\d+(\\.\\d+)?$"))) { "Invalid quantity '$input'" }
    val parts = cleaned.split(".")
    val whole = parts[0]
    val frac = if (parts.size > 1) parts[1] else ""
    require(frac.length <= maxDecimals) {
        "At most $maxDecimals decimal places are allowed"
    }
    val padded = frac.padEnd(maxDecimals, '0')
    val total = BigInteger(whole)
        .multiply(BigInteger.valueOf(scale))
        .add(if (padded.isEmpty()) BigInteger.ZERO else BigInteger(padded))
    require(total.bitLength() < 63) { "Quantity too large" }
    return total.toLong()
}

fun filterAmountInput(raw: String): String = raw.filter { it.isDigit() || it == '.' || it == ',' }
