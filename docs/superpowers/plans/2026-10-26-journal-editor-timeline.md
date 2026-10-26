# Journal timeline and editor implementation plan

> **For agentic workers:** Use executing-plans for integration; dispatching-parallel-agents for independent native UI implementations.

**Goal:** Apply the approved timeline and writing editor on Android/iOS; Home opens the journal list and stays in its own tab.
**Architecture:** Keep native Compose and SwiftUI flows, existing repositories and plain-text API. Track journal navigation origin on Android in shell state; iOS preserves its selected shell tab. UI changes preserve photo SSV consent and asynchronous account/editor guards.
**Tech Stack:** Kotlin/Compose, Swift/SwiftUI, existing localization resources.
**Spec:** docs/superpowers/specs/2026-10-26-journal-design.md (approved by user, with Home routing addition).

## Global constraints
- No rich HTML, new dependencies, API/migration, automatic server saving or analytics of drafts.
- Body limit 4000 UTF-16 units; preserve optional title, existing kinds and mood-only feelings.
- Keep guest notice, photo rights/consent, pagination, errors, dirty confirmation and account boundaries.
- Strings use Android resources and iOS L10n. Native date picker retains ISO date contract.

## Review focus
- Home journal opening clears create/detail intent; Home remains active and back returns Home.
- Journal opened elsewhere returns to origin; same-tab tapping and repeated journal opening remain stable.
- Undo/redo after branching or inspiration insertion preserves text; editor resets across entries/accounts.
- Preview/collapsed mood controls preserve hidden values; invalid/future dates and over-limit text cannot save.
- Keyboard, large text, narrow screens and pending photo/save callbacks remain usable.

### Task 1: Journal navigation (root)
Files: Android navigation/TopLevelDestination.kt, ui/MainTab.kt, state/UiState.kt, viewmodel/AppViewModel.kt, navigation/AppNavHost.kt, feature/home/page/HomeScreen.kt; iOS Features/Home/HomeView.swift and shell as needed. Tests: MainTabTest and session/app navigation regressions.
- [x] Add failing behavioral tests for Home journal active tab/back, Content origin and reopening.
- [x] Add journalOrigin like existing dailyOrigin; propagate to tab selection and return. Home quick action uses list entry and localized Anı defterim title. iOS home action opens list and keeps current tab.
- [x] Run relevant navigation tests.

### Task 2: Android timeline + writing editor
Files: feature/journal/page/JournalBoard.kt, JournalScreen.kt, focused editor/history files as needed, res/values/strings.xml; tests for editor text history and validation.
- [x] Add failing tests for undo/redo branch, 4000 UTF-16/inspiration and editor reset.
- [x] Timeline date rail, real thumbnails, secondary book link; preserve loading/error/empty/paging.
- [x] Writing-first native editor with top Save/close, date/type, optional title, large body, collapsed moods/inspiration, counter, undo/redo and preview. Preserve picker and leave guards.
- [x] Run editor tests and compile debug; root runs full/release after integration.

### Task 3: iOS timeline + writing editor
Files: Features/Journal/Views/JournalListView.swift, JournalEditorView.swift, ViewModels/JournalEditorViewModel.swift, related small models; WatchShared/Localizable.xcstrings and generated L10n.swift; YonababyTests/JournalTests.swift.
- [x] Add failing tests for history branching, inspiration edits, UTF-16 limit and reset between entries.
- [x] Timeline real content without decorative favorites/art; preserve guest, errors/pagination and existing book entry access.
- [x] Writing-first editor with native DatePicker, Save/close, optional title, large body, collapsed tools, preview/counter/history. Preserve existing photo logic and accessibility.
- [x] Regenerate L10n and run iOS tests/build with signed temporary simulator.

### Task 4: Integration and review (root)
- [x] Run localization and generated accessor checks, Android full tests/release compile, iOS full tests. Report known baseline failures by name.
- [x] Inspect native rendering when simulator/emulator available. Fresh read-only review then address material findings. (ImageRenderer ScrollView çıktısı eksik olduğundan görsel kanıt sayılmadı; gerçek cihaz kontrolü açık.)
- [x] Update MOBILE_SPEC, design status, MEMORY and verification report. Keep changes reviewable in the shared checkout; no push/merge/deploy.
