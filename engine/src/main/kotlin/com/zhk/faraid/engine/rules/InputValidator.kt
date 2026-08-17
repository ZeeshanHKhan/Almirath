package com.zhk.faraid.engine.rules

import com.zhk.faraid.core.model.HeirType
import com.zhk.faraid.core.model.InheritanceCase
import com.zhk.faraid.core.model.RuleCode
import com.zhk.faraid.core.model.Sex
import com.zhk.faraid.core.model.ValidationError

/**
 * Rejects cases that cannot exist before any rule runs.
 *
 * Catching contradictions here rather than downstream matters: a case with both a husband and a wife
 * would otherwise produce a confident, completely wrong answer.
 */
class InputValidator {

    fun validate(case: InheritanceCase): List<ValidationError> {
        val errors = mutableListOf<ValidationError>()

        if (case.presentHeirs.isEmpty()) {
            errors += ValidationError(
                RuleCode.NO_ELIGIBLE_HEIRS, null,
                "At least one surviving relative is needed to calculate a distribution.",
            )
        }

        case.heirs.forEach { (heir, count) ->
            if (count < 0) {
                errors += ValidationError(
                    RuleCode.INVALID_HEIR_COUNT, heir,
                    "The number of ${heir.transliteration} cannot be negative.",
                )
            } else if (count > heir.maxCount) {
                errors += ValidationError(
                    RuleCode.INVALID_HEIR_COUNT, heir,
                    "At most ${heir.maxCount} may be recorded for ${heir.transliteration}, but $count were entered.",
                )
            }
        }

        if (case.has(HeirType.HUSBAND) && case.deceasedSex != Sex.FEMALE) {
            errors += ValidationError(
                RuleCode.INVALID_SPOUSE_FOR_SEX, HeirType.HUSBAND,
                "A surviving husband was recorded, but the deceased is recorded as male.",
            )
        }
        if (case.has(HeirType.WIFE) && case.deceasedSex != Sex.MALE) {
            errors += ValidationError(
                RuleCode.INVALID_SPOUSE_FOR_SEX, HeirType.WIFE,
                "A surviving wife was recorded, but the deceased is recorded as female.",
            )
        }
        if (case.has(HeirType.HUSBAND) && case.has(HeirType.WIFE)) {
            errors += ValidationError(
                RuleCode.INVALID_SPOUSE_FOR_SEX, null,
                "A husband and a wife cannot both survive the same person.",
            )
        }

        // A person has one mother and one father; two grandmothers is the maximum this version models.
        listOf(
            HeirType.HUSBAND, HeirType.FATHER, HeirType.MOTHER,
            HeirType.PATERNAL_GRANDFATHER, HeirType.PATERNAL_GRANDMOTHER, HeirType.MATERNAL_GRANDMOTHER,
        ).forEach { unique ->
            if (case.count(unique) > 1) {
                errors += ValidationError(
                    RuleCode.IMPOSSIBLE_ASCENDANT_COMBINATION, unique,
                    "Only one ${unique.transliteration} can survive the deceased.",
                )
            }
        }

        return errors
    }
}
