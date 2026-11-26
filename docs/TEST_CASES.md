# DeSub Test Case Reference

Every automated test case in the project, what it actually checks, and the result of the last
full run. **65 tests total — 34 unit tests (`./gradlew testDebugUnitTest`, plain JVM, no device
needed) + 31 instrumented tests (`./gradlew connectedDebugAndroidTest`, run on the real test
phone/emulator)** — all 65 are green as of the full-suite run recorded in `docs/DECISIONS.md`
("Full test suite executed for the first time this session (65 tests, all green)"). A few tests
caught real test-authoring bugs during that run (not app bugs) — each is called out in its row
below, with the fix applied before the suite went fully green. A few other failures on
intermediate runs cleared on re-run with no code change, consistent with a device/instrumentation
timing flake already documented elsewhere in `DECISIONS.md`; those are also called out so they
aren't mistaken for unresolved issues.

---

## Unit tests (`app/src/test`, 34 total)

### `parser/SubscriptionParserTest.kt` (9 tests)

| Type of Test | Test Case Name | What It Impacts | Expected Output vs Final Output |
|---|---|---|---|
| Unit — parser logic | `extractName finds a known service inside a labeled card style text` | Name extraction from a structured receipt-style screenshot (e.g. a big "NETFLIX" header) | Expected: returns `"Netflix"`. Final: **Pass**. |
| Unit — parser logic | `extractName finds a known service inside a natural sentence` | Name extraction from prose-style OCR text, not just header-style cards | Expected: returns `"Spotify"`. Final: **Pass**. |
| Unit — parser logic | `extractName returns null for an unknown or fictional service` | Guards against false-positive name matches on services the app doesn't recognize | Expected: returns `null` for "BloBlo". Final: **Pass**. |
| Unit — parser logic | `extractBillingCycle detects monthly` | Billing-cycle keyword detection | Expected: `BillingCycle.MONTHLY`. Final: **Pass**. |
| Unit — parser logic | `extractBillingCycle detects yearly and annual` | Billing-cycle keyword detection across two different real-world phrasings ("yearly" and "annual basis") | Expected: both resolve to `BillingCycle.YEARLY`. Final: **Pass**. |
| Unit — parser logic | `extractBillingCycle returns null when no cycle keyword is present` | Guards against guessing a cycle that isn't actually stated in the text | Expected: `null`. Final: **Pass**. |
| Unit — parser logic | `normalizeCurrency maps common symbols to ISO codes` | Currency-symbol → ISO-code normalization (`$`→USD, `€`→EUR, `£`→GBP, `₹`→INR), which the rest of the app (Dashboard, notifications) depends on for correct formatting | Expected: each symbol maps to its ISO code. Final: **Pass**. |
| Unit — parser logic | `normalizeCurrency passes through an already-valid code` | Idempotency when OCR text already contains an ISO code instead of a symbol | Expected: `"EUR"` stays `"EUR"`. Final: **Pass**. |
| Unit — parser logic | `normalizeCurrency defaults to USD when nothing was found` | Fallback behavior so a subscription is never saved with a blank/unknown currency | Expected: `null`/`""` both default to `"USD"`. Final: **Pass**. |

### `stats/CurrencyConverterTest.kt` (5 tests)

| Type of Test | Test Case Name | What It Impacts | Expected Output vs Final Output |
|---|---|---|---|
| Unit — currency math | `convert_sameCurrency_returnsAmountUnchanged` | No-op conversion path (USD→USD) | Expected: `50.0` unchanged. Final: **Pass**. |
| Unit — currency math | `convert_eurToUsd_usesTheFixedRate` | Core fixed-rate conversion used everywhere money is shown in a non-native currency | Expected: 10 EUR → 10.9 USD. Final: **Pass**. |
| Unit — currency math | `convert_usdToEur_isTheInverseOfEurToUsd` | Round-trip correctness of the rate table (no asymmetric drift) | Expected: 10.9 USD → 10.0 EUR. Final: **Pass**. |
| Unit — currency math | `convert_betweenTwoNonUsdCurrencies_pivotsThroughUsdCorrectly` | Correctness of the USD-pivot approach for two non-USD currencies (GBP→EUR), used by the Dashboard's multi-currency totals and grouped notifications | Expected: `10 * 1.27 / 1.09`. Final: **Pass**. |
| Unit — currency math | `convert_unknownCurrency_fallsBackToTreatingItAsUsd` | Crash-safety for an unrecognized currency code — must degrade gracefully (1:1 rate), not crash or silently zero out | Expected: `10.0` unchanged. Final: **Pass**. |

