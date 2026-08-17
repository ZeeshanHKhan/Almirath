# Rule catalog

Generated from `RuleCode` — do not edit by hand. Run `./gradlew generateRuleCatalog`.

Every allocation and every exclusion the app produces names one of these codes.
A reviewer can therefore check a disputed result at the level of the ruling
rather than by reading Kotlin. **78 rules** are implemented.

## Validation (5)

| Code | Rule | Basis |
|---|---|---|
| `INVALID_HEIR_COUNT` | Heir count out of range | Engineering invariant |
| `INVALID_SPOUSE_FOR_SEX` | Spouse type contradicts the deceased's sex | Engineering invariant |
| `INVALID_ESTATE` | Estate value invalid | Engineering invariant |
| `NO_ELIGIBLE_HEIRS` | No eligible heirs supplied | Engineering invariant |
| `IMPOSSIBLE_ASCENDANT_COMBINATION` | Ascendant combination cannot exist | Engineering invariant |

## Blocking (17)

| Code | Rule | Basis |
|---|---|---|
| `BLOCK_SONS_SON_BY_SON` | A son excludes the son's son | Consensus: the nearer descendant excludes the more remote |
| `BLOCK_SONS_DAUGHTER_BY_SON` | A son excludes the son's daughter | Consensus: the nearer descendant excludes the more remote |
| `BLOCK_SONS_DAUGHTER_BY_TWO_DAUGHTERS` | Two or more daughters exhaust the two thirds and exclude the son's daughters | Consensus of the four schools |
| `BLOCK_GRANDFATHER_BY_FATHER` | The father excludes the paternal grandfather | Consensus: the nearer ascendant excludes the more remote |
| `BLOCK_GRANDMOTHER_BY_MOTHER` | The mother excludes every grandmother | Consensus of the four schools |
| `BLOCK_PATERNAL_GRANDMOTHER_BY_FATHER` | The father excludes his own mother, the paternal grandmother | Position of Hanafi, Maliki and Shafi'i; the Hanbali school lets her inherit with him |
| `BLOCK_MATERNAL_SIBLINGS_BY_DESCENDANT` | Any inheriting descendant excludes the maternal siblings | Qur'an 4:12: maternal siblings inherit only in kalālah |
| `BLOCK_MATERNAL_SIBLINGS_BY_MALE_ASCENDANT` | The father or paternal grandfather excludes the maternal siblings | Qur'an 4:12: maternal siblings inherit only in kalālah |
| `BLOCK_SIBLINGS_BY_MALE_DESCENDANT` | A son or son's son excludes all siblings | Qur'an 4:176: siblings inherit only in kalālah |
| `BLOCK_SIBLINGS_BY_FATHER` | The father excludes all siblings | Consensus of the four schools |
| `BLOCK_SIBLINGS_BY_GRANDFATHER` | The paternal grandfather excludes all full and paternal siblings | Position of Abu Hanifa; the other three schools have him share with them instead |
| `BLOCK_PATERNAL_SIBLINGS_BY_FULL_BROTHER` | A full brother excludes the paternal siblings | Consensus: the stronger agnatic tie excludes the weaker |
| `BLOCK_PATERNAL_SISTER_BY_TWO_FULL_SISTERS` | Two or more full sisters exhaust the two thirds and exclude the paternal sisters | Consensus of the four schools |
| `BLOCK_PATERNAL_SIBLINGS_BY_FULL_SISTER_RESIDUARY` | A full sister who has become ʿaṣabah alongside daughters excludes the paternal siblings | Consensus of the four schools |
| `BLOCK_AGNATE_BY_NEARER_AGNATE` | A nearer agnate excludes every more remote agnate | Sunnah: 'what remains goes to the nearest male relative' |
| `BLOCK_COLLATERAL_BY_MALE_DESCENDANT` | A son or son's son excludes nephews, uncles and cousins | Sunnah: 'what remains goes to the nearest male relative' |
| `BLOCK_COLLATERAL_BY_MALE_ASCENDANT` | The father or paternal grandfather excludes nephews, uncles and cousins | Sunnah: 'what remains goes to the nearest male relative' |

