# Where the four schools differ

This is the document that made a four-school app affordable to build.

The obvious way to support Hanafi, Maliki, Shafi'i and Hanbali is four rule sets. That is four times
the code, four times the golden corpus, and four times the scholar review — and it is unnecessary,
because the schools agree on the overwhelming majority of the rule surface. Every prescribed
fraction in Qur'an 4:11, 4:12 and 4:176 is identical across all four. The exclusion chain is
identical. ʿAwl is identical. The two-to-one weighting is identical. The ʿUmariyyatayn treatment is
identical.

So this project implements **one shared rule set plus six policy flags**. The property test
`madhhabAgreement` keeps that claim honest: it generates thousands of random families and asserts
that the four schools return identical distributions in the clear majority of them. If a policy flag
ever leaks into a rule that should be common, that ratio collapses and the test fails.

## The six divergence points

| # | Question | Hanafi | Maliki | Shafi'i | Hanbali |
|---|---|---|---|---|---|
| 1 | Grandfather competing with brothers and sisters | He excludes them entirely (Abu Hanifa) | He shares with them | He shares with them | He shares with them |
| 2 | Surplus when nobody takes the remainder | Returns to the prescribed-share heirs | Passes to the public treasury | Passes to the public treasury | Returns to the prescribed-share heirs |
| 3 | Surplus when only a spouse survives | Returns to the spouse (later practice) | Treasury | Treasury | Treasury — no return to a spouse |
| 4 | Al-Mushtarakah / al-Ḥimāriyyah | Full brothers get nothing | They share the maternal third | They share the maternal third | Full brothers get nothing |
| 5 | Does the father exclude his own mother? | Yes | Yes | Yes | **No** — she takes her sixth beside him |
| 6 | Do distant kindred inherit? | Yes | No (classical) | No (classical) | Yes |

These are the `RuleSetPolicy` fields, one for one. Nothing else in the engine branches on the school.

## Why each one matters in code

**1. The grandfather with siblings** is the largest and is the one the source chart flags in red.
Under Abu Hanifa the grandfather stands entirely in the father's place, so `BlockingResolver`
excludes every full and paternal sibling and the calculation proceeds normally. Under the other three
the grandfather takes whichever of three options leaves him best off — dividing with the siblings as
though he were one more brother, one third of the remainder, or one sixth of the whole estate — and
`GrandfatherSiblingResolver` computes all three and takes the maximum. Taking the maximum is not a
shortcut; it reproduces the classical answers exactly, including the way the one-third option
naturally caps the sisters at their two-thirds ceiling once there are five or more of them
(golden case G-125).

**2 and 3. Radd.** With the Hanafi and Hanbali flag the surplus is scaled back into the
prescribed-share heirs in proportion, with the spouse deliberately excluded from that scaling. With
the Maliki and Shafi'i flag the engine returns a `SURPLUS_TO_TREASURY` settlement carrying an explicit
treasury share, and the results screen names it rather than pretending the estate was fully
distributed. Case 3 is a genuinely modern question: later Hanafi practice and several codified
national laws give the lone surviving spouse the whole estate. That is encoded as its own flag
(`raddToSpouseWhenSoleHeir`) rather than folded into the radd flag, because it is a different
argument and a reviewer may want to set it differently for a particular jurisdiction.

**4. Al-Mushtarakah** ("the shared case", also called al-Ḥimāriyyah, "the donkey case"). A husband, a
mother, two or more maternal siblings and a full brother. The prescribed shares — a half, a sixth and
a third — consume the entire estate, so the full brothers, who are the closest male relatives of all,
receive nothing at all. Hanafi and Hanbali apply the rule as written. Maliki and Shafi'i let the full
brothers join the maternal siblings in their third, shared equally per head with no doubling for the
males. Golden cases G-110a and G-110b are the same family under both readings.

**5. The father and the paternal grandmother.** Three schools hold that a son excludes his own
mother. The Hanbali school, following the practice reported from Zayd ibn Thābit, lets her take her
sixth alongside him. This is the dashed line on the source chart between FATHER and GRANDMOTHER
PATERNAL. Golden cases G-043a and G-043b.

**6. Distant kindred.** Not reachable in this version — every relative the app models is either a
prescribed-share heir or an agnate — so the flag exists, is honoured by the settlement code, and is
covered by a `RequiresScholarReview` path rather than by a distribution.

## What no school settles, and what the app does about it

Three configurations return `RequiresScholarReview` rather than a number:

- **`GRANDFATHER_WITH_MIXED_SIBLINGS`** — the grandfather with full *and* paternal siblings together.
  The sharing schools apply *al-muʿāddah*: the paternal siblings are counted against the grandfather
  in the division and then hand their portion to the full siblings. The variants differ and the
  difference is material. For a grandfather with one full and one paternal brother, ignoring
  muʿāddah gives the grandfather one half; counting it gives him one third. The engine deliberately
  inspects who *survives* rather than who survived exclusion here, precisely so that a paternal
  brother who has been excluded by his full brother still triggers the refusal.
- **`GRANDFATHER_WITH_SIBLINGS_AND_DESCENDANT`** — the grandfather takes a prescribed sixth because of
  a female descendant while the sisters simultaneously become residuaries alongside her. The
  interaction of the two rules is contested.
- **`DEEPER_AGNATIC_DESCENDANT`** — great-grandchildren through sons, which this version does not
  model.

**Al-Akdariyyah** is implemented rather than refused, because the sharing schools settle it the same
way. Husband, mother, grandfather and one sister: the sister is uniquely given her prescribed half,
the base of six is raised to nine by ʿawl, and the grandfather and sister then pool their portions
and divide two to one — reaching the classical base of twenty-seven, nine to the husband, six to the
mother, eight to the grandfather and four to the sister. Golden case G-122a, with G-122b showing the
same family under the Hanafi reading where the sister is simply excluded.

## Before you ship

Every position in the table above needs sign-off from your rule-domain reviewer, item by item, using
`docs/rule-catalog.md` and the golden corpus as the review packet. Two in particular deserve a direct
conversation rather than a nod:

- **Row 3** encodes a modern practice, not a classical text. Confirm it against the law of the
  jurisdiction you are shipping into.
- **Rows 2 and 6** produce a treasury outcome that has no functioning recipient in most countries
  today. Contemporary Maliki and Shafi'i muftis frequently apply radd for exactly this reason. If
  your reviewer wants that, it is a one-line change to `RuleSetPolicy.MALIKI` and `SHAFII` — and it
  should be made there, as a reviewed policy change, never by patching a resolver.
