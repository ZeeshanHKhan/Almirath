package com.zhk.faraid.feature.calculator

import com.zhk.faraid.core.model.HeirType
import com.zhk.faraid.core.model.Sex
import com.zhk.faraid.core.money.Money

/**
 * Whose estate the wizard is filling in.
 *
 * The engine still calculates one person at a time. [BOTH_SPOUSES] is a UI composition: assets
 * are assigned by ownership, then the engine is called once for the man and once for the woman.
 */
enum class EstateSubject {
    MAN,
    WOMAN,
    BOTH_SPOUSES,
}

/** Who owns an asset or owes a debt, used only when [EstateSubject.BOTH_SPOUSES] is selected. */
enum class AssetBelonging {
    MAN,
    WOMAN,
    JOINT,
}

/** Which spouse's relatives a count belongs to, when both estates are being calculated. */
enum class HeirSide {
    MAN,
    WOMAN,
}

val SHARED_DESCENDANTS: Set<HeirType> = setOf(
    HeirType.SON,
    HeirType.DAUGHTER,
    HeirType.SONS_SON,
    HeirType.SONS_DAUGHTER,
)

fun EstateSubject.toSex(): Sex? = when (this) {
    EstateSubject.MAN -> Sex.MALE
    EstateSubject.WOMAN -> Sex.FEMALE
    EstateSubject.BOTH_SPOUSES -> null
}

/**
 * Ownership split for a jointly held amount.
 *
 * This is not inheritance. An odd leftover minor unit goes to the man so the two halves
 * always sum back to the original amount.
 */
fun Money.shareFor(belonging: AssetBelonging, sex: Sex): Money {
    if (isZero) return this
    return when (belonging) {
        AssetBelonging.MAN -> if (sex == Sex.MALE) this else Money.zero(currency)
        AssetBelonging.WOMAN -> if (sex == Sex.FEMALE) this else Money.zero(currency)
        AssetBelonging.JOINT -> {
            val half = minorUnits / 2
            if (sex == Sex.MALE) Money(half + minorUnits % 2, currency) else Money(half, currency)
        }
    }
}