## Fixed share (25)

| Code | Rule | Basis |
|---|---|---|
| `HUSBAND_HALF_NO_DESCENDANT` | Husband takes one half when there is no inheriting descendant | Qur'an 4:12 |
| `HUSBAND_QUARTER_WITH_DESCENDANT` | Husband takes one quarter when an inheriting descendant survives | Qur'an 4:12 |
| `WIFE_QUARTER_NO_DESCENDANT` | Wife or wives take one quarter collectively when there is no inheriting descendant | Qur'an 4:12 |
| `WIFE_EIGHTH_WITH_DESCENDANT` | Wife or wives take one eighth collectively when an inheriting descendant survives | Qur'an 4:12 |
| `FATHER_SIXTH_WITH_MALE_DESCENDANT` | Father takes one sixth when a male descendant survives | Qur'an 4:11 |
| `FATHER_SIXTH_PLUS_RESIDUE` | Father takes one sixth as a prescribed share and also any residue when only female descendants survive | Qur'an 4:11; Consensus of the four schools |
| `MOTHER_SIXTH_WITH_DESCENDANT` | Mother takes one sixth when an inheriting descendant survives | Qur'an 4:11 |
| `MOTHER_SIXTH_WITH_SIBLINGS` | Mother takes one sixth when two or more siblings of the deceased survive | Qur'an 4:11; Consensus of the four schools on 'two or more' |
| `MOTHER_THIRD` | Mother takes one third when no descendant and fewer than two siblings survive | Qur'an 4:11 |
| `GRANDFATHER_SIXTH_WITH_MALE_DESCENDANT` | Paternal grandfather takes one sixth when a male descendant survives | Juristic reasoning: grandfather stands in the father's place |
| `GRANDFATHER_SIXTH_PLUS_RESIDUE` | Paternal grandfather takes one sixth and any residue when only female descendants survive | Juristic reasoning: grandfather stands in the father's place |
| `GRANDMOTHER_SIXTH` | A surviving grandmother takes one sixth | Sunnah: report of al-Mughīrah ibn Shuʿbah |
| `GRANDMOTHERS_SHARE_SIXTH` | Two surviving grandmothers share one sixth equally | Sunnah: report of al-Mughīrah ibn Shuʿbah |
| `DAUGHTER_HALF_SINGLE` | A single daughter with no son takes one half | Qur'an 4:11 |
| `DAUGHTERS_TWO_THIRDS` | Two or more daughters with no son take two thirds collectively | Qur'an 4:11 |
| `SONS_DAUGHTER_HALF_SINGLE` | A single son's daughter takes one half when no child of the deceased survives | Juristic reasoning by analogy to the daughter |
| `SONS_DAUGHTERS_TWO_THIRDS` | Two or more son's daughters take two thirds collectively when no child of the deceased survives | Juristic reasoning by analogy to the daughter |
| `SONS_DAUGHTER_SIXTH_COMPLETION` | Son's daughters take one sixth to complete two thirds alongside a single daughter | Sunnah: ruling of Ibn Masʿūd, adopted by the four schools |
| `MATERNAL_SIBLING_SIXTH` | A single maternal sibling takes one sixth | Qur'an 4:12 |
| `MATERNAL_SIBLINGS_THIRD` | Two or more maternal siblings share one third equally, male and female alike | Qur'an 4:12 |
| `FULL_SISTER_HALF_SINGLE` | A single full sister takes one half in kalālah | Qur'an 4:176 |
| `FULL_SISTERS_TWO_THIRDS` | Two or more full sisters take two thirds collectively in kalālah | Qur'an 4:176 |
| `PATERNAL_SISTER_HALF_SINGLE` | A single paternal sister takes one half when no full sibling survives | Qur'an 4:176; Juristic reasoning by analogy to the full sister |
| `PATERNAL_SISTERS_TWO_THIRDS` | Two or more paternal sisters take two thirds collectively when no full sibling survives | Qur'an 4:176; Juristic reasoning by analogy to the full sister |
| `PATERNAL_SISTER_SIXTH_COMPLETION` | Paternal sisters take one sixth to complete two thirds alongside a single full sister | Juristic reasoning by analogy to the son's daughter with a daughter |

