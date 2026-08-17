package com.zhk.faraid.engine

import com.zhk.faraid.core.fraction.Fraction
import com.zhk.faraid.core.model.BlockedHeir
import com.zhk.faraid.core.model.CalculationResult
import com.zhk.faraid.core.model.CalculationStage
import com.zhk.faraid.core.model.CalculationTrace
import com.zhk.faraid.core.model.CaseFacts
import com.zhk.faraid.core.model.DisputedIssue
import com.zhk.faraid.core.model.HeirAllocation
import com.zhk.faraid.core.model.HeirStatus
import com.zhk.faraid.core.model.HeirType
import com.zhk.faraid.core.model.InheritanceCase
import com.zhk.faraid.core.model.MushtarakaPolicy
import com.zhk.faraid.core.model.RaddPolicy
import com.zhk.faraid.core.model.ResiduaryKind
import com.zhk.faraid.core.model.RuleCode
import com.zhk.faraid.core.model.SettlementInfo
import com.zhk.faraid.core.model.SettlementKind
import com.zhk.faraid.core.model.TraceStep
import com.zhk.faraid.core.money.LargestRemainderMoneyAllocator
import com.zhk.faraid.core.money.Money
import com.zhk.faraid.core.money.MoneyAllocator
import com.zhk.faraid.core.money.ShareClaim
import com.zhk.faraid.engine.rules.BlockingResolver
import com.zhk.faraid.engine.rules.FixedShareResolver
import com.zhk.faraid.engine.rules.GrandfatherSiblingResolver
import com.zhk.faraid.engine.rules.InputValidator
import com.zhk.faraid.engine.rules.JaddOutcome
import com.zhk.faraid.engine.rules.ResiduaryResolver
import java.math.BigInteger

interface InheritanceCalculator {
    fun calculate(case: InheritanceCase): CalculationResult
}

/**
 * Thrown when the engine reaches a state that should be unreachable — most importantly, final shares
 * that do not sum to exactly one.
 *
 * This deliberately fails loudly instead of returning a slightly-wrong distribution. A crash report
 * is recoverable; a family dividing an estate on a number that is quietly off by one part in
 * eighty-one is not. The case signature is included so the failure can be reproduced from the report
 * without any personal data.
 */
class EngineInvariantException(message: String) : IllegalStateException(message)

/**
 * The nine-stage pipeline: validate, derive facts, exclude, assign prescribed shares, select
 * residuaries, settle, normalise, convert to money, explain.
 *
 * Every stage is a pure function of its input. No stage reads a clock, a locale, a random source or
 * any Android API, which is what allows the property tests to run tens of thousands of generated
 * cases and assert byte-identical results across runs.
 */
