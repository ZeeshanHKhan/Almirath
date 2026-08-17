package com.zhk.faraid.data.local

import com.zhk.faraid.core.fraction.Fraction
import com.zhk.faraid.core.model.BlockedHeir
import com.zhk.faraid.core.model.CalculationResult
import com.zhk.faraid.core.model.CalculationStage
import com.zhk.faraid.core.model.CalculationTrace
import com.zhk.faraid.core.model.HeirAllocation
import com.zhk.faraid.core.model.HeirStatus
import com.zhk.faraid.core.model.HeirType
import com.zhk.faraid.core.model.InheritanceCase
import com.zhk.faraid.core.model.Madhhab
import com.zhk.faraid.core.model.ResiduaryKind
import com.zhk.faraid.core.model.RuleCode
import com.zhk.faraid.core.model.RuleSetPolicy
import com.zhk.faraid.core.model.SettlementInfo
import com.zhk.faraid.core.model.SettlementKind
import com.zhk.faraid.core.model.Sex
import com.zhk.faraid.core.model.TraceStep
import com.zhk.faraid.core.money.CurrencyCode
import com.zhk.faraid.core.money.Money
import com.zhk.faraid.core.repository.SavedCase
import com.zhk.faraid.core.repository.SavedCaseRepository
import com.zhk.faraid.core.repository.SavedCaseSummary
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.math.BigInteger
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomSavedCaseRepository @Inject constructor(
    private val dao: SavedCaseDao,
    private val ioDispatcher: CoroutineDispatcher,
) : SavedCaseRepository {

    override fun observeSummaries(): Flow<List<SavedCaseSummary>> =
        dao.observeSummaries().map { rows ->
            rows.map { row ->
                val currency = CurrencyCode.fromCode(row.currencyCode)
                SavedCaseSummary(
                    id = row.id,
                    label = row.label,
                    savedAtEpochMillis = row.savedAt,
                    madhhab = Madhhab.valueOf(row.madhhab),
                    heirCount = row.heirCount,
                    estateDisplay = Money(row.estateMinorUnits, currency).toDisplayString(),
                )
            }
        }

    override suspend fun load(id: Long): SavedCase? = withContext(ioDispatcher) {
        val entity = dao.findCase(id) ?: return@withContext null
        val currency = CurrencyCode.fromCode(entity.currencyCode)
        val policy = RuleSetPolicy.forMadhhab(Madhhab.valueOf(entity.madhhab))

        val case = InheritanceCase(
            deceasedSex = Sex.valueOf(entity.deceasedSex),
            netEstate = Money(entity.estateMinorUnits, currency),
            heirs = dao.findHeirs(id).associate { HeirType.valueOf(it.heirType) to it.count },
            ruleSet = policy,
        )

        val allocations = dao.findAllocations(id).map { row ->
            HeirAllocation(
                heir = HeirType.valueOf(row.heirType),
                count = row.count,
                status = HeirStatus.valueOf(row.status),
                originalShare = fraction(row.originalNumerator, row.originalDenominator),
                finalShare = fraction(row.finalNumerator, row.finalDenominator),
                fixedPortion = fraction(row.fixedNumerator, row.fixedDenominator),
                residuaryPortion = fraction(row.residuaryNumerator, row.residuaryDenominator),
                residuaryKind = row.residuaryKind?.let { ResiduaryKind.valueOf(it) },
                amount = Money(row.amountMinorUnits, currency),
                perPersonAmounts = row.perPersonMinorUnits.split(",").filter { it.isNotBlank() }
                    .map { Money(it.toLong(), currency) },
                perPersonShare = fraction(row.finalNumerator, row.finalDenominator) / row.count.coerceAtLeast(1),
                ruleCodes = row.ruleCodes.split(",").filter { it.isNotBlank() }.map { RuleCode.valueOf(it) },
                explanation = row.explanation,
            )
        }.sortedBy { it.heir.ordinal }

        val result = CalculationResult.Completed(
            case = case,
            allocations = allocations,
            blocked = dao.findBlocked(id).map { row ->
                BlockedHeir(
                    heir = HeirType.valueOf(row.heirType),
                    count = row.count,
                    blockedBy = HeirType.valueOf(row.blockedBy),
                    ruleCode = RuleCode.valueOf(row.ruleCode),
                    explanation = row.explanation,
                )
            },
            settlement = run {
                val treasuryShare = fraction(entity.treasuryNumerator, entity.treasuryDenominator)
                val allocated = allocations.sumOf { it.amount.minorUnits }
                val leftover = entity.estateMinorUnits - allocated
                SettlementInfo(
                    kind = SettlementKind.valueOf(entity.settlementKind),
                    baseDenominator = BigInteger(entity.baseDenominator),
                    adjustedDenominator = BigInteger(entity.adjustedDenominator),
                    prescribedTotalBeforeSettlement = Fraction.ONE,
                    ruleCode = RuleCode.SHARES_EXACTLY_COMPLETE,
                    explanation = entity.settlementExplanation,
                    treasuryShare = treasuryShare,
                    treasuryAmount = if (treasuryShare.isPositive && leftover > 0) {
                        Money(leftover, currency)
                    } else {
                        null
                    },
                )
            },
            trace = CalculationTrace(
                dao.findTrace(id).map { row ->
                    TraceStep(
                        index = row.stepIndex,
                        stage = CalculationStage.valueOf(row.stage),
                        ruleCode = row.ruleCode?.let { RuleCode.valueOf(it) },
                        heir = row.heirType?.let { HeirType.valueOf(it) },
                        message = row.message,
                    )
                },
            ),
            engineVersion = entity.engineVersion,
        )

        SavedCase(
            id = entity.id,
            label = entity.label,
            savedAtEpochMillis = entity.savedAt,
            case = case,
            result = result,
            engineVersion = entity.engineVersion,
            ruleSetVersion = entity.ruleSetVersion,
        )
    }

    override suspend fun save(
        label: String,
        case: InheritanceCase,
        result: CalculationResult.Completed,
    ): Long = withContext(ioDispatcher) {
        val entity = SavedCaseEntity(
            label = label,
            savedAt = System.currentTimeMillis(),
            deceasedSex = case.deceasedSex.name,
            estateMinorUnits = case.netEstate.minorUnits,
            currencyCode = case.netEstate.currency.code,
            madhhab = case.ruleSet.id.madhhab.name,
            ruleSetVersion = case.ruleSet.id.version,
            engineVersion = result.engineVersion,
            settlementKind = result.settlement.kind.name,
            settlementExplanation = result.settlement.explanation,
            baseDenominator = result.settlement.baseDenominator.toString(),
            adjustedDenominator = result.settlement.adjustedDenominator.toString(),
            treasuryNumerator = result.settlement.treasuryShare.numerator.toString(),
            treasuryDenominator = result.settlement.treasuryShare.denominator.toString(),
        )

        dao.insertComplete(
            entity = entity,
            heirs = case.presentHeirs.map { (heir, count) -> SavedHeirEntity(caseId = 0, heirType = heir.name, count = count) },
            allocations = result.allocations.map { a ->
                SavedAllocationEntity(
                    caseId = 0,
                    heirType = a.heir.name,
                    count = a.count,
                    status = a.status.name,
                    finalNumerator = a.finalShare.numerator.toString(),
                    finalDenominator = a.finalShare.denominator.toString(),
                    originalNumerator = a.originalShare.numerator.toString(),
                    originalDenominator = a.originalShare.denominator.toString(),
                    fixedNumerator = a.fixedPortion.numerator.toString(),
                    fixedDenominator = a.fixedPortion.denominator.toString(),
                    residuaryNumerator = a.residuaryPortion.numerator.toString(),
                    residuaryDenominator = a.residuaryPortion.denominator.toString(),
                    residuaryKind = a.residuaryKind?.name,
                    amountMinorUnits = a.amount.minorUnits,
                    perPersonMinorUnits = a.perPersonAmounts.joinToString(",") { it.minorUnits.toString() },
                    ruleCodes = a.ruleCodes.joinToString(",") { it.name },
                    explanation = a.explanation,
                )
            },
            blocked = result.blocked.map { b ->
                SavedBlockedEntity(
                    caseId = 0,
                    heirType = b.heir.name,
                    count = b.count,
                    blockedBy = b.blockedBy.name,
                    ruleCode = b.ruleCode.name,
                    explanation = b.explanation,
                )
            },
            trace = result.trace.steps.map { s ->
                SavedTraceEntity(
                    caseId = 0,
                    stepIndex = s.index,
                    stage = s.stage.name,
                    ruleCode = s.ruleCode?.name,
                    heirType = s.heir?.name,
                    message = s.message,
                )
            },
        )
    }

    override suspend fun delete(id: Long) = withContext(ioDispatcher) { dao.deleteCase(id) }

    override suspend fun deleteAll() = withContext(ioDispatcher) { dao.deleteAllCases() }

    private fun fraction(numerator: String, denominator: String) =
        Fraction.of(BigInteger(numerator), BigInteger(denominator))
}
