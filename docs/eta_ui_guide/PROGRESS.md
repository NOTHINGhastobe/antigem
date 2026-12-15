# Eta UI progress

[Implementation plan](README.md) · [AI workflow and phone testing](README.md#ai-workflow-and-phone-testing)

**Next action — Phase 2 sidebar and empty-chat retest.** Check the sidebar fade behind the status icons and compare a fresh chat with the first message on the updated build, then resume the Phase 2 phone checklist. Phase 1 phone results are still unreported. Build, compile, test, lint, install and other verification commands require an explicit request in the current prompt.

| Phase | Status | Phone test |
| --- | --- | --- |
| [0 · Baseline](00-baseline.md) | Complete | User requested Phase 1 after retest |
| [1 · Appearance and type](01-appearance.md) | Awaiting phone test | Pending, uncompiled |
| [2 · Glass and interactions](02-glass-and-interactions.md) | In progress | Pending sidebar and empty-chat retest |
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

**User result** — The user requested Phase 2 without reporting individual phone results.

### 2026-12-15 · Phase 2 glass and interactions

- **Control and compatibility.** Reused the migrated `chat_effects` preference in `ModernUi.kt`. The searchable Appearance switch now says **Blur effects**. Added the pinned Miuix glass, blur and material modules in the catalog and app dependencies, and the blur-only manifest override. API 33, window acceleration and runtime shader support gate live rendering. The saved choice remains independent of the current window.
- **Rendering.** `ChatBackdrop.kt`, `ChatGlass.kt`, `ChatScreen.kt`, `ChatHistoryDrawer.kt` and `PromptNavigator.kt` measure the existing bars, extend the lists under them and account for the covered rows. Chat and history use separate page sources. The window records a scene below the menu host on demand. Menu and sheet lifetimes signal demand directly, with a single 350 ms idle timeout and immediate disposal on blur-off. `MainActivity.kt` and `FloatingChatActivity.kt` report when chat is hidden. `ChatWebViewCache.kt`, `CodeBlock.kt`, `MarkdownContent.kt` and `VideoPlayerUi.kt` mark embedded content for local fallback.
- **Interactions.** `ChatMenuHost.kt`, `ChatMenu.kt`, `ChatChoices.kt`, `ChatInputBar.kt`, `AttachmentSelectorBottomSheet.kt`, `ModernUiCard.kt`, `ThemeGallery.kt` and the agent control strips and model pickers share anchored actions and selection feedback. Large, grouped or restricted model lists retain their full picker. Short lists offer the full picker as well. Basic menus use Compose scale and fade because the library can blur transitions even without a backdrop. Existing Material dialogs stay solid. `BouncyOverscroll.kt` uses the existing fling remainder for chat and history. Successful copy feedback covers messages, code, feed selection and conversation IDs.
- **Reference.** Adapted the layer separation, on-demand scene and band treatment from Mangi-11’s [Eta revision 0fbbd4b](https://github.com/Mangi-11/Eta/tree/0fbbd4b0b1a3559815bbc3f2cb830db529775e95), `ui/components/GlassBackdrop.kt` and `TopBarBackdrop.kt`, on 2026-12-15. The implementation uses AntiGem’s existing Material scaffold and picker callbacks. Miuix 0.9.5-rc06 is covered by the existing [Apache 2.0 notice](../../app/src/main/assets/licenses/miuix-Apache-2.0.txt).
- **Verification outstanding.** No verification commands or device runs. The production manifest merge, full debug build, API 24 cold launch, shader-free basic-mode trace, sheet sampling across windows, popup focus and fling feedback are unverified. The phase 0 probe does not cover these app changes. Keep minimum-API compatibility as a release blocker.

**Phone checklist for AntiGem Dev**

1. In Settings → Appearance, enable **Blur effects** on a supported Android 13+ phone. Scroll a long chat and open history. Text should soften behind the header, composer and history bars. Controls, caret and system icons should stay sharp. A short history should have no active edge bands.
2. Leave a draft and scroll up during a reply. Turn blur off, then return. Check the same reading position, draft and legible solid controls. Reopen the app and check persistence. On older or unsupported devices expect a disabled switch with an explanation and usable menus.
3. With the keyboard up, tap **+**, model and effort. Check the selected value, scrolling and access to full pickers. Try header More, long-press a history row and change an Appearance value. Dismiss by tapping outside, Back or Escape. Check D-pad focus return and repeat with animations disabled.
4. Copy a selection, change a switch and fling into each list edge. With system feedback enabled, expect one cue per action and no repeated buzzing. Repeat in the floating chat. If both windows are available, toggle blur in one with a menu open in the other and check selection and focus.

**User result** — Awaiting reply. Record failures and retest before continuing to Phase 3.

### 2026-12-15 · Phase 2 debug manifest failure

- The user reported `NOT_FOUND_ERR` in `:app:processDebugMainManifest`. The existing daemon log contains no stack trace.
- Removed the comment directly above `<uses-sdk>` in `app/src/main/AndroidManifest.xml`. With the empty debug overlay as the merge root, the imported comment can become the first child. Manifest merger 32.5.1's `PostValidator.reOrderUsesSdk` can then remove its own insertion reference. Keep the blur override as the first child without a leading comment. SDK levels and the debug shared-user rule are unchanged.
- No Gradle or verification commands run. Retest `:app:processDebugMainManifest` first, then resume the Phase 2 build and phone checklist.

### 2026-12-15 · Phase 2 D8 failure

- The user's next debug build reached `:app:dexBuilderDebug`. D8 rejected a `NON_LOCAL_RETURN` marker with the method name `<anonymous>` in `ChatMenuHostKt.class`.
- Replaced the two labeled returns in `ChatMenuHost.kt` with conditional rendering around the anchor and panel measurement steps. The exact source of the marker and the fix remain unconfirmed.
- No verification commands run. The next affected task is `:app:dexBuilderDebug`.

### 2026-12-15 · Phase 2 chat startup crash

- AntiGem Dev launched on the user's Android 16 OnePlus CPH2487 and crashed while creating `ChatScreenKt$$ExternalSyntheticLambda82` at the outer `CompositionLocalProvider` in `ChatScreen.kt:2143`. OpenCode was the active agent.
- Split the main chat into a separate composable lambda alongside the drawer content. This reduces the number of values passed to each generated constructor while retaining the same providers, drawer and overlay order. An oversized constructor is the suspected cause.
- No build or runtime verification performed. On the updated debug build, start with the same OpenCode chat, open history and Settings, then return to chat. If startup succeeds, resume the Phase 2 checklist.

### 2026-12-15 · Phase 2 new-chat comparison

- Captured Eta first and AntiGem Dev second in the dark theme on the OnePlus CPH2487. The running Dev app showed the OpenCode welcome screen. This does not establish a cold-start result. The original 1240 × 2772 screenshots and comparison viewer are local in `output/eta-ui/comparison-KXiCkz/`.
- The user reported good blur but flatter buttons and input. Eta’s `AgentChatBody.kt` records the chat canvas before choosing empty or populated content. AntiGem’s `ChatScreen.kt` required a nonempty message list and attached the page source only to the list. Updated it and `ChatBackdrop.kt` to give welcome, setup, error and empty loading states the same glass source while preserving the current insets. Source reference is Mangi-11’s Eta revision `0fbbd4b` in the ignored `.references/Eta/` checkout.
- Phase 3 still owns the circular side buttons and centered title and project. Eta’s empty screen actually shows a centered model pill and More. Adapt those slots for AntiGem’s project, agent dot and New chat action. Phase 5 owns the input shape, gradient, padding and action icons while retaining the taller editor.
- The screenshots predate the change. No build, install or post-change verification. On a supported phone, enable Blur effects and compare the editor rim and project pill before and after the first message. Turn blur off and confirm that both use the solid fallback without moving the welcome content.

### 2026-12-15 · Phase 2 sidebar status bar

- The user saw the history blur stop below the status bar. In `ChatHistoryDrawer.kt` the drawer now handles only the side and bottom insets. In `ChatBackdrop.kt` the measured header controls take the safe top inset and existing 3 dp gap. The list and blur extend behind the system icons, following Mangi-11’s Eta revision `0fbbd4b` in `ConversationPaneChrome.kt` and `ConversationPanePanel.kt`.
- No verification commands or device run. With blur enabled, scroll a long history behind the clock. Expect a continuous fade, sharp system icons and controls below the status bar. Return to the top and confirm the first row remains clear of the header.

### Entry template

- **Date and phase** — …
- **Work completed and files changed** — …
- **Checks run, results and remaining issues** — …
- **Phone checklist** — Number each action and its expected result, or record N/A and explain why.
- **User’s result** — Awaiting reply, confirmed, or issue reported. Include any fixes and retest result.
- **Next action** — …
