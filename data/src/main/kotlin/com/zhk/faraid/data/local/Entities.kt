package com.zhk.faraid.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room schema for saved calculations.
 *
 * Two decisions worth knowing about:
 *
 * 1. **Fractions are stored as numerator/denominator string pairs, never as a REAL.** Storing 1/3 as
 *    a floating-point column would reintroduce, at the database boundary, exactly the imprecision the
 *    engine takes such care to avoid.
 * 2. **Results are stored, not recomputed.** A saved case keeps the engine and rule-set versions that
 *    produced it, so reopening it a year later shows what the family was actually told.
 */
@Entity(tableName = "saved_case")
data class SavedCaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    @ColumnInfo(name = "saved_at") val savedAt: Long,
    @ColumnInfo(name = "deceased_sex") val deceasedSex: String,
    @ColumnInfo(name = "estate_minor_units") val estateMinorUnits: Long,
    @ColumnInfo(name = "currency_code") val currencyCode: String,
    val madhhab: String,
    @ColumnInfo(name = "rule_set_version") val ruleSetVersion: String,
    @ColumnInfo(name = "engine_version") val engineVersion: String,
    @ColumnInfo(name = "settlement_kind") val settlementKind: String,
    @ColumnInfo(name = "settlement_explanation") val settlementExplanation: String,
    @ColumnInfo(name = "base_denominator") val baseDenominator: String,
    @ColumnInfo(name = "adjusted_denominator") val adjustedDenominator: String,
    @ColumnInfo(name = "treasury_numerator") val treasuryNumerator: String,
    @ColumnInfo(name = "treasury_denominator") val treasuryDenominator: String,
)

@Entity(
    tableName = "saved_heir",
    foreignKeys = [
        ForeignKey(
            entity = SavedCaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["case_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("case_id")],
)
data class SavedHeirEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "case_id") val caseId: Long,
    @ColumnInfo(name = "heir_type") val heirType: String,
    val count: Int,
)

@Entity(
    tableName = "saved_allocation",
    foreignKeys = [
        ForeignKey(
            entity = SavedCaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["case_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("case_id")],
)
data class SavedAllocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "case_id") val caseId: Long,
    @ColumnInfo(name = "heir_type") val heirType: String,
    val count: Int,
    val status: String,
    @ColumnInfo(name = "final_numerator") val finalNumerator: String,
    @ColumnInfo(name = "final_denominator") val finalDenominator: String,
    @ColumnInfo(name = "original_numerator") val originalNumerator: String,
    @ColumnInfo(name = "original_denominator") val originalDenominator: String,
    @ColumnInfo(name = "fixed_numerator") val fixedNumerator: String,
    @ColumnInfo(name = "fixed_denominator") val fixedDenominator: String,
    @ColumnInfo(name = "residuary_numerator") val residuaryNumerator: String,
    @ColumnInfo(name = "residuary_denominator") val residuaryDenominator: String,
    @ColumnInfo(name = "residuary_kind") val residuaryKind: String?,
    @ColumnInfo(name = "amount_minor_units") val amountMinorUnits: Long,
    @ColumnInfo(name = "per_person_minor_units") val perPersonMinorUnits: String,
    @ColumnInfo(name = "rule_codes") val ruleCodes: String,
    val explanation: String,
)

@Entity(
    tableName = "saved_blocked",
    foreignKeys = [
        ForeignKey(
            entity = SavedCaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["case_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("case_id")],
)
data class SavedBlockedEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "case_id") val caseId: Long,
    @ColumnInfo(name = "heir_type") val heirType: String,
    val count: Int,
    @ColumnInfo(name = "blocked_by") val blockedBy: String,
    @ColumnInfo(name = "rule_code") val ruleCode: String,
    val explanation: String,
)

@Entity(
    tableName = "saved_trace",
    foreignKeys = [
        ForeignKey(
            entity = SavedCaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["case_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("case_id")],
)
data class SavedTraceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "case_id") val caseId: Long,
    @ColumnInfo(name = "step_index") val stepIndex: Int,
    val stage: String,
    @ColumnInfo(name = "rule_code") val ruleCode: String?,
    @ColumnInfo(name = "heir_type") val heirType: String?,
    val message: String,
)
