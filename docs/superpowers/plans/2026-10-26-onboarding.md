# Onboarding length and proportions

User concern: sequence feels long and illustrations are disproportionate. Apply a small native revision to both clients.

- Three introduction pages: growth, optional spiritual content, private journal. Spouse invitation is a short optional Profile note on the final page.
- Short titles and one-sentence descriptions from native localization resources.
- Images fit without cropping, bounded by available height. Text scrolls when needed, navigation remains outside the scrolling text; compact screens prioritize controls.
- Welcome uses proportional fitting art and scrollable content with fixed bottom actions. Retain saved-session recovery protections.
- Android skip/finish use existing guest session action directly, avoiding redundant guest explanation; busy/error shown and repeat submission disabled. Existing login and registration remain accessible.
- Verify existing onboarding content tests against three-page contract; targeted native tests/build, localization checks, then document actual results. No new API/art/dependency.

Completed: native source+resources updated, 3-page contracts RED->GREEN, release build passed, localization1453/1010 plus1007accessors current. iOS UI test and actual three screenshot inspections passed. Full test debt/PNG transient documented in docs/11-testing/2026-10-26-ONBOARDING.md. No production writes.

## User visual reference revision
Follow supplied three-phone reference: right-aligned Skip, large illustration in upper area, centered title/description, compact page dots above a pill-shaped primary action. Preserve yonababy fuchsia and three-page content. Fade existing illustration edges into native white background with native alpha masks; do not regenerate or replace artworks. Apply to intro and matching welcome illustration. Preserve adaptive layout, busy/errors, guest flow and localization. Verify actual native UI screenshots, accessible page indicator value, builds and localized keys.

Reference revision complete: iOS248 unit +1 UI tests green (1existing opt-in skip), native screenshots reviewed; Android release and focused tests green, full352 still11known failures. No bitmap files changed; masks remain native UI.
