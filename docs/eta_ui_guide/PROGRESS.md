# Eta UI progress

[Implementation plan](README.md) · [AI workflow and phone testing](README.md#ai-workflow-and-phone-testing)

**Next action — Test the Phase 0 sample on a phone.** Record the user's results and outstanding baseline measurements below. Wait for confirmation before Phase 1.

| Phase | Status | Phone test |
| --- | --- | --- |
| [0 · Baseline](00-baseline.md) | Awaiting phone test | Pending |
| [1 · Appearance and type](01-appearance.md) | Not started | Pending |
| [2 · Glass and interactions](02-glass-and-interactions.md) | Not started | Pending |
| [3 · Chat frame and header](03-chat-frame.md) | Not started | Pending |
| [4 · Message rendering](04-messages.md) | Not started | Pending |
| [5 · Composer and footer](05-composer.md) | Not started | Pending |
| [6 · Sidebar](06-sidebar.md) | Not started | Pending |
| [7 · Verification](07-verification.md) | Not started | Pending |

## Phase log

Append a dated entry for each phase and retest. Keep earlier results. Update the table and next action whenever work pauses or the status changes.

### 2026-12-15 · Phase 0

The [baseline record](00-baseline.md) covers the existing header, composer, agent controls and history, plus the dependency checks. Added a standalone [debug sample](../../scripts/eta-ui-probe) and [measurement helper](../../scripts/eta-ui-probe/measure.py). AntiGem's main project and app sources are unchanged.

- **Build.** The pinned Miuix version failed with compile SDK 37.1 and Kotlin 2.3.20. The isolated project built with compile SDK 37.2 and Kotlin 2.5.0. The merged manifest retains min SDK 24 and target 28.
- **Integration risk.** In a temporary AntiGem copy the dependency, manifest and search index checks passed. The extra full-source Kotlin compile was stopped under sustained 4 GiB heap pressure. Repeat that check with sufficient compiler memory before changing the app toolchain.
- **Measurements.** The one-line AntiGem composer has a calculated 120 dp minimum. The helper passed a synthetic histogram and log-filter test and rejected an idle interval. A live AntiGem Dev run, matched phone captures and pre-Android 13 runtime coverage remain outstanding.
- **Phone steps.** Use synthetic content in the separate **AntiGem UI Probe** app.
  1. Scroll the sample behind the title. In Live glass mode, only the background should soften. The title and input should stay sharp.
  2. Type three lines. Tap the top-left theme icon. The colors should switch without losing the draft. Compare the one-line input with the existing AntiGem composer.
  3. Open the three dots and turn blur off. The menu should open from the button. Basic surface should keep the same layout and scroll position. Reopen the menu to turn blur back on. On unsupported devices expect Blur unavailable and a usable solid menu.
  4. Add a local note with the arrow and use both jump actions. The note should appear once, and the first and last messages should be readable clear of the controls.
- **User result.** The sample worked, but a solid strip interrupted the blur behind the status bar.

### 2026-12-15 · Phase 0 status bar retest

- **Fix.** In `ProbeActivity.kt`, let the scrolling layer and header fade reach the top of the window. Reserve the status bar inset for the header controls and the list’s initial padding. Keep side, keyboard and bottom insets.
- **Checks.** Built, verified the APK signature, updated only `ai.antigem.uiprobe` on the physical Android 16 phone and launched it. Observed scrolled text soften behind the system icons in light and dark mode. Header controls stayed below the icons.
- **Phone check.** Scroll a message behind the clock in both themes. Check for a continuous fade and legible system icons. Awaiting user confirmation.

### Entry template

- **Date and phase** — …
- **Work completed and files changed** — …
- **Checks run, results and remaining issues** — …
- **Phone checklist** — Number each action and its expected result, or record N/A and explain why.
- **User’s result** — Awaiting reply, confirmed, or issue reported. Include any fixes and retest result.
- **Next action** — …
