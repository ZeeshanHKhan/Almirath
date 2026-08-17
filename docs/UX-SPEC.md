# UX specification

## The one thing that shapes every decision here

This app is opened by someone whose relative has just died.

They are tired, they are probably in a room with other family members, and there is a decent chance
someone in that room is going to disagree with the number on the screen. Every choice below follows
from that. It is why the flow is a wizard rather than a dense form, why nothing financial appears on
the home screen, why every share carries a "why", and why a relative who inherits nothing is listed
by name with the reason instead of quietly disappearing from the results.

A calculator that is merely correct will lose an argument in that room. A calculator that can show
its reasoning will end it.

---

## 1. Flow

```
Home
 ├── New calculation ──► Deceased ──► Estate ──► Closest family ──┬─► Other relatives ─┐
 │                          ▲           ▲              ▲          │  (skipped when a   │
 │                          └───────────┴──────────────┴──────────┤   son or father    │
 │                                   (edit from Review)           │   is present)      │
 │                                                                └────────┬───────────┘
 │                                                                         ▼
 │                                                                      Review
 │                                                                         │
 │                                                          ┌──────────────┴──────────────┐
 │                                                          ▼              ▼              ▼
 │                                                      Results     Needs a scholar    Invalid
 │                                                          │
 │                                                 ┌────────┼────────┬──────────┐
 │                                                 ▼        ▼        ▼          ▼
 │                                            Who gets  Who gets   Trace     Save /
 │                                              what     nothing            Share
 ├── Saved calculations ──► reopen a saved result (read-only, with its original rule set)
 ├── Learn ──► six plain-language topics
 └── Settings ──► school · currency · language · trace · delete everything
```

**Five steps, never more.** The extended-relatives step is skipped outright when a son or a father
has been recorded, because either of them excludes every uncle, nephew and cousin. Eleven questions
whose answers cannot change the outcome are eleven chances to give up.

---

## 2. Screen by screen

### Home

| Element | Content | Why |
|---|---|---|
| Header card | "Islamic inheritance shares" + one-line promise | Sets expectation: exact, explained, honest about disagreement |
| Four actions | New calculation · Saved · Learn · Settings | Flat, no nesting |
| Footer | "This app calculates. It does not rule." | The disclaimer belongs at the start, not buried in a menu |

**No estate figures, no saved-case previews, no recent activity.** Someone may be looking over the
user's shoulder. Nothing financial is readable until they choose to open it.

### Step 1 — Deceased

Two questions. Man or woman, and which school.

The sex question is framed by its consequence: *"This decides whether we ask about a wife or a
husband, and nothing else."* Users are wary of being asked a person's sex without a reason; giving
the reason costs one line.

School selection sits here rather than in Settings because it changes the answer. Burying a
consequential choice in a settings screen is how users end up with a distribution computed under a
school they do not follow. The four cards show the English and Arabic names; the differences are
explained on the results screen, at the moment they actually bite.

### Step 2 — Estate

One field, and one sentence of framing that matters more than the field:

> Enter the amount remaining after funeral costs, outstanding debts and any bequest have already been
> paid. The calculator divides only what is left.

This is the single most common way to get a wrong answer with a correct engine. It is stated on the
screen where the number is typed, not in a help page.

- Decimal keyboard, live validation, no silent rounding.
- More decimal places than the currency supports is an **error**, not a rounding — the message says
  so. Kuwaiti dinar has three; yen has none.
- Zero is allowed and encouraged: *"You can leave this at zero to see the fractions only."* Plenty of
  users want the shares before they know the value, and refusing them is pointless.

### Step 3 — Closest family

Grouped: spouse · parents · children · grandchildren through a son.

Two pieces of plain language pull their weight here:

- Under Wives: *"Co-wives share one single portion between them."* Users routinely assume each wife
  gets a full eighth.
- Under grandchildren: *"Only the children of a son who has died before the deceased. Children of a
  daughter do not inherit under these rules."* This surprises people, and it is far better to say it
  while they are entering data than to have them discover it in the results.

**Stepper controls, not a keyboard.** Nobody has forty sons. A numeric field invites a typo in
exactly the place where a typo silently changes everyone's share.

### Step 4 — Other relatives (conditional)

Grandparents · siblings by three kinds · nephews, uncles and cousins.

The three sibling kinds are the hardest thing in the whole flow for a non-specialist. They are
labelled by their relationship rather than by jargon — "Half-brothers (same father)" beats "paternal
brothers" — with the Arabic term shown underneath for users who know it.

### Step 5 — Review

Everything on one screen, in three tappable cards. Tapping any card returns to that step. No user
should ever have to press Back four times to fix a typo.

The disclaimer is repeated immediately above the Calculate button, where it is read.

### Results

The order is deliberate:

1. **Settlement banner** — what kind of case this turned out to be, in plain words. "ʿAwl was applied
   — every share was reduced proportionally." This pre-empts the objection *"but a half plus two
   thirds isn't right"* before the user reaches the numbers.
2. **Who receives what** — one card per class of relative: exact fraction, percentage, amount, a
   share bar, and per-person amounts when there is more than one. Tapping the card reveals the reason
   and the rules that produced it, with sources.
3. **Public treasury**, when the school sends a surplus there — shown as a line item, never silently
   absorbed.
4. **Relatives who receive nothing** — every excluded relative by name, who excluded them, and why.
5. **Totals** — sum of shares, common denominator, minor units allocated against the estate. This is
   the block that ends arguments.
6. **Trace**, when enabled — every engine step in order with its rule code.

Three details worth calling out:

- **Fractions are primary, decimals are secondary.** "1/6" then "16.67%". The fraction is the ruling;
  the percentage is a convenience.
