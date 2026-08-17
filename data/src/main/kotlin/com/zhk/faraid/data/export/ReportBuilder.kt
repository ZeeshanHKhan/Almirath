package com.zhk.faraid.data.export

import com.zhk.faraid.core.model.CalculationResult
import com.zhk.faraid.core.model.SettlementKind
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

/**
 * Builds the shareable report from the [CalculationResult] itself.
 *
 * Never from the screen. Scraping text out of Compose would make the report depend on layout,
 * translation and font scaling, and would quietly diverge from the numbers the engine produced —
 * exactly the document you do not want a family relying on.
 */
class ReportBuilder @Inject constructor() {

    fun buildPlainText(
        label: String,
        result: CalculationResult.Completed,
        generatedAtMillis: Long = System.currentTimeMillis(),
        estateLines: List<String> = emptyList(),
        debtLines: List<String> = emptyList(),
        estateOf: String? = null,
    ): String = buildString {
        val case = result.case
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(generatedAtMillis))

        appendLine("INHERITANCE CALCULATION")
        appendLine(label)
        appendLine("=".repeat(64))
        appendLine()
        appendLine("Generated:        $timestamp")
        if (!estateOf.isNullOrBlank()) {
            appendLine("Estate of:        $estateOf")
        }
        appendLine("School:           ${case.ruleSet.id.madhhab.displayName} (${case.ruleSet.id.madhhab.arabicName})")
        appendLine("Rule set version: ${case.ruleSet.id.version}")
        appendLine("Engine version:   ${result.engineVersion}")
        appendLine()

        appendLine("ESTATE")
        appendLine("-".repeat(64))
        if (estateLines.isNotEmpty()) {
            appendLine("Assets:")
            estateLines.forEach { appendLine("  $it") }
            appendLine()
        }
        if (debtLines.isNotEmpty()) {
            appendLine("Debts (paid first):")
            debtLines.forEach { appendLine("  $it") }
            appendLine()
        }
        appendLine("Distributable estate: ${case.netEstate.toDisplayString()}")
        appendLine("(after funeral expenses, debts and any bequest have been deducted)")
        appendLine()

        appendLine("SURVIVING RELATIVES")
        appendLine("-".repeat(64))
        case.presentHeirs.entries.sortedBy { it.key.ordinal }.forEach { (heir, count) ->
            appendLine("  ${heir.englishName.padEnd(32)} ${heir.arabicName.padEnd(16)} x$count")
        }
        appendLine()

        appendLine("DISTRIBUTION")
        appendLine("-".repeat(64))
        val denominator = result.commonDenominator()
        appendLine("Common denominator (aṣl al-masʾalah): $denominator")
        appendLine()
        appendLine("  ${"Relative".padEnd(32)}${"Share".padEnd(12)}${"Percent".padEnd(10)}${"Amount".padEnd(16)}Each")
        result.allocations.filter { it.finalShare.isPositive }.forEach { a ->
            val each = a.perPersonAmounts.firstOrNull()?.toDisplayString() ?: "0"
            appendLine(
                "  ${"${a.heir.englishName} (x${a.count})".padEnd(32)}" +
                    "${a.finalShare.toString().padEnd(12)}" +
                    "${(a.finalShare.toPercentDisplay() + "%").padEnd(10)}" +
                    "${a.amount.toDisplayString().padEnd(16)}$each",
            )
        }
        result.settlement.treasuryAmount?.let {
            appendLine("  ${"Public treasury".padEnd(32)}${result.settlement.treasuryShare.toString().padEnd(12)}${"".padEnd(10)}${it.toDisplayString()}")
        }
        appendLine()
        appendLine("  Total: ${result.totalShare} of the estate, ${result.totalAllocatedMinorUnits} minor units of ${case.netEstate.minorUnits}.")
        appendLine()

        if (result.blocked.isNotEmpty()) {
            appendLine("RELATIVES WHO RECEIVE NOTHING")
            appendLine("-".repeat(64))
            result.blocked.forEach { b ->
                appendLine("  ${b.heir.englishName} (x${b.count}) — excluded by ${b.blockedBy.englishName.lowercase()}")
                appendLine("      ${b.explanation}")
                appendLine("      Rule: ${b.ruleCode.name}")
            }
            appendLine()
        }

        appendLine("HOW THIS WAS SETTLED")
        appendLine("-".repeat(64))
        appendLine("  ${settlementTitle(result.settlement.kind)}")
        appendLine("  ${result.settlement.explanation}")
        appendLine()

        appendLine("REASONS")
        appendLine("-".repeat(64))
        result.allocations.filter { it.explanation.isNotBlank() }.forEach { a ->
            appendLine("  ${a.heir.englishName}: ${a.explanation}")
            appendLine("      Rules applied: ${a.ruleCodes.joinToString(", ") { it.name }}")
            appendLine()
        }

        appendLine("=".repeat(64))
        appendLine(DISCLAIMER)
    }

    private fun settlementTitle(kind: SettlementKind) = when (kind) {
        SettlementKind.EXACT -> "The prescribed shares came to exactly the whole estate."
        SettlementKind.RESIDUE_DISTRIBUTED -> "The remainder after the prescribed shares passed to the residuary heirs."
        SettlementKind.AWL -> "ʿAwl: the prescribed shares exceeded the estate and were reduced proportionally."
        SettlementKind.RADD -> "Radd: the surplus returned to the prescribed-share heirs."
        SettlementKind.SURPLUS_TO_TREASURY -> "The surplus passes to the public treasury under this school."
    }

    companion object {
        const val DISCLAIMER: String =
            "This report is produced by software from the rules of the school selected above. It is " +
                "not a legal ruling and not a substitute for advice from a qualified scholar or from a " +
                "lawyer in your jurisdiction. Civil probate law may distribute the estate differently " +
                "from this calculation. Check the surviving relatives and the distributable estate " +
                "figure before relying on any of these numbers."
    }
}