## Residuary (15)

| Code | Rule | Basis |
|---|---|---|
| `FATHER_RESIDUARY_NO_DESCENDANT` | Father takes the residue when no descendant survives | Qur'an 4:11 |
| `GRANDFATHER_RESIDUARY_NO_DESCENDANT` | Paternal grandfather takes the residue when no descendant survives | Juristic reasoning: grandfather stands in the father's place |
| `SON_RESIDUARY` | Sons take the residue as ʿaṣabah by themselves | Qur'an 4:11 |
| `CHILDREN_RESIDUARY_TWO_TO_ONE` | Sons and daughters take the residue together, the male receiving the share of two females | Qur'an 4:11 |
| `SONS_SON_RESIDUARY` | Son's sons take the residue as ʿaṣabah by themselves | Juristic reasoning by analogy to the son |
| `SONS_DESCENDANTS_RESIDUARY_TWO_TO_ONE` | Son's sons and son's daughters take the residue together at two to one | Juristic reasoning by analogy to the son and daughter |
| `FULL_SIBLINGS_RESIDUARY_TWO_TO_ONE` | Full brothers and sisters take the residue together at two to one | Qur'an 4:176 |
| `FULL_BROTHER_RESIDUARY` | Full brothers take the residue as ʿaṣabah by themselves | Qur'an 4:176 |
| `FULL_SISTER_RESIDUARY_WITH_DESCENDANTS` | Full sisters become ʿaṣabah alongside daughters or son's daughters and take the residue | Sunnah: ruling of Ibn Masʿūd; consensus of the four schools |
| `PATERNAL_SIBLINGS_RESIDUARY_TWO_TO_ONE` | Paternal brothers and sisters take the residue together at two to one | Juristic reasoning by analogy to full siblings |
| `PATERNAL_BROTHER_RESIDUARY` | Paternal brothers take the residue as ʿaṣabah by themselves | Juristic reasoning by analogy to full siblings |
| `PATERNAL_SISTER_RESIDUARY_WITH_DESCENDANTS` | Paternal sisters become ʿaṣabah alongside daughters or son's daughters | Juristic reasoning by analogy to the full sister |
| `NEPHEW_RESIDUARY` | A brother's son takes the residue as the nearest agnate | Sunnah: 'give the shares to those entitled, what remains goes to the nearest male' |
| `UNCLE_RESIDUARY` | A paternal uncle takes the residue as the nearest agnate | Sunnah: 'give the shares to those entitled, what remains goes to the nearest male' |
| `COUSIN_RESIDUARY` | A paternal uncle's son takes the residue as the nearest agnate | Sunnah: 'give the shares to those entitled, what remains goes to the nearest male' |

## Settlement (8)

| Code | Rule | Basis |
|---|---|---|
| `AWL_APPLIED` | ʿAwl: prescribed shares exceed the estate, so the common denominator is increased and every share is reduced proportionally | Ruling of ʿUmar ibn al-Khaṭṭāb, adopted by the four schools |
| `RADD_APPLIED` | Radd: the surplus returns proportionally to the prescribed-share heirs | Position of Hanafi and Hanbali |
| `RADD_EXCLUDES_SPOUSE` | A spouse does not participate in radd | Position of Hanafi and Hanbali |
| `RADD_TO_SPOUSE_AS_SOLE_HEIR` | The surplus returns to the surviving spouse because no other heir exists | Later Hanafi practice and codified law in several jurisdictions; requires local confirmation |
| `SURPLUS_TO_TREASURY` | The surplus passes to the public treasury rather than returning to the heirs | Classical position of Maliki and Shafi'i |
| `RESIDUE_TO_RESIDUARY` | The remainder after prescribed shares passes to the residuary heirs | Qur'an 4:11; Sunnah |
| `SHARES_EXACTLY_COMPLETE` | The prescribed shares exactly exhaust the estate | Engineering invariant |
| `NO_RESIDUE_REMAINING` | A residuary heir survives but the prescribed shares left nothing to distribute | Engineering invariant |

