# Planning

| Step | Phase | Task | Status |
|---|---|---|---|
| 1 | 0 | Install Android Studio (Homebrew cask) | Done |
| 2 | 0 | Run Android Studio first-time setup wizard | Done |
| 3 | 0 | Scaffold Compose project in this folder (minSdk 26) | Done |
| 4 | 1 | UploadScreen — pick image from gallery/camera | Done |
| 5 | 1 | Wire ML Kit Text Recognition v2, show raw extracted text | Done |
| 6 | 2 | SubscriptionParser — ML Kit Entity Extraction (date/money) + keyword match (name/cycle) + unit tests | Done — service-name null-handling confirmed on-device (BloBlo test) |
| 7 | 2 | Room entity/DAO/repository | Done — 3 instrumented DAO tests pass on your phone |
| 8 | 2 | ConfirmEditScreen (editable fields, save) | Done — installed on phone, awaiting your test |
| 9 | 2 | RenewalCheckWorker + daily WorkManager request + notification channel | Done |
| 10 | 2 | Manual test: notification fires for a renewal date 1–3 days out | Done — instrumented test posts a real notification on your phone |
| 11 | 3 | DashboardScreen — total spend, per-subscription stats | Done — includes basic delete (preview of step 14) |
| 12 | 3 | Adaptive layout pass (phone single-column vs tablet two-pane via WindowSizeClass) | Done — Dashboard: 1-column list (Compact) vs 2-column grid (Medium/Expanded) |
| 13 | 3 | **Visual design/UI polish pass** — Material theme colors & typography, icons, spacing, empty/loading state styling, smooth transitions, theme-aware currency/date pickers | Done — see below |
| 14 | 3 | Polish: functional empty/error states, edit/delete subscription | Done — empty state + FAB, delete with confirmation dialog, duplicate-save confirmation |
| 15 | 3 | Tests: parser unit tests (synthetic), DAO tests, Compose UI tests, accuracy-check harness | Done — 65 automated tests total (34 unit + 31 instrumented, see `docs/TEST_CASES.md`), accuracy harness now runs against 13 mock screenshots (up from 6). **Still needs REAL screenshots from the user to be a genuine measurement** (mock data can't honestly answer this - see docs/DECISIONS.md); the 13-mock run has not yet been re-verified on-device |
| 16 | 3 (stretch) | Gemini Nano fallback for parsing on supported devices | Not started |

## Diagrams

Rendered and validated locally with PlantUML (source `.puml` + rendered `.png`/`.svg` in `docs/diagrams/`):
- `architecture` — component/architecture diagram
- `class_diagram` — data model + key classes
- `sequence_add_subscription` — add-subscription flow
- `sequence_notification` — renewal reminder notification flow
- `flow_current_app` — plain-language activity diagram of the actual current screen-by-screen journey
