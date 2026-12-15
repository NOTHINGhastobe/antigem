# Eta UI progress

[Implementation plan](README.md) · [AI workflow and phone testing](README.md#ai-workflow-and-phone-testing)

**Next action — Phase 1 phone test.** Await the user's results before Phase 2. Build, compile, test, lint, install and other verification commands require an explicit request in the current prompt.

| Phase | Status | Phone test |
| --- | --- | --- |
| [0 · Baseline](00-baseline.md) | Complete | User requested Phase 1 after retest |
| [1 · Appearance and type](01-appearance.md) | Awaiting phone test | Pending, uncompiled |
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

### 2026-12-15 · Phase 1 appearance and type

The user requested Phase 1 after the Phase 0 retest. The baseline measurements and older-device coverage in [the baseline record](00-baseline.md) are still outstanding.

- **Toolchain.** Updated the shared version catalog and app build configuration to Kotlin 2.5.0 and compile SDK 37.2 for Miuix UI 0.9.5-rc06. Removed the probe’s redundant Kotlin override. Minimum SDK 24 and target 28 remain unchanged. The shipping app does not yet depend on the live blur or glass modules. The single Glass effects switch currently controls the existing surface treatment. Phase 2 adds live sampling and runtime shader gating.
- **Appearance.** `EtaAppearance.kt`, `Theme.kt`, `ThemeManager.kt` and `AuthPreferences.kt` provide System by default, two classic schemes and ten Monet palettes with System or eight accent seeds. Pre-Android 12 System accents use Blue. Miuix uses purple on those systems by default, so AntiGem passes Blue explicitly. Dark Monet supports pure black. Chat and history share the local scheme, while Settings uses the base scheme.
- **Migration.** The Themes and Appearance pages, quick panel, onboarding, widgets, mini apps, Jarvis and Theme MCP use the new choices. The old IDs, custom presets and pictures remain on disk. Wallpaper loading, picker links and search entries were disconnected. Terminal colors and independent text and agent settings retain their existing adapters.
- **Type.** `ChatType.kt`, the header, history rows, user messages, Markdown, thought summaries, code blocks and composer use the Phase 1 metrics. The shared renderer uses the new prose metrics inside the feed. Streaming thoughts and mixed blocks outside the read-only thought renderer keep a plain text fallback. Highlight caches include palette changes.
- **Source and licenses.** Adapted the theme selection, palette mappings, chat overrides and text metrics from Mangi-11’s [Eta revision 0fbbd4b](https://github.com/Mangi-11/Eta/tree/0fbbd4b0b1a3559815bbc3f2cb830db529775e95) on 2026-12-15. Upstream files under `app/src/main/kotlin/io/github/mangi/eta/` are `data/model/AppearanceSettings.kt`, `ui/app/AgentAppTheme.kt`, `ui/screens/settings/AppearanceSettingsScreen.kt`, `ui/markdown/MarkdownStyle.kt` and `ui/components/EtaFonts.kt`. The adaptations use AntiGem preferences, Material components and existing rendering paths. Both projects include GPLv3. The two unmodified JetBrains Mono NL fonts from Eta’s `app/src/main/res/font` are covered by [SIL OFL 1.1](../../app/src/main/assets/licenses/jetbrains-mono-OFL.txt). Miuix is by the compose-miuix-ui contributors, [Apache 2.0](../../app/src/main/assets/licenses/miuix-Apache-2.0.txt).
- **Verification status.** Source review only. Added `EtaAppearanceTest.kt` for legacy keys, hidden selections, classic colors and Monet interpolation. No tests, Gradle tasks, compilation, APK generation or phone runs were performed for Phase 1. The previous full-source compiler memory issue remains unresolved. Do not infer a passing build from the probe.

**Phone checklist for AntiGem Dev**

1. Open a chat with a code block, leave a draft, open the sidebar and use its theme panel to switch Light, Dark and Auto. Expect a pale gray or charcoal chat, a distinct sidebar, readable code and icons, and the same draft and scroll position.
2. Open Settings → Themes and enable Monet. Try a palette and accent. Turn on pure black in Dark, then switch to Light. Only dark Monet should become black. Turn Monet off and on and check that the choices return in the drawer too.
3. In Settings → Appearance change app and chat text sizes separately. Check a popup, the editor and history against the messages. Inspect a heading, a table, an expanded thought and code containing `!=`, `->`, wide characters and emoji.
4. Restart twice. Expect saved mode, sizes, palette and agent choices to persist. On an upgrade, the old wallpaper should stay hidden. Search for “accent color” and confirm it leads to the control or the Monet switch.

**User result** — Awaiting reply. Record issues and retest before Phase 2.

### Entry template

- **Date and phase** — …
- **Work completed and files changed** — …
- **Checks run, results and remaining issues** — …
- **Phone checklist** — Number each action and its expected result, or record N/A and explain why.
- **User’s result** — Awaiting reply, confirmed, or issue reported. Include any fixes and retest result.
- **Next action** — …