class DefaultInheritanceCalculator(
    private val validator: InputValidator = InputValidator(),
    private val blockingResolver: BlockingResolver = BlockingResolver(),
    private val fixedShareResolver: FixedShareResolver = FixedShareResolver(),
    private val residuaryResolver: ResiduaryResolver = ResiduaryResolver(),
    private val grandfatherResolver: GrandfatherSiblingResolver = GrandfatherSiblingResolver(),
    private val moneyAllocator: MoneyAllocator = LargestRemainderMoneyAllocator(),
) : InheritanceCalculator {

    /** Bumped whenever a change can alter an output. Stored with every saved case. */
    val engineVersion: String = ENGINE_VERSION

    private class Parts {
        var fixed: Fraction = Fraction.ZERO
        var residuary: Fraction = Fraction.ZERO
        var residuaryKind: ResiduaryKind? = null

        /** Snapshot taken before ʿawl or radd, so the result screen can show "1/2, reduced to 3/7". */
        var original: Fraction = Fraction.ZERO
        val codes = mutableListOf<RuleCode>()
        val notes = mutableListOf<String>()
        val total: Fraction get() = fixed + residuary
    }

    override fun calculate(case: InheritanceCase): CalculationResult {
        val trace = mutableListOf<TraceStep>()
        var index = 0
        fun step(
            stage: CalculationStage,
            message: String,
            code: RuleCode? = null,
            heir: HeirType? = null,
            fraction: Fraction? = null,
        ) {
            trace += TraceStep(index++, stage, code, heir, message, fraction)
        }

        // ---- Stage 1: validate -----------------------------------------------------------------
        val errors = validator.validate(case)
        if (errors.isNotEmpty()) return CalculationResult.InvalidInput(errors)
        step(CalculationStage.VALIDATE, "Input accepted: ${case.presentHeirs.size} kinds of relative, estate ${case.netEstate}.")

        // ---- Stage 2: derive facts -------------------------------------------------------------
        val facts = CaseFacts.from(case)
        step(
            CalculationStage.DERIVE_FACTS,
            "Rule set ${case.ruleSet.id.madhhab.displayName}. " +
                "Inheriting descendant: ${facts.hasInheritingDescendant}. " +
                "Male descendant: ${facts.hasMaleDescendant}. " +
                "Male ascendant: ${facts.hasEffectiveMaleAscendant}. " +
                "Siblings counted against the mother: ${facts.siblingCountForMotherReduction}.",
        )

        // ---- Stage 3: exclusion ----------------------------------------------------------------
        val blocking = blockingResolver.resolve(facts)
        blocking.blocked.forEach {
            step(CalculationStage.BLOCKING, it.explanation, it.ruleCode, it.heir, Fraction.ZERO)
        }
        if (blocking.blocked.isEmpty()) {
            step(CalculationStage.BLOCKING, "No relative is excluded by a nearer heir.")
        }
        if (blocking.eligible.isEmpty()) {
            return CalculationResult.RequiresScholarReview(
                listOf(
                    DisputedIssue(
                        com.zhk.faraid.core.model.DisputedIssueCode.NO_HEIR_AT_ALL,
                        com.zhk.faraid.core.model.DisputedIssueCode.NO_HEIR_AT_ALL.guidance,
                        case.presentHeirs.keys.toList(),
                    ),
                ),
                CalculationTrace(trace),
            )
        }

        val jaddActive = grandfatherResolver.isActive(facts, blocking)
        if (jaddActive) {
            step(
                CalculationStage.DERIVE_FACTS,
                "The paternal grandfather survives alongside siblings, and the " +
                    "${case.ruleSet.id.madhhab.displayName} school has him share with them rather than exclude them.",
            )
        }

        // ---- Stage 4: prescribed shares --------------------------------------------------------
        val parts = linkedMapOf<HeirType, Parts>()
        fun partsFor(heir: HeirType) = parts.getOrPut(heir) { Parts() }

        fixedShareResolver.resolve(facts, blocking, jaddActive).forEach { share ->
            partsFor(share.heir).apply {
                fixed += share.share
                codes += share.ruleCode
                notes += share.explanation
            }
            step(CalculationStage.FIXED_SHARES, share.explanation, share.ruleCode, share.heir, share.share)
        }

        // ---- Stage 4b: al-Mushtarakah ----------------------------------------------------------
        var mushtarakaApplied = false
        if (facts.isMushtarakaShape && blocking.isEligible(HeirType.FULL_BROTHER)) {
            if (case.ruleSet.mushtaraka == MushtarakaPolicy.FULL_SIBLINGS_SHARE_MATERNAL_THIRD) {
                mushtarakaApplied = true
                val participants = listOf(
                    HeirType.MATERNAL_BROTHER, HeirType.MATERNAL_SISTER,
                    HeirType.FULL_BROTHER, HeirType.FULL_SISTER,
                ).associateWith { blocking.countOf(it) }.filterValues { it > 0 }

                val heads = participants.values.sum()
                val note = "Al-Mushtarakah. The prescribed shares would leave the full brothers — the " +
                    "closest male relatives — with nothing. Under the ${case.ruleSet.id.madhhab.displayName} " +
                    "school they join the maternal siblings in the one third instead, and all $heads of " +
                    "them share it equally."
                participants.forEach { (type, n) ->
                    parts[type]?.let { it.fixed = Fraction.ZERO; it.codes.clear(); it.notes.clear() }
                    partsFor(type).apply {
                        fixed = Fraction.ONE_THIRD * Fraction.of(n.toLong(), heads.toLong())
                        codes += RuleCode.MUSHTARAKA_APPLIED
                        notes += note
                    }
                    step(CalculationStage.FIXED_SHARES, note, RuleCode.MUSHTARAKA_APPLIED, type, partsFor(type).fixed)
                }
            } else {
                step(
                    CalculationStage.FIXED_SHARES,
                    "Al-Ḥimāriyyah. The prescribed shares of the husband, the mother and the maternal " +
                        "siblings exhaust the estate. Under the ${case.ruleSet.id.madhhab.displayName} " +
                        "school the full brothers are residuaries and so receive nothing.",
                    RuleCode.MUSHTARAKA_NOT_APPLIED, HeirType.FULL_BROTHER, Fraction.ZERO,
                )
            }
        }

        // ---- Stage 4c: grandfather with siblings -----------------------------------------------
        if (jaddActive) {
            val otherFixed = Fraction.sum(parts.values.map { it.fixed })
            val remainder = Fraction.ONE - otherFixed
            when (val outcome = grandfatherResolver.resolve(facts, blocking, remainder)) {
                is JaddOutcome.Unsupported ->
                    return CalculationResult.RequiresScholarReview(listOf(outcome.issue), CalculationTrace(trace))

                is JaddOutcome.OverridesWholeCase -> {
                    parts.clear()
                    outcome.shares.forEach {
                        partsFor(it.heir).apply {
                            fixed = it.share
                            codes += it.ruleCode
                            notes += it.explanation
                        }
                        step(CalculationStage.SETTLEMENT, it.explanation, it.ruleCode, it.heir, it.share)
                    }
                }

                is JaddOutcome.Resolved -> outcome.shares.forEach {
                    partsFor(it.heir).apply {
                        if (it.ruleCode == RuleCode.GRANDFATHER_SIXTH_WITH_SIBLINGS) fixed += it.share
                        else {
                            residuary += it.share
                            residuaryKind = ResiduaryKind.BY_SELF
                        }
                        codes += it.ruleCode
                        notes += it.explanation
                    }
                    step(CalculationStage.RESIDUARY, it.explanation, it.ruleCode, it.heir, it.share)
                }
            }
        }

        // ---- Stage 5: residuary selection ------------------------------------------------------
        val plan = if (mushtarakaApplied) null else residuaryResolver.resolve(facts, blocking, jaddActive)
        if (plan != null) {
            step(CalculationStage.RESIDUARY, plan.explanation, plan.ruleCode)
        } else if (!jaddActive && !mushtarakaApplied) {
            step(CalculationStage.RESIDUARY, "No heir is entitled to take a residue in this case.")
        }

        // ---- Stage 6: settlement ---------------------------------------------------------------
        parts.values.forEach { it.original = it.total }
        val prescribedTotal = Fraction.sum(parts.values.map { it.total })
        val baseDenominator = Fraction.commonDenominator(parts.values.map { it.total }.ifEmpty { listOf(Fraction.ONE) })
        var treasuryShare = Fraction.ZERO
        val settlement: SettlementInfo

        when {
            prescribedTotal > Fraction.ONE -> {
                // ʿAwl: the shares overflow, so the common denominator is raised and every share is
                // reduced in the same proportion. Nobody's relative position changes.
                val originalShares = parts.mapValues { it.value.total }
                parts.forEach { (_, p) ->
                    val scaled = p.total / prescribedTotal
                    val fixedPortion = if (p.total.isZero) Fraction.ZERO else scaled * (p.fixed / p.total)
                    p.residuary = scaled - fixedPortion
                    p.fixed = fixedPortion
                }
                val adjusted = baseDenominator * prescribedTotal.numerator / prescribedTotal.denominator
                val detail = originalShares.entries.joinToString(", ") { "${it.key.transliteration} ${it.value}" }
                settlement = SettlementInfo(
                    kind = SettlementKind.AWL,
                    baseDenominator = baseDenominator,
                    adjustedDenominator = adjusted,
                    prescribedTotalBeforeSettlement = prescribedTotal,
                    ruleCode = RuleCode.AWL_APPLIED,
                    explanation = "The prescribed shares add up to $prescribedTotal, which is more than the " +
                        "whole estate ($detail). Rather than cut anyone out, the base of the problem is " +
                        "raised from $baseDenominator to $adjusted and every share is reduced in the same " +
                        "proportion, so each heir keeps their relative position.",
                )
                step(CalculationStage.SETTLEMENT, settlement.explanation, RuleCode.AWL_APPLIED, fraction = prescribedTotal)
            }

            prescribedTotal == Fraction.ONE -> {
                settlement = SettlementInfo(
                    kind = SettlementKind.EXACT,
                    baseDenominator = baseDenominator,
                    adjustedDenominator = baseDenominator,
                    prescribedTotalBeforeSettlement = prescribedTotal,
                    ruleCode = RuleCode.SHARES_EXACTLY_COMPLETE,
                    explanation = "The prescribed shares add up to exactly the whole estate, so there is " +
                        "no remainder to distribute.",
                )
                step(CalculationStage.SETTLEMENT, settlement.explanation, RuleCode.SHARES_EXACTLY_COMPLETE)
                plan?.members?.forEach { m ->
                    partsFor(m.heir).apply {
                        if (codes.isEmpty()) codes += RuleCode.NO_RESIDUE_REMAINING
                        notes += "Entitled to the remainder, but the prescribed shares left none."
                    }
                }
            }

            plan != null -> {
                val residue = Fraction.ONE - prescribedTotal
                val perWeight = residue / plan.totalWeight
                plan.members.forEach { m ->
                    val amount = perWeight * m.totalWeight
                    partsFor(m.heir).apply {
                        residuary += amount
                        residuaryKind = m.kind
                        if (!codes.contains(plan.ruleCode)) codes += plan.ruleCode
                        notes += plan.explanation
                    }
                    step(CalculationStage.SETTLEMENT, "${m.heir.transliteration} takes $amount of the remainder.", plan.ruleCode, m.heir, amount)
                }
                settlement = SettlementInfo(
                    kind = SettlementKind.RESIDUE_DISTRIBUTED,
                    baseDenominator = baseDenominator,
                    adjustedDenominator = baseDenominator,
                    prescribedTotalBeforeSettlement = prescribedTotal,
                    ruleCode = RuleCode.RESIDUE_TO_RESIDUARY,
                    explanation = "The prescribed shares account for $prescribedTotal of the estate. " +
                        "The remaining $residue passes to the residuary heirs.",
                )
            }

            else -> {
                // Nothing is prescribed for the surplus and nobody is entitled to a residue.
                val surplus = Fraction.ONE - prescribedTotal
                val spouseTypes = listOf(HeirType.HUSBAND, HeirType.WIFE)
                val nonSpouse = parts.filterKeys { it !in spouseTypes }.filterValues { it.total.isPositive }

                when {
                    case.ruleSet.radd == RaddPolicy.RETURN_TO_FIXED_HEIRS_EXCLUDING_SPOUSE && nonSpouse.isNotEmpty() -> {
                        val spouseTotal = Fraction.sum(parts.filterKeys { it in spouseTypes }.values.map { it.total })
                        val recipientTotal = Fraction.sum(nonSpouse.values.map { it.total })
                        val target = Fraction.ONE - spouseTotal
                        nonSpouse.forEach { (heir, p) ->
                            val scaled = p.total / recipientTotal * target
                            p.residuary = scaled - p.fixed
                            if (p.residuary.isNegative) { p.fixed = scaled; p.residuary = Fraction.ZERO }
                            p.codes += RuleCode.RADD_APPLIED
                            p.notes += "The surplus of $surplus returns to the prescribed-share heirs in " +
                                "proportion to their shares, raising ${heir.transliteration} to $scaled."
                        }
                        if (spouseTotal.isPositive) {
                            step(CalculationStage.SETTLEMENT, "The surviving spouse does not take part in the return of the surplus.", RuleCode.RADD_EXCLUDES_SPOUSE)
                        }
                        settlement = SettlementInfo(
                            kind = SettlementKind.RADD,
                            baseDenominator = baseDenominator,
                            adjustedDenominator = Fraction.commonDenominator(parts.values.map { it.total }),
                            prescribedTotalBeforeSettlement = prescribedTotal,
                            ruleCode = RuleCode.RADD_APPLIED,
                            explanation = "The prescribed shares account for only $prescribedTotal and no " +
                                "relative is entitled to take a remainder. Under the " +
                                "${case.ruleSet.id.madhhab.displayName} school the surplus of $surplus " +
                                "returns to the prescribed-share heirs in proportion to their shares" +
                                if (spouseTotal.isPositive) ", the spouse excepted." else ".",
                        )
                        step(CalculationStage.SETTLEMENT, settlement.explanation, RuleCode.RADD_APPLIED, fraction = surplus)
                    }

                    case.ruleSet.radd == RaddPolicy.RETURN_TO_FIXED_HEIRS_EXCLUDING_SPOUSE &&
                        case.ruleSet.raddToSpouseWhenSoleHeir -> {
                        parts.forEach { (heir, p) ->
                            p.residuary = Fraction.ONE - p.fixed
                            p.codes += RuleCode.RADD_TO_SPOUSE_AS_SOLE_HEIR
                            p.notes += "No other relative survives, so the whole estate passes to the ${heir.transliteration}."
                        }
                        settlement = SettlementInfo(
                            kind = SettlementKind.RADD,
                            baseDenominator = baseDenominator,
                            adjustedDenominator = BigInteger.ONE,
                            prescribedTotalBeforeSettlement = prescribedTotal,
                            ruleCode = RuleCode.RADD_TO_SPOUSE_AS_SOLE_HEIR,
                            explanation = "No relative other than the spouse survives. Under the practice " +
                                "followed by this rule set the surplus of $surplus returns to the spouse " +
                                "rather than passing to the public treasury.",
                        )
                        step(CalculationStage.SETTLEMENT, settlement.explanation, RuleCode.RADD_TO_SPOUSE_AS_SOLE_HEIR)
                    }

                    else -> {
                        treasuryShare = surplus
                        settlement = SettlementInfo(
                            kind = SettlementKind.SURPLUS_TO_TREASURY,
                            baseDenominator = baseDenominator,
                            adjustedDenominator = baseDenominator,
                            prescribedTotalBeforeSettlement = prescribedTotal,
                            ruleCode = RuleCode.SURPLUS_TO_TREASURY,
                            explanation = "The prescribed shares account for $prescribedTotal and no relative " +
                                "is entitled to a remainder. The ${case.ruleSet.id.madhhab.displayName} school " +
                                "does not return the surplus to the heirs; the remaining $surplus passes to " +
                                "the public treasury. Where no functioning treasury exists, seek a ruling on " +
                                "how this portion should be disposed of.",
                            treasuryShare = surplus,
                        )
                        step(CalculationStage.SETTLEMENT, settlement.explanation, RuleCode.SURPLUS_TO_TREASURY, fraction = surplus)
                    }
                }
            }
        }

        // ---- Stage 7: normalise and verify -----------------------------------------------------
        val finalTotal = Fraction.sum(parts.values.map { it.total }) + treasuryShare
        if (finalTotal != Fraction.ONE) {
            throw EngineInvariantException(
                "Final shares sum to $finalTotal instead of 1 for case ${case.signature()}",
            )
        }
        parts.forEach { (heir, p) ->
            if (p.total.isNegative) throw EngineInvariantException("Negative share for $heir in case ${case.signature()}")
        }
        step(CalculationStage.NORMALIZE, "Verified: every share taken together is exactly the whole estate.", fraction = finalTotal)

        // A relative who survived exclusion must never simply disappear from the result. If no rule
        // reached them, they are listed explicitly as entitled-but-empty rather than omitted.
        blocking.eligible.keys.forEach { heir ->
            if (heir !in parts) {
                partsFor(heir).apply {
                    codes += RuleCode.NO_RESIDUE_REMAINING
                    notes += "Survives and is not excluded by anyone, but no prescribed share or " +
                        "remainder reaches ${heir.transliteration} in this combination of heirs."
                }
            }
        }

        // ---- Stage 8: money --------------------------------------------------------------------
        // Allocated per individual rather than per class, so that when an amount does not divide
        // evenly the leftover minor units are assigned to named people instead of vanishing.
        val claims = mutableListOf<ShareClaim>()
        parts.forEach { (heir, p) ->
            val count = blocking.countOf(heir).coerceAtLeast(1)
            val each = p.total / count
            repeat(count) { i ->
                claims += ShareClaim("${heir.name}#${i + 1}", each, heir.ordinal * 1000 + i)
            }
        }
        if (treasuryShare.isPositive) claims += ShareClaim(TREASURY_KEY, treasuryShare, Int.MAX_VALUE)

        val allocation = moneyAllocator.allocate(case.netEstate, claims)
        if (!allocation.isConserving) {
            throw EngineInvariantException(
                "Allocated ${allocation.allocatedMinorUnits} minor units against an estate of " +
                    "${case.netEstate.minorUnits} for case ${case.signature()}",
            )
        }
        val byKey = allocation.shares.associateBy { it.key }
        step(
            CalculationStage.MONEY,
            "Converted to money: ${allocation.allocatedMinorUnits} of ${case.netEstate.minorUnits} " +
                "minor units allocated, with nothing lost to rounding.",
        )

        // ---- Stage 9: assemble -----------------------------------------------------------------
        val allocations = parts.map { (heir, p) ->
            val count = blocking.countOf(heir).coerceAtLeast(1)
            val perPerson = (1..count).map { i -> byKey.getValue("${heir.name}#$i").amount }
            val classAmount = Money(perPerson.sumOf { it.minorUnits }, case.netEstate.currency)
            val status = when {
                p.total.isZero -> HeirStatus.EXCLUDED_NO_RESIDUE
                p.fixed.isPositive && p.residuary.isPositive -> HeirStatus.ELIGIBLE_FIXED_AND_RESIDUARY
                p.residuary.isPositive -> HeirStatus.ELIGIBLE_RESIDUARY
                else -> HeirStatus.ELIGIBLE_FIXED
            }
            HeirAllocation(
                heir = heir,
                count = count,
                status = status,
                originalShare = p.original,
                finalShare = p.total,
                fixedPortion = p.fixed,
                residuaryPortion = p.residuary,
                residuaryKind = p.residuaryKind,
                amount = classAmount,
                perPersonAmounts = perPerson,
                perPersonShare = p.total / count,
                ruleCodes = p.codes.distinct(),
                explanation = p.notes.distinct().joinToString(" "),
            )
        }.sortedBy { it.heir.ordinal }

        val treasuryAmount = if (treasuryShare.isPositive) byKey.getValue(TREASURY_KEY).amount else null
        allocations.forEach {
            step(CalculationStage.EXPLAIN, "${it.heir.transliteration}: ${it.finalShare} of the estate, ${it.amount}.", it.ruleCodes.firstOrNull(), it.heir, it.finalShare)
        }

        return CalculationResult.Completed(
            case = case,
            allocations = allocations,
            blocked = blocking.blocked,
            settlement = settlement.copy(treasuryAmount = treasuryAmount),
            trace = CalculationTrace(trace),
            engineVersion = engineVersion,
        )
    }

    companion object {
        const val ENGINE_VERSION = "1.0.0"
        const val TREASURY_KEY = "__BAYT_AL_MAL__"
    }
}