## Special case (8)

| Code | Rule | Basis |
|---|---|---|
| `MOTHER_THIRD_OF_REMAINDER` | ʿUmariyyatayn: mother takes one third of what remains after the spouse's share | Qur'an 4:11; Ruling of ʿUmar ibn al-Khaṭṭāb, adopted by the four schools |
| `GRANDFATHER_MUQASAMA` | Grandfather divides with the siblings as though he were a brother | Position of Maliki, Shafi'i and Hanbali; and of Abu Yusuf and Muhammad |
| `GRANDFATHER_THIRD_WITH_SIBLINGS` | Grandfather takes one third of the estate as more favourable than dividing with the siblings | Position of Maliki, Shafi'i and Hanbali |
| `GRANDFATHER_SIXTH_WITH_SIBLINGS` | Grandfather takes one sixth as a floor when dividing with the siblings would give him less | Position of Maliki, Shafi'i and Hanbali |
| `AKDARIYYA_APPLIED` | Al-Akdariyyah: husband, mother, grandfather and one full sister — the sister's half is assigned, then she and the grandfather pool their shares and divide two to one | Ruling attributed to Zayd ibn Thābit; followed by Maliki, Shafi'i and Hanbali |
| `SIBLINGS_RESIDUE_WITH_GRANDFATHER` | Siblings divide the remainder left after the grandfather has taken his more favourable option | Position of Maliki, Shafi'i and Hanbali |
| `MUSHTARAKA_APPLIED` | Al-Mushtarakah: full brothers join the maternal siblings in their one third | Position of Maliki and Shafi'i |
| `MUSHTARAKA_NOT_APPLIED` | Al-Ḥimāriyyah: the prescribed shares exhaust the estate and the full brothers receive nothing | Position of Hanafi and Hanbali |

## Cases the engine refuses to answer

These return `RequiresScholarReview` instead of a number.

| Code | Situation | What to do |
|---|---|---|
| `DEEPER_AGNATIC_DESCENDANT` | Descendants beyond the son's son | This version models descendants down to the son's son and son's daughter. Great-grandchildren through sons require a scholar-reviewed extension. |
| `DISTANT_KINDRED_REQUIRED` | Estate would pass to distant kindred (dhawū al-arḥām) | No prescribed-share or agnatic heir survives. Distribution among distant kindred is not implemented in this version and must be referred to a qualified scholar. |
| `TREASURY_DISPOSITION` | Surplus would pass to the public treasury | The selected school does not return the surplus to the heirs. Where no functioning bayt al-māl exists, contemporary scholars differ on the correct disposal; refer this case for a ruling. |
| `NO_HEIR_AT_ALL` | No surviving heir is recognised by this rule set | The estate has no heir under the selected school. This requires a ruling on charitable or state disposition. |
| `GRANDFATHER_WITH_MIXED_SIBLINGS` | Grandfather together with both full and paternal siblings | When the paternal grandfather coexists with full siblings *and* paternal siblings, the schools that let him share apply al-muʿāddah: the paternal siblings are counted against him in the division and then hand their portion to the full siblings. The variants are not implemented in this version; refer this case for a ruling. |
| `GRANDFATHER_WITH_SIBLINGS_AND_DESCENDANT` | Grandfather together with siblings and a female descendant | The grandfather takes a prescribed sixth because of the descendant, while the sisters simultaneously become residuaries alongside her. The interaction of the two rules is contested; refer this case for a ruling. |
| `MULTIPLE_GRANDMOTHER_LINES` | More than two grandmother lines supplied | The schools differ on how many grandmothers inherit and through which lines. Refer this case for a ruling. |

## Golden corpus

**55 cases**, asserted across **188 school combinations**.