### `stats/MoneyFormatTest.kt` (4 tests)

Covers the shared formatting logic extracted from `DashboardScreen.kt` this session so the
Dashboard and push notifications render money identically (see `docs/DECISIONS.md`, "Notification
currency matches the Dashboard"). The strict en-IN lakh-grouping case (`"1,29,533.33"`) is
deliberately **not** tested here — see `MoneyFormatInstrumentedTest` below for why.

| Type of Test | Test Case Name | What It Impacts | Expected Output vs Final Output |
|---|---|---|---|
| Unit — money formatting | `currencySymbol_knownCodes_returnTheirSymbol` | Symbol lookup for USD/EUR/GBP/INR/JPY, used in every price shown in the app | Expected: `$ € £ ₹ ¥` respectively. Final: **Pass**. |
| Unit — money formatting | `currencySymbol_unknownCode_fallsBackToTheCodeItself` | Fallback display for a currency the app has no symbol mapping for | Expected: `"XYZ "` (code + space). Final: **Pass**. |
| Unit — money formatting | `formatMoney_usd_usesWesternDigitGrouping` | Western thousands-grouping for USD, the most common path through the app | Expected: `"$1,234.50"`. Final: **Pass**. |
| Unit — money formatting | `formatMoney_alwaysShowsExactlyTwoDecimalPlaces` | Consistent 2-decimal display regardless of currency, so amounts never look truncated/rounded oddly | Expected: `"$5.00"`, `"₹5.00"`. Final: **Pass**. |

### `stats/ProjectionCalculatorTest.kt` (6 tests)

| Type of Test | Test Case Name | What It Impacts | Expected Output vs Final Output |
|---|---|---|---|
| Unit — spend projection | `monthlySubscription_chargesEveryProjectedMonth` | Monthly-cycle projection used by the Dashboard's forward-looking spend chart | Expected: `[10.0, 10.0, 10.0]` across 3 months. Final: **Pass**. |
| Unit — spend projection | `yearlySubscription_onlyChargesInItsRenewalMonth` | Yearly subscriptions must only "spike" the one month they actually renew in, not every month | Expected: `[0,0,0,0,120.0,0]`. Final: **Pass**. |
| Unit — spend projection | `yearlySubscription_outsideTheWindow_neverCharges` | A yearly renewal outside the projection window must never falsely appear inside it | Expected: all-zero 6-month window. Final: **Pass**. |
| Unit — spend projection | `monthlyAndYearly_combineInTheSpikeMonth` | Correct summation when a monthly and yearly subscription both land in the same month (the Dashboard's "spike month" visual) | Expected: Sep=10.0, Oct=130.0. Final: **Pass**. |
| Unit — spend projection | `excludingASubscription_simulatesCancellation` | The Dashboard's "what-if" cancellation simulator — projecting totals with one subscription excluded | Expected: full=15.0, without-second=10.0. Final: **Pass**. |
| Unit — spend projection | `emptyList_producesAllZeroMonths` | Empty-state safety for a user with zero subscriptions | Expected: `[0,0,0]`. Final: **Pass**. |

### `stats/SpendCalculatorTest.kt` (10 tests)

| Type of Test | Test Case Name | What It Impacts | Expected Output vs Final Output |
|---|---|---|---|
| Unit — spend totals | `monthlyTotal_sumsMonthlySubscriptionsDirectly` | Dashboard's monthly-total tile for same-currency monthly subscriptions | Expected: `25.98` USD. Final: **Pass**. |
| Unit — spend totals | `monthlyTotal_dividesYearlySubscriptionsByTwelve` | Amortizing a yearly cost into an equivalent monthly figure | Expected: `10.0` USD. Final: **Pass**. |
| Unit — spend totals | `monthlyTotal_mixesMonthlyAndYearlyCorrectly` | Combined monthly+yearly amortization in one total | Expected: `20.0` USD. Final: **Pass**. |
| Unit — spend totals | `yearlyTotal_multipliesMonthlySubscriptionsByTwelve` | Annualizing a monthly cost for the "yearly view" total | Expected: `120.0` USD. Final: **Pass**. |
| Unit — spend totals | `yearlyTotal_sumsYearlySubscriptionsDirectly` | Straight sum of already-yearly subscriptions | Expected: `99.0` USD. Final: **Pass**. |
| Unit — spend totals | `totals_areEmptyForEmptyList` | Empty-state safety for both monthly and yearly totals | Expected: both maps empty. Final: **Pass**. |
| Unit — spend totals | `totals_areKeptSeparatePerCurrency_neverSummedTogether` | Per-currency totals must stay in separate buckets (USD and EUR never silently added together) before conversion | Expected: `{USD: 10.0, EUR: 20.0}`. Final: **Pass**. |
| Unit — spend totals | `monthlyTotalConverted_sumsAllCurrenciesIntoOneNumber` | The Dashboard hero tile's single converted total, same-currency case | Expected: `20.0`. Final: **Pass**. |
| Unit — spend totals | `monthlyTotalConverted_convertsForeignCurrencyBeforeSumming` | Correct conversion-before-sum ordering for a foreign-currency subscription in the hero total | Expected: 10 EUR → `10.9` USD. Final: **Pass**. |
| Unit — spend totals | `yearlyTotalConverted_matchesTwelveTimesMonthlyForAMonthlySub` | Cross-check that the converted yearly total is a consistent ×12 of the converted monthly total | Expected: `120.0`. Final: **Pass**. |

---

## Instrumented tests (`app/src/androidTest`, 31 total — run on-device/emulator)

### `data/SubscriptionDaoTest.kt` (8 tests)

Room needs a real on-device SQLite driver, so this class is instrumented rather than a plain JVM test.

| Type of Test | Test Case Name | What It Impacts | Expected Output vs Final Output |
|---|---|---|---|
| Instrumented — Room DB | `insertAndGetAll_returnsInsertedSubscription` | Core save/read round-trip through Room | Expected: all fields come back exactly as inserted. Final: **Pass**. |
| Instrumented — Room DB | `getUpcoming_onlyReturnsSubscriptionsWithinRange` | The date-range query the notification scheduler relies on to find "due soon" subscriptions | Expected: only the in-range row returned. Final: **Pass**. |
| Instrumented — Room DB | `delete_removesSubscription` | Deletion (used by the Dashboard's delete-confirmation flow) | Expected: table empty after delete. Final: **Pass**. |
| Instrumented — Room DB | `insert_allowsTwoSubscriptionsToSameServiceWithDifferentCost` | Same service name, different cost/date must be allowed as two distinct rows (DECISIONS.md Scenario 3) | Expected: 2 rows. Final: **Pass**. |
| Instrumented — Room DB | `insert_allowsTwoGenuinelyIdenticalSubscriptions` | No silent DB-level uniqueness constraint — duplicate-handling is an app-layer (confirmation dialog) decision, not a DB block (DECISIONS.md Scenario 4) | Expected: both inserts succeed, 2 rows. Final: **Pass**. |
| Instrumented — Room DB | `findExactMatch_isCaseInsensitiveOnName` | Duplicate-detection query used before saving a new OCR'd subscription, so "netflix" vs "NETFLIX" are recognized as the same service | Expected: match found. Final: **Pass**. |
| Instrumented — Room DB | `findExactMatch_returnsNullWhenNothingMatches` | Duplicate-detection correctly does NOT fire on a genuinely different cost | Expected: `null`. Final: **Pass**. |
| Instrumented — Room DB | `findExactMatch_treatsDifferentCurrencyAsNotMatching` | Guards against treating the same numeric cost in two different currencies as the same amount | Expected: `null`. Final: **Pass**. |

### `parser/ScreenshotAccuracyTest.kt` (1 test)

| Type of Test | Test Case Name | What It Impacts | Expected Output vs Final Output |
|---|---|---|---|
| Instrumented — OCR+parser pipeline (end-to-end) | `reportAccuracyOnLabeledScreenshots` | Real `OcrProcessor` → `SubscriptionParser` pipeline accuracy against a labeled ground-truth set (`assets/screenshots/`) — this is the project's Planning-step-15 "hand-labeled precision/recall check," since ML Kit has no official benchmark for this task | Expected: cost/currency/billingCycle/renewalDate each correct on at least `n-1` of the labeled set (lenient threshold so one edge case doesn't fail the whole suite); name extraction is logged but not threshold-asserted since it's allowed to be `null` for unknown services. Final: **Pass** on the 6-image mock dataset. **Documented limitation** (in the test's own doc comment, not a bug): the dataset is synthetic mock cards, not real branded-app screenshots — extending it with real screenshots needs no code change, just new files + `ground_truth.json` entries. |

### `stats/MoneyFormatInstrumentedTest.kt` (2 tests)

Exists specifically because the JVM unit-test host's ICU locale data differs from real Android's for `en-IN` digit grouping — same code, same locale tag, different formatted output depending on environment. Discovered when the JVM-side `MoneyFormatTest` assertion for this case produced a false failure despite the app behaving correctly on the physical phone.

| Type of Test | Test Case Name | What It Impacts | Expected Output vs Final Output |
|---|---|---|---|
| Instrumented — money formatting (real Android ICU) | `formatMoney_inr_usesLakhStyleDigitGroupingOnRealAndroidIcu` | INR lakh-style grouping (`1,29,533.33`, not Western `129,533.33`) as it actually renders on a real device — affects every INR amount shown in the app for an `en-IN` locale device | Expected: `"₹1,29,533.33"`. Final: **Pass** (on real device ICU — this exact assertion is what fails on the JVM host, which is why it lives here and not in `MoneyFormatTest`). |
| Instrumented — money formatting (real Android ICU) | `formatMoney_inr_crorePlusAmount_alsoUsesLakhStyleGrouping` | Same grouping rule at a larger magnitude (1 crore+), a second confirming data point | Expected: `"₹1,00,00,000.00"`. Final: **Pass**. |

### `ui/confirm/ConfirmEditScreenTest.kt` (3 tests)

| Type of Test | Test Case Name | What It Impacts | Expected Output vs Final Output |
|---|---|---|---|
| Instrumented — Compose UI | `saveButton_isDisabled_whenNameIsBlank` | Prevents saving a subscription with no service name, enforced at the real rendered button, not just view-model logic | Expected: Save button disabled. Final: **Pass**. |
| Instrumented — Compose UI | `saveButton_becomesEnabled_afterTypingAName` | Save button correctly re-enables the moment a valid name is typed | Expected: Save button enabled after text input. Final: **Pass**. |
| Instrumented — Compose UI | `saveButton_isDisabled_whileIsSavingIsTrue_evenWithAName` | Prevents a double-tap double-save while a save is already in flight, even with a valid name present | Expected: Save button disabled during `isSaving`. Final: **Pass**. Note: this class had intermittent failures on some intermediate runs this session that cleared on re-run with no code change — consistent with the project's documented device/instrumentation timing flake, not a real regression. |

### `ui/dashboard/DashboardScreenTest.kt` (8 tests)

The Dashboard went through the heaviest visual-polish pass of the session but had zero automated coverage before this run — these tests render the real `DashboardScreen` composable directly with synthetic data.

| Type of Test | Test Case Name | What It Impacts | Expected Output vs Final Output |
|---|---|---|---|
| Instrumented — Compose UI | `emptyState_showsMessageAndScanButton_noFab` | Empty-state messaging for a brand-new user with no subscriptions yet | Expected: "No subscriptions yet" + scan-prompt button both displayed. **Final output caught a real test-authoring bug**: the button label `" Scan your first subscription"` has a leading space (for icon spacing) in the real composable, so the default exact-text match never found it — fixed with `substring = true`. **Pass** after the fix. |
| Instrumented — Compose UI | `emptyState_scanButton_triggersOnAddSubscription` | Empty-state CTA button actually wires to the add-subscription callback | Expected: `onAddSubscription` fires on tap. Same leading-space fix as above applied. **Pass**. |
| Instrumented — Compose UI | `populatedState_showsHeroAndSubscriptionNames` | Dashboard renders correctly with real subscription data: hero section + each subscription's ledger row | Expected: hero + both ledger rows displayed. **Final output caught two real test-authoring bugs**: (1) a subscription's name legitimately appears in 3 places on screen (Money Leak checklist, Breakdown grid, ledger), so a plain text match was ambiguous — fixed with `Modifier.testTag("subscription_row_${sub.id}")` on the ledger row and switching to `onNodeWithTag`; (2) the second row sits below the fold in the test window — fixed with `.performScrollTo()` before the visibility assertion. **Pass** after both fixes. |
| Instrumented — Compose UI | `populatedState_fab_triggersOnAddSubscription` | Floating action button wires to the add-subscription callback | Expected: `onAddSubscription` fires on FAB tap. Final: **Pass**. |
| Instrumented — Compose UI | `tappingRow_thenConfirmingDelete_triggersOnDelete` | Tap-row → confirm dialog → delete callback flow, the real user path for removing a subscription | Expected: `onDelete` fires with the tapped subscription after confirming. Used the same `testTag` fix as above (ambiguous name match). Final: **Pass**. |
| Instrumented — Compose UI | `tappingRow_thenCancelling_doesNotTriggerOnDelete` | Cancelling the delete dialog must NOT delete anything | Expected: `onDelete` never fires. Final: **Pass**. |
| Instrumented — Compose UI | `initialPendingDeleteId_opensDeleteDialogForThatSubscriptionAutomatically` | The "I cancelled this" notification action's real destination — `MainActivity` passes the tapped subscription's id down as `initialPendingDeleteId`, and the Dashboard must auto-open the exact same confirmation dialog a manual row-tap would | Expected: delete dialog pre-opened for the matching subscription with the correct confirmation text. Final: **Pass**. New test added this session specifically to cover the notification-to-dialog wiring at the Compose level, not just manual on-device verification. |
| Instrumented — Compose UI | `initialPendingDeleteId_forUnknownId_doesNotOpenAnyDialog` | Defensive case — an id that doesn't match any current subscription (e.g. already deleted through another path) must not pop up a dialog | Expected: no delete dialog present. Used `onAllNodesWithText(...).assertCountEquals(0)` in place of `assertDoesNotExist()`, which isn't available in this project's Compose BOM version. Final: **Pass**. |

### `ui/upload/ParsedResultCardTest.kt` (3 tests)

| Type of Test | Test Case Name | What It Impacts | Expected Output vs Final Output |
|---|---|---|---|
| Instrumented — Compose UI | `allFieldsDetected_showsEveryValueAndTheSuccessNote` | The post-OCR Tiles review screen correctly displays every parsed field plus a "all fields recognized" confidence note when nothing is missing | Expected: name/cost/currency/cycle/date all displayed, success note shown. Final: **Pass**. |
| Instrumented — Compose UI | `aMissingField_showsTheNeedsReviewNoteInstead` | Confidence messaging correctly downgrades to "needs your input" when a field (e.g. cost) failed to parse | Expected: needs-review note shown instead of the success note. Final: **Pass**. |
| Instrumented — Compose UI | `unknownServiceName_showsUnknownPlaceholder` | Graceful display when OCR/parsing couldn't identify the service name at all | Expected: "Unknown" placeholder shown. Final: **Pass**. |

### `work/RenewalCheckerCycleAwareTest.kt` (5 tests)

Covers cycle-aware reminder logic directly via `RenewalChecker.checkAndNotify()`, filling gaps left by `RenewalCheckWorkerTest` (which only ever exercised a single monthly subscription at T-3).

| Type of Test | Test Case Name | What It Impacts | Expected Output vs Final Output |
|---|---|---|---|
| Instrumented — WorkManager/notifications | `yearlySubscription_notifiesAtSevenDayMark` | Yearly subscriptions use a 7/3/1-day reminder cascade (different from monthly's) | Expected: a notification exists at the T-7 id. Final: **Pass**. Had an intermittent failure on one intermediate run that cleared on re-run with no code change (documented device/instrumentation flake, not a regression). |
| Instrumented — WorkManager/notifications | `yearlySubscription_doesNotNotifyAtFourDayMark` | Regression guard against accidentally reusing the monthly cascade (which does fire around day 4) for yearly subscriptions | Expected: no notification posted for this subscription. Final: **Pass**. |
| Instrumented — WorkManager/notifications | `multipleSubscriptionsRenewingSimultaneously_bundleIntoOneGroupedNotification` | Multiple subscriptions due in the same run must be bundled into ONE grouped notification, not one each (notification-fatigue design decision) | Expected: no individual notifications for either subscription; exactly one grouped notification at id `-1002` whose title leads with "Cancel" and whose body mentions both subscription names. **Final output caught a real test-infrastructure gap**: grouped notification ids (`-1000 - count`) aren't tied to any single subscription id, so the pre-existing per-subscription cleanup loop never swept them, letting a stale grouped notification leak between tests reusing the same group size — fixed with an explicit `clearAnyGroupedNotifications()` sweep (ids -1001 to -1010) in both `@Before`/`@After`. **Pass** after the fix. |
| Instrumented — WorkManager/notifications | `notificationContent_lastReminder_leadsWithCancelActionAndAnnualSaving` | Locked-in T-1 copy: title leads with "Cancel X, save $Y/yr", body says "Charges tomorrow" — the loss-framing design decision for the final reminder in the cascade | Expected: title contains the subscription name, "Cancel", and the correctly home-currency-converted annualized saving; body contains "tomorrow". **Final output caught a real regression**: a hardcoded `"191.88"` literal in the assertion went stale once notification amounts started converting to the device's home currency instead of staying in USD — fixed by computing the expected value dynamically via `CurrencyConverter`/`formatMoney` inside the test itself. **Pass** after the fix. |
| Instrumented — WorkManager/notifications | `groupedNotification_convertsMixedCurrenciesToOneHomeCurrencyTotal` | A grouped notification covering subscriptions in different original currencies (e.g. one USD + one EUR) must sum to one correct, converted home-currency total, not just show one of the original currencies | Expected: grouped title contains the correctly-converted summed total. Final: **Pass**. New test added this session specifically to cover mixed-currency grouping, which hadn't been exercised before. |

### `work/RenewalCheckWorkerTest.kt` (1 test)

| Type of Test | Test Case Name | What It Impacts | Expected Output vs Final Output |
|---|---|---|---|
| Instrumented — WorkManager | `doWork_succeedsAndNotifiesForSubscriptionRenewingIn3Days` | The real `RenewalCheckWorker.doWork()` entry point (via WorkManager's `TestListenableWorkerBuilder`, not just the underlying `RenewalChecker` logic directly) succeeds and posts the T-3 notification against the app's real database | Expected: `Result.success()` and a notification at the T-3 id. Final: **Pass**. Had one intermittent failure on an earlier run in this session that cleared on re-run with no code change — root-caused as the same flake pattern, not a real regression. |

---

## Summary

| Category | Count |
|---|---|
| Unit tests (JVM, `testDebugUnitTest`) | 34 |
| Instrumented tests (on-device, `connectedDebugAndroidTest`) | 31 |
| **Total** | **65** |
| Passing as of last full run | **65 / 65** |

Reminder for running these locally: `connectedDebugAndroidTest` uninstalls the app as part of its
own cleanup — always run `installDebug` as a separate, later command afterward, never combined in
the same Gradle invocation.