- **When people in one class differ by a minor unit, say so.** Three heirs dividing 100 cents get 34,
  33, 33 and the screen explains why. Users notice, and an unexplained difference reads as a bug.
- **When ʿawl or radd changed a share, show both.** "Originally 1/2, adjusted to 3/7."

### Needs a scholar

Not an error state. A distinct, calm screen that names the situation, explains what is contested, and
says plainly:

> The app will not guess at a distribution the scholars of this school settle in more than one way.

Refusing to answer is a feature and should be presented as one. Every alternative — picking a
position silently, or averaging — is worse.

### Saved calculations

Label, school, relative count, estate, date. A saved case reopens **exactly as it was computed**,
carrying its own rule-set and engine versions. It is never recalculated under today's rules, because
the family may already have acted on the original.

### Settings

School · currency · language · show trace · **delete all saved calculations**.

The privacy section states four facts as a list, not a paragraph: calculations are never sent
anywhere, no account and no analytics, storage is local, release builds log nothing. Delete-all is
destructive-styled and behind a confirmation dialog whose dismiss button reads "Keep them" rather
than "Cancel" — at that moment "Cancel" is genuinely ambiguous.

---

## 3. Visual system

### Colour

A restrained green-and-sand palette rather than finance-app blue. This screen is opened after a
death; the tone should be calm, not transactional. Material 3 dynamic colour is honoured on Android
12 and above, with the static scheme as the fallback.

| Token | Use |
|---|---|
| `primary` / `primaryContainer` | Actions, ordinary settlement banner |
| `tertiaryContainer` | ʿAwl, radd, treasury, scholar-review — "look here" without alarm |
| `errorContainer` | Excluded relatives, validation failures |
| `secondaryContainer` | Status chips, selected school |
| `surfaceContainerLow` | Explanation cards |

**No status is ever communicated by colour alone.** Every chip carries its own word — "Excluded",
"Fixed share", "Remainder", "Fixed share + remainder". Roughly one in twelve men has some colour
vision deficiency, and TalkBack has none at all.

### Type

Line heights are deliberately generous — 26sp on 16sp body. Explanations are prose, often containing
transliteration with diacritics (ʿaṣabah, farḍ, muqāsamah), and default Material line heights clip
the marks.

Fraction display uses the same body font at `headlineSmall`. A specialised fraction glyph would look
better and read worse at 200% scale.

### Layout

- Minimum touch target 48dp everywhere, no exceptions.
- No fixed row heights. Rows grow with the font scale rather than clipping.
- Content is `LazyColumn` throughout, so nothing is lost off-screen in landscape or on a small phone.

---

## 4. Accessibility

Treated as a requirement, not a pass at the end.

| Area | What is done | How it is verified |
|---|---|---|
| TalkBack | The heir counter is one merged node announcing "Daughters, 2". Buttons carry `clearAndSetSemantics` with "Add one Daughters" so they are never read as unlabelled | Compose semantics test |
| Font scale | No fixed heights, generous line heights, `LazyColumn` everywhere | Manual pass at 200% on the smallest supported screen |
| Colour | Every status carries a word; `errorContainer` pairs meet contrast | Contrast audit before release |
| Touch targets | 48dp minimum on every interactive element | Compose UI test asserting node sizes |
| RTL | `supportsRtl="true"`, `AutoMirrored` icons, no hardcoded start/end padding | RTL smoke test before the Arabic release |
| Process death | Wizard state survives configuration change; deliberately *not* persisted across process death, so a half-entered family is not left on disk | Instrumented test |
| Test hooks | Stable `testTag` values on every control the tests drive | Used by the Compose suite |

---

## 5. Localisation and RTL

Shipping English first, with Arabic and Urdu structurally supported from day one.

- Arabic and transliterated names live on `HeirType` itself, so they are available everywhere without
  a lookup table that can fall out of sync.
- Every relative shows both the local label and the Arabic term. Users who know the fiqh vocabulary
  navigate by the Arabic; users who do not navigate by the description. Neither group is served by
  picking one.
- **Numbers are never RTL-mirrored.** Fractions and amounts stay left-to-right inside an Arabic
  layout.
- Eastern Arabic numeral input (٫ and ٬) is accepted by the money parser.
- Before the Arabic release: one full RTL pass on the results screen, which has the most complex
  layout and is where mirroring bugs will surface.

---

## 6. Error and empty states

| State | Treatment |
|---|---|
| No relatives entered | Review shows it in error colour and Calculate stays disabled. No dead-end dialog |
| Estate unreadable | Inline supporting text under the field, in the currency's own terms ("USD supports at most 2 decimal places") |
| Impossible family (husband recorded for a male deceased) | Caught by the engine's validator and shown as a plain sentence, not a code |
| Case is contested | Its own screen. Not an error |
| Engine invariant failure | Explicit refusal to display anything: *"This combination produced a distribution that does not add up, so no result is shown."* A plausible wrong number is the worst possible outcome, so the app declines to produce one |
| Save fails | The result stays on screen and the message says so. Never lose the calculation to a storage error |
| No saved calculations | Explains what saving does, rather than showing an empty list |

---

## 7. What is deliberately not in version one

- Guided family-tree drawing. Attractive in a demo, slower than steppers in practice.
- Cloud sync. It would require the INTERNET permission, and its absence from the manifest is a
  stronger privacy guarantee than any policy document.
- An AI explanation layer. If one is ever added, the numbers must be locked and the output marked
  non-authoritative — the engine explains itself well enough that the risk is not worth taking.
- Distant kindred and great-grandchildren. Refused explicitly rather than approximated.
- Deducting debts and bequests inside the app. That is a legal calculation with its own pitfalls, and
  conflating it with the share calculation would blur where the app's responsibility ends.
