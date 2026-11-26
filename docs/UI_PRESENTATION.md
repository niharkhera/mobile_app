# DeSub — UI & Design Rationale (Presentation I draft)

Draft slide content for review before it's built into the actual deck
(https://claude.ai/artifact/G31VQe183NoKaqs6qo4tPd, to be renamed/overwritten
once this is approved). Edit anything below — titles, copy, which screenshot
crop goes where — then I'll turn it into the real slides.

10 slides. Screenshot source files are in `layout/`: `dashboard.png`,
`upload_before.png`, `upload_after.png`, `confirm.png`,
`notification_patterns_clean.png`, `DeSUB2.png`.

---

## 1. Cover

- **Eyebrow:** University Mobile App Project · T120M159
- **Title:** DeSub (with the app icon shown top-right, `DeSUB2.png`)
- **Subtitle:** Take back your attention. Fight BigTech.
- **Caption:** Presentation I — UI & Design Rationale

---

## 2. The icon & the name

*New slide, no screenshot — just the icon itself, large, plus the two design decisions behind it.*

- **Icon:** a loop (the billing cycle every subscription runs on) cut through by a diagonal slash (the cancel action) — literally "interrupting the cycle." Drawn in the same AccentBlue used everywhere else in the app, so the icon isn't a separate decorative asset, it's the same visual system.
- **Name:** "De-Sub" = de- (as in de-clutter, de-couple) + Sub(scription) — literally "un-subscribing." The name states the app's whole thesis: this isn't a tracker, it's a cancellation tool.

---

## 3. Dashboard, top to bottom

*Screenshot: full `dashboard.png`, with 4 numbered callouts pointing at Hero / Money Leak / Breakdown / Subscriptions ledger.*

The order isn't arbitrary — it's a persuasion funnel, not a neutral list:

1. **Hero (yearly total)** — the single most emotionally resonant number, first, before any detail. Shown as a *yearly* figure, not monthly, for the same reason notifications annualize costs — a bigger number is harder to shrug off. Tap reveals the monthly breakdown (detail is there, just not forced on first glance).
2. **Money Leak** — turns the abstract total into a concrete, forward-looking consequence: "if you do nothing, here's what you keep paying for the next 6 months." Comes right after the Hero because urgency should land while the number is still fresh.
3. **Breakdown** — now that urgency is established, a calm, factual proportional view of where the money actually goes. Context, not alarm.
4. **Subscriptions ledger** — the literal raw list, for scanning/managing individual items. Placed last deliberately: it's the utility layer, not the persuasion layer, so persuasion comes before utility.

---

## 4. Dashboard, part 1 — Hero + Money Leak

*Screenshot: top crop of `dashboard.png` (hero card + Money Leak chart + checklist).*

- Hero card uses a gradient + oversized type specifically to stand apart from every plain list row below it — a "hero" treatment in the UI-design sense (the large, dominant element that says look here first).
- Money Leak chart is **forward-looking** (projects the next 6 months), not a backward-looking spend history — the goal is to make inaction feel costly, not to report the past.
- The checklist under the chart doubles as a what-if simulator: unchecking a subscription previews exactly what the next 6 months look like without it, before you commit to cancelling anything.
- **Callout — currency:** amounts shown are in your phone's own locale currency, detected automatically (not hardcoded) — the same conversion applies throughout the ledger and in notifications, so it's only called out here, once.

---

## 5. Dashboard, part 2 — Breakdown + Subscriptions ledger

*Screenshot: bottom crop of `dashboard.png` (donut breakdown + ledger).*

- Donut + percentages before the raw list — a proportional view is easier to reason about ("this one thing is 35% of my spend") than scanning dollar amounts row by row.
- Color continuity: each subscription's color in the donut is the same color as its badge in the ledger below, so the two views read as one system, not two disconnected charts.
- Ledger itself is intentionally plain — a reference list once the persuasion has already happened higher up the screen.

---

## 6. Add Subscription — Pick Screenshot

*Screenshot: `upload_before.png`.*

- One button, no form fields. The user already has a screenshot in hand (that's the whole premise of the app) — making them manually type what they just read on screen would defeat the point.
- Deliberately minimal entry point: reduces friction/decision fatigue right at the moment the user is deciding whether this is worth doing at all.

---

## 7. Add Subscription — OCR Result + Confirm Details

*Screenshots: `upload_after.png` (tiles) and `confirm.png` (editable fields), shown side by side — two screens, one story: parse, then verify.*

- **OCR Result (tiles):** a plain, equal-weight, 2×2 grid — deliberately *not* styled to look "finished." A polished-looking result would cue false confidence in output that hasn't been checked yet. The confidence dot (green = all fields recognized, amber = some need input) puts scrutiny exactly where it's needed.
- **Confirm Details:** "Tap anything to edit" — every field is openly editable, not hidden behind a separate edit mode, because this screen's entire job is correction before anything is saved. Last checkpoint before the database.

---

## 8. Notifications — why 3 reminders, why a yearly number

*Screenshot: crop of `notification_patterns_clean.png` showing the 3-stage cascade (e.g. the Prime yearly example: "Do nothing, keep paying $139" → "$139 is about to leave your account" → "Cancel Prime, save $139"), with a second callout on the "$192/yr" line from the Netflix card.*

- **Why 3, not 1:** a single reminder is easy to dismiss and forget by the time the actual charge happens. Three touchpoints (7/3/1 days out) with *escalating, non-repetitive* copy — question, then plain loss statement, then an action formula — builds urgency without just repeating the same message three times (which would train the user to ignore it).
- **Why the yearly number:** even a monthly subscription's copy says "$192/yr," not "$15.99/mo." The "pain of paying" scales with the number shown — a small recurring charge is easy to shrug off; the same money reframed as one annual loss is harder to ignore.

---

## 9. Notifications — why 1 (bundling)

*Screenshot: crop of `notification_patterns_clean.png` showing the grouped card ("3 subscriptions, $190 you forgot... Review both/all").*

- When multiple subscriptions are due in the same window, they're bundled into **one** notification instead of firing one per subscription. Stacking several near-identical alerts would train the user to swipe-dismiss notifications altogether — which defeats the entire reminder system, not just that one alert.

---

## 10. Closing

- "Thank you."
- Small caption: DeSub · T120M159 · [Your name]

---

### Open items for you to confirm/edit
- Slide 2 (icon philosophy) — keep, cut, or reword?
- Slide 8's exact screenshot crop — I'll use the Prime 3-card cascade as the main image; confirm that's the right example, or prefer Netflix's 2-card version instead.
- Any slide where you'd rather I trim the body text — some of these are denser than a typical slide and may need to shrink once laid out.