| ID | Case | Schools | Expected |
|---|---|---|---|
| G-001 | Husband with a full brother — the husband's one half in the absence of descendants | Hanafi, Maliki, Shafi'i, Hanbali | Zawj 1/2, Akh shaqiq 1/2 · RESIDUE_DISTRIBUTED |
| G-002 | Husband with a son — the descendant halves the husband's share to one quarter | Hanafi, Maliki, Shafi'i, Hanbali | Zawj 1/4, Ibn 3/4 · RESIDUE_DISTRIBUTED |
| G-003 | Wife with a full brother — the wife's one quarter in the absence of descendants | Hanafi, Maliki, Shafi'i, Hanbali | Zawjah 1/4, Akh shaqiq 3/4 · RESIDUE_DISTRIBUTED |
| G-004 | Wife with a son — the wife's share drops to one eighth | Hanafi, Maliki, Shafi'i, Hanbali | Zawjah 1/8, Ibn 7/8 · RESIDUE_DISTRIBUTED |
| G-005 | Two wives with two sons — co-wives divide the single one eighth between them | Hanafi, Maliki, Shafi'i, Hanbali | Zawjah 1/8, Ibn 7/8 · RESIDUE_DISTRIBUTED |
| G-010 | One daughter with a full brother — she takes one half, he takes the remainder | Hanafi, Maliki, Shafi'i, Hanbali | Bint 1/2, Akh shaqiq 1/2 · RESIDUE_DISTRIBUTED |
| G-011 | Three daughters with a full brother — the daughters share two thirds | Hanafi, Maliki, Shafi'i, Hanbali | Bint 2/3, Akh shaqiq 1/3 · RESIDUE_DISTRIBUTED |
| G-012 | One son and one daughter — taʿṣīb at two to one | Hanafi, Maliki, Shafi'i, Hanbali | Ibn 2/3, Bint 1/3 · RESIDUE_DISTRIBUTED |
| G-013 | Two sons and three daughters — seven equal parts, two to each son | Hanafi, Maliki, Shafi'i, Hanbali | Ibn 4/7, Bint 3/7 · RESIDUE_DISTRIBUTED |
| G-020 | Father with a son — the father takes his prescribed one sixth only | Hanafi, Maliki, Shafi'i, Hanbali | Ab 1/6, Ibn 5/6 · RESIDUE_DISTRIBUTED |
| G-021 | Father with one daughter — one sixth as a prescribed share plus the remainder | Hanafi, Maliki, Shafi'i, Hanbali | Ab 1/2, Bint 1/2 · RESIDUE_DISTRIBUTED |
| G-022 | Mother and father alone — she takes one third, he takes the rest | Hanafi, Maliki, Shafi'i, Hanbali | Ab 2/3, Umm 1/3 · RESIDUE_DISTRIBUTED |
| G-023 | Mother with two full brothers — two siblings reduce her to one sixth | Hanafi, Maliki, Shafi'i, Hanbali | Umm 1/6, Akh shaqiq 5/6 · RESIDUE_DISTRIBUTED |
| G-030 | ʿUmariyyatayn, first case: husband, mother and father | Hanafi, Maliki, Shafi'i, Hanbali | Zawj 1/2, Ab 1/3, Umm 1/6 · RESIDUE_DISTRIBUTED |
| G-031 | ʿUmariyyatayn, second case: wife, mother and father | Hanafi, Maliki, Shafi'i, Hanbali | Zawjah 1/4, Ab 1/2, Umm 1/4 · RESIDUE_DISTRIBUTED |
| G-040 | Paternal grandfather with a son — he stands in the father's place for the one sixth | Hanafi, Maliki, Shafi'i, Hanbali | Jadd 1/6, Ibn 5/6 · RESIDUE_DISTRIBUTED |
| G-041 | Both grandmothers with a son — they divide the single one sixth | Hanafi, Maliki, Shafi'i, Hanbali | Jaddah li-ab 1/12, Jaddah li-umm 1/12, Ibn 5/6 · RESIDUE_DISTRIBUTED |
| G-042 | Mother with a maternal grandmother and a son — the mother excludes the grandmother | Hanafi, Maliki, Shafi'i, Hanbali | Umm 1/6, Ibn 5/6 · RESIDUE_DISTRIBUTED |
| G-043a | Father with his own mother — three schools exclude her | Hanafi, Maliki, Shafi'i | Ab 1 · RESIDUE_DISTRIBUTED |
| G-043b | Father with his own mother — the Hanbali school lets her take her one sixth | Hanbali | Ab 5/6, Jaddah li-ab 1/6 · RESIDUE_DISTRIBUTED |
| G-050 | One daughter and a son's daughter — the one sixth that completes two thirds | Hanafi, Maliki, Shafi'i, Hanbali | Bint 1/2, Bint al-ibn 1/6, Akh shaqiq 1/3 · RESIDUE_DISTRIBUTED |
| G-051 | Two daughters exclude the son's daughter when no son's son survives | Hanafi, Maliki, Shafi'i, Hanbali | Bint 2/3, Akh shaqiq 1/3 · RESIDUE_DISTRIBUTED |
| G-052 | A son's son rescues the son's daughter from exclusion by two daughters | Hanafi, Maliki, Shafi'i, Hanbali | Bint 2/3, Ibn al-ibn 2/9, Bint al-ibn 1/9 · RESIDUE_DISTRIBUTED |
| G-060 | One maternal brother with a full brother — one sixth against five sixths | Hanafi, Maliki, Shafi'i, Hanbali | Akh li-umm 1/6, Akh shaqiq 5/6 · RESIDUE_DISTRIBUTED |
| G-061 | Three maternal siblings share one third equally, brothers and sisters alike | Hanafi, Maliki, Shafi'i, Hanbali | Akh li-umm 2/9, Ukht li-umm 1/9, Akh shaqiq 2/3 · RESIDUE_DISTRIBUTED |
| G-062 | Husband, mother and one maternal sister — the shares come to exactly one | Hanafi, Maliki, Shafi'i, Hanbali | Zawj 1/2, Umm 1/3, Ukht li-umm 1/6 · EXACT |
| G-063 | A son excludes the maternal siblings entirely | Hanafi, Maliki, Shafi'i, Hanbali | Ibn 1 · RESIDUE_DISTRIBUTED |
| G-071 | Two full sisters with a paternal brother and sister — the brother pulls his sister in | Hanafi, Maliki, Shafi'i, Hanbali | Ukht shaqiqah 2/3, Akh li-ab 2/9, Ukht li-ab 1/9 · RESIDUE_DISTRIBUTED |
| G-072 | One daughter and one full sister — ʿaṣabah maʿa al-ghayr | Hanafi, Maliki, Shafi'i, Hanbali | Bint 1/2, Ukht shaqiqah 1/2 · RESIDUE_DISTRIBUTED |
| G-073 | A full sister made residuary by a daughter excludes the paternal brother | Hanafi, Maliki, Shafi'i, Hanbali | Bint 1/2, Ukht shaqiqah 1/2 · RESIDUE_DISTRIBUTED |
| G-080 | A son excludes the son's son and every sibling | Hanafi, Maliki, Shafi'i, Hanbali | Ibn 1 · RESIDUE_DISTRIBUTED |
| G-081 | The father excludes the paternal grandfather | Hanafi, Maliki, Shafi'i, Hanbali | Ab 1/6, Ibn 5/6 · RESIDUE_DISTRIBUTED |
| G-082 | A full paternal uncle excludes the paternal-only uncle | Hanafi, Maliki, Shafi'i, Hanbali | ʿAmm shaqiq 1 · RESIDUE_DISTRIBUTED |
| G-083 | A brother's son takes the residue after the wife's share | Hanafi, Maliki, Shafi'i, Hanbali | Zawjah 1/4, Ibn al-akh al-shaqiq 3/4 · RESIDUE_DISTRIBUTED |
| G-090 | ʿAwl from six to seven: husband and two full sisters | Hanafi, Maliki, Shafi'i, Hanbali | Zawj 3/7, Ukht shaqiqah 4/7 · AWL |
| G-091 | ʿAwl from six to eight: husband, mother and two full sisters | Hanafi, Maliki, Shafi'i, Hanbali | Zawj 3/8, Umm 1/8, Ukht shaqiqah 1/2 · AWL |
| G-092 | ʿAwl from twelve to fifteen: husband, two daughters, mother and father | Hanafi, Maliki, Shafi'i, Hanbali | Zawj 1/5, Ab 2/15, Umm 2/15, Bint 8/15 · AWL |
| G-100a | Radd: mother and one daughter, surplus returned in proportion | Hanafi, Hanbali | Umm 1/4, Bint 3/4 · RADD |
| G-100b | No radd: the same case sends the surplus to the treasury | Maliki, Shafi'i | Umm 1/6, Bint 1/2, treasury 1/3 · SURPLUS_TO_TREASURY |
| G-101a | Radd never reaches the spouse: husband with a son's daughter | Hanafi, Hanbali | Zawj 1/4, Bint al-ibn 3/4 · RADD |
| G-102a | A sole surviving wife takes the whole estate under later Hanafi practice | Hanafi | Zawjah 1 · RADD |
| G-102b | A sole surviving wife keeps only her quarter under the other three schools | Maliki, Shafi'i, Hanbali | Zawjah 1/4, treasury 3/4 · SURPLUS_TO_TREASURY |
| G-103a | Radd between two sisters: one full and one paternal | Hanafi, Hanbali | Ukht shaqiqah 3/4, Ukht li-ab 1/4 · RADD |
| G-110a | Al-Ḥimāriyyah: the full brother receives nothing | Hanafi, Hanbali | Zawj 1/2, Umm 1/6, Akh li-umm 1/3 · EXACT |
| G-110b | Al-Mushtarakah: the full brother joins the maternal siblings in their third | Maliki, Shafi'i | Zawj 1/2, Umm 1/6, Akh li-umm 2/9, Akh shaqiq 1/9 · EXACT |
| G-120a | Grandfather and one full sister — the Hanafi school excludes her | Hanafi | Jadd 1 · RESIDUE_DISTRIBUTED |
| G-120b | Grandfather and one full sister — muqāsamah gives him two thirds | Maliki, Shafi'i, Hanbali | Jadd 2/3, Ukht shaqiqah 1/3 · EXACT |
| G-121 | Husband, grandfather and one full sister — one third of the remainder wins | Maliki, Shafi'i, Hanbali | Zawj 1/2, Jadd 1/3, Ukht shaqiqah 1/6 · EXACT |
| G-122a | Al-Akdariyyah — base twenty-seven | Maliki, Shafi'i, Hanbali | Zawj 1/3, Umm 2/9, Jadd 8/27, Ukht shaqiqah 4/27 · EXACT |
| G-122b | The same heirs under the Hanafi school — the sister is simply excluded | Hanafi | Zawj 1/2, Umm 1/3, Jadd 1/6 · RESIDUE_DISTRIBUTED |
| G-123 | Husband, mother, grandfather and three full brothers — the one sixth floor wins | Maliki, Shafi'i, Hanbali | Zawj 1/2, Umm 1/6, Jadd 1/6, Akh shaqiq 1/6 · EXACT |
| G-124 | Grandfather with both full and paternal brothers — refused pending review | Maliki, Shafi'i, Hanbali | refused: GRANDFATHER_WITH_MIXED_SIBLINGS |
| G-125 | Five full sisters with the grandfather — one third caps the sisters at two thirds | Maliki, Shafi'i, Hanbali | Jadd 1/3, Ukht shaqiqah 2/3 · EXACT |
| G-140 | Three sons dividing an amount that does not divide by three | Hanafi, Maliki, Shafi'i, Hanbali | Ibn 1 · RESIDUE_DISTRIBUTED |
| G-141 | ʿAwl over sevenths against a decimal estate | Hanafi, Maliki, Shafi'i, Hanbali | Zawj 3/7, Ukht shaqiqah 4/7 · AWL |
