# Eta UI progress

[Implementation plan](README.md) · [AI workflow and phone testing](README.md#ai-workflow-and-phone-testing)

**Next action — Phase 3 and composer retest.** Use the latest checklist for dropdowns, navigation glass and the input surround. Await the user's result before Phase 4. Individual phone results for Phases 1 and 2 remain unreported. Build, compile, test, lint, install and other verification commands require an explicit request in the current prompt.

| Phase | Status | Phone test |
| --- | --- | --- |
| [0 · Baseline](00-baseline.md) | Complete | User requested Phase 1 after retest |
| [1 · Appearance and type](01-appearance.md) | Awaiting phone test | Pending, uncompiled |
| [2 · Glass and interactions](02-glass-and-interactions.md) | Complete | User approved proceeding to Phase 3 |
| [3 · Chat frame and header](03-chat-frame.md) | Awaiting phone test | Pending, uncompiled |
| [4 · Message rendering](04-messages.md) | Not started | Pending |
| [5 · Composer and footer](05-composer.md) | Controls and input surround trial | Pending, uncompiled |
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

### 2026-12-15 · Phase 2 approval and Phase 3 dependencies

- The user approved moving on from Phase 2. The sidebar and empty-chat retests have no separate reported outcome.
- At the user's request, reviewed Phases 0–7 together. The app and probe now use the same `libs.bundles.eta.chat` in `gradle/libs.versions.toml`, `app/build.gradle.kts` and `scripts/eta-ui-probe/build.gradle.kts`. It includes Miuix UI, icons-symbol, glass, blur, material, squircle and core at 0.9.5-rc06 and AndroidX Navigation Event Compose 1.2.0. Several were already transitive dependencies. Symbols are used throughout the pass, squircle surfaces in Phases 4–6 and navigation events in Eta's pane Back handling. The existing Markdown, math, media and test libraries cover the other planned work. No further dependency edits are planned for this guide.

### 2026-12-15 · Phase 3 chat frame and header

- **Reference and attribution.** Adapted Mangi-11's [Eta revision 0fbbd4b](https://github.com/Mangi-11/Eta/tree/0fbbd4b0b1a3559815bbc3f2cb830db529775e95) on 2026-12-15, GPLv3. Under `app/src/main/kotlin/io/github/mangi/eta/ui/` the sources are `app/AgentAppShell.kt`, `components/{TopBarBackdrop,TopBarButtons,AgentModelPicker,SymbolIcons,GlassBackdrop}.kt`, `components/pane/ConversationPaneChrome.kt`, `components/chat/AgentChatBody.kt` and `layout/AdaptivePageLayout.kt`. The symbols and controls use the pinned Miuix modules under the [Apache 2.0 notice](../../app/src/main/assets/licenses/miuix-Apache-2.0.txt). The pre-change images in `output/eta-ui/comparison-KXiCkz/` informed the work. No updated capture was made.
- **Header.** `ChatHeader.kt`, `ChatCircleButton.kt` and `ChatBackdrop.kt` use Eta's 60 dp row, 12 dp margins, 44 dp glass buttons and 28 dp symbols. Buttons sample the progressive band. Basic mode uses a solid rimmed circle. The larger measured action group reserves space on both sides. AntiGem's fading title and project/status replace Eta's model pill, including in a fresh draft. The dot, project picker, eligible title long press, nested Back, setup tip and running indicators remain. The screen-awake explanation opens in a scrollable dialog. Compact layouts also offer secondary actions in More.
- **Navigation.** `ChatScreen.kt`, `ChatHistoryDrawer.kt`, `TeamChatScreen.kt`, `AuthPreferences.kt`, `SettingsDialog.kt` and the English header hint use More by default and retain saved shortcuts. New chat is first in More, direct in history and available as a pinned button. Extra buttons move to More in saved order. Conversation actions keep their original eligibility and confirmations. `ChatViewModel.kt` keeps pending copies and unsent attachments with the in-memory draft across switches. Agent handoffs retain their existing carry behavior.
- **Frame.** `ChatFrame.kt` and `ChatScreen.kt` measure the header and complete footer through the scaffold. The list extends behind both, with 10/14 dp additional clearance, a 1 dp end marker and an 820 dp content cap. Selection, prompt controls and suggestions use the clear area. The keyboard and navigation bar share one bottom inset. The frame uses Eta's footer fade now, leaving capsule styling and the taller editor for Phase 5. Welcome content has a 620 dp cap and yields artwork below 420 dp. `PromptNavigator.kt`, `ChatJumpButton.kt` and `JumpButtonSetting.kt` use the scroll limit and a centered 40 dp default control with an 18 dp arrow, 8 dp clearance, Regular shadow and Eta's fade and scale timings. Saved offsets, opacity and idle settings remain available.
- **Outstanding.** No builds, compilation, tests, installs, verification commands or device runs. Dependency resolution, older Android behavior, gesture handling, draft switches during uploads and visual parity are unverified.

**Phone checklist for AntiGem Dev**

1. Enable Blur effects on a supported phone. Open a new chat. Check the circular sidebar and More buttons, centered title and project line. Tap the dot for status and the project for the picker. Send a message. The project should now open status where available and never switch the active workspace.
2. Leave a draft with a file in an existing chat. Try More → New chat and the history New Message button. Each should switch once without carrying that file or stopping work. Return to the previous chat and check the draft. Pin New chat and several shortcuts in Appearance. Check the title stays centered and surplus actions are reachable in More.
3. Scroll a long reply from start to end. Both ends should clear the bars. Open the keyboard, grow and expand the editor, then collapse it while reading older text. Check the same passage, selection and horizontal code scrolling. Jump to latest during streaming and check the tail follows once.
4. Long-press an eligible title, inspect the running-work explanation, open a subagent and use Back. Check the read-only note, floating window controls and a narrow window. Disable blur and check the same actions with solid circles.

**User result** — Awaiting reply. Record issues and retest before starting Phase 4.

### 2026-12-15 · Keyboard movement while opening menus

- The user reported that opening a chip with the keyboard visible causes a second movement across the app. The symptom predates the redesign. A likely cause is a popup or sheet measuring its opening position while the keyboard changes the available space.
- Added shared Material dropdown and bottom sheet handling in `ui/components/ImeOverlays.kt`. Touch dropdowns keep the editor's keyboard where possible. Focus-taking menus and full sheets request dismissal and wait for current and target insets to settle before opening. The wait applies only at entry, with a 700 ms fallback for stale insets. An already closed keyboard adds no delay. The terminal's existing non-focusable menu remains independent.
- `ChatMenuHost.kt` uses the same timing for the anchored glass and basic paths. `ChatScreen.kt` delegates model and thinking sheet dismissal timing to the shared implementation. No dependencies changed.
- No build, verification commands or device runs. The reported motion and fix remain unconfirmed on a phone.
1. Type a draft in a new chat. Open a short Effort menu or **+**. Expect the keyboard to remain visible and the menu to open once. Dismiss and check the draft.
2. With the keyboard up, open the agent, approvals and full model pickers. Expect the keyboard to close and each sheet to settle in one motion. Use model search and confirm the sheet stays open.
3. Repeat with the keyboard down, with blur off, and in another screen such as Files or Settings. Check immediate opening, outside tap, Back and selection.

### 2026-12-15 · Dropdown compile failure and composer controls trial

- **Reported build failure.** The user's `:app:compileDebugKotlin` failed in `GitSourceControlView.kt` at lines 229 and 325. The shared dropdown migration renamed two early returns inside ordinary Material menu items. Restored both labels to `return@DropdownMenuItem`. Compilation after the correction remains unconfirmed.
- **User choice.** Implemented option 1 ahead of the rest of Phase 5. `AgentControlMenu.kt`, `ChatChoices.kt`, `AgentPicker.kt`, `ChatInputBar.kt` and `ChatScreen.kt` replace the scrolling chip strip with a sliders button next to **+**. The new-chat agent picker remains separate. The menu uses the existing anchored glass or solid host. Short effort lists and the Claude subagent tree expand inside it. Binary switches stay open. Detailed pickers retain the keyboard handoff. The model label stacks quota below the name when space is tight.
- **Agent behavior.** Adapted `AgyChatControls.kt`, `ClaudeChatControls.kt`, `OpenCodeChatUi.kt`, `CodexChatUi.kt`, `DshChatUi.kt`, `LocalChatUi.kt` and `PromptNavigator.kt`. Mode indicators use agent-specific colors and status descriptions. The agent listeners, full pickers, approval checks and dialogs live outside the popup. Tap Prompts for the list or hold for the arrows. The rest of Phase 5 and Phase 4 are still pending.
- **Attribution.** AntiGem's popup layout is original. The Tune symbol and press, anchored popup and selection patterns follow Mangi-11's [Eta revision 0fbbd4b](https://github.com/Mangi-11/Eta/tree/0fbbd4b0b1a3559815bbc3f2cb830db529775e95), GPLv3, `ui/screens/providers/ProviderModelsTab.kt` and `ui/components/chat/AgentChatInputBar.kt`, adapted 2026-12-15. Uses the existing Miuix symbols and glass bundle. No dependency changes.
- **Verification outstanding.** Updated `NewChatAgentPickerTest.kt` for the composer button, toggle, and single action. No builds, tests, installs, verification commands or device runs.

**Phone checklist**

1. In a new chat, type a draft and tap the sliders next to **+**. Expect a single popup, no horizontal control strip, and no change to the keyboard or draft. Try a toggle and expand Effort. Check selected values, the full picker and return to the editor.
2. Switch agents. Check that only supported actions appear, including permission modes, context, local settings or subagents as applicable. In an existing chat, tap Prompts and then try its long press.
3. Scroll and open the controls during a reply. Check Stop, queueing, restricted actions, large text and a narrow window. Repeat with blur off and check Back and outside dismissal.

**User result** — Awaiting the user's build and phone results.

### 2026-12-15 · Revised dropdowns, floating navigation and input surround

- **User feedback.** Inline reasoning choices were hard to scroll and tap. The user requested short dropdowns for simple choices, a taller controls menu, a narrower and taller header More menu, glass navigation pills and a seamless background around the curved composer.
- **Controls.** `AgentControlMenu.kt`, `ChatMenu.kt`, `ChatMenuHost.kt` and the Antigravity, Claude Code, OpenCode, Codex and DeepSeek Harness controls now show one list at a time at the sliders anchor. Choice names and a checkmark replace inline expansion and explanatory sheets. Back and Escape return to the main controls. The agent controls cap is 620 dp with 44 dp rows or 48 dp with TalkBack. Antigravity Custom opens Settings. Running restrictions, model-specific options, subagents and provider confirmations remain. The full model picker, local configuration and context dialogs remain separate.
- **More.** `ChatHeader.kt` and `ChatHistoryDrawer.kt` request 176 dp for New chat alone or 248 dp for longer lists at normal text size, allowing up to 304 dp as text scales. The height cap is 720 dp. Both menu hosts constrain these sizes to the available window and keyboard space.
- **Navigation.** `MainActivity.kt`, `ChatBackdrop.kt`, `PageOverview.kt`, `FloatingSwitcherWidget.kt` and `PromptNavigator.kt` share the header button material, stroke and Regular shadow. The main and overview pills sample the visible Compose page. Chat and history reuse their existing sources. Private Space, the overview, native IDE, browser and terminal pages, and unsupported or blur-off windows use a themed solid fallback. The widget retains its gestures and saved position.
- **Input.** In `ChatInputBar.kt` removed the full-width surface color under the capsule. The margins now expose the existing chat fade. The input keeps its taller editor, with 24 dp corners, 14 dp top and side margins and 10 dp bottom margin.
- **Attribution.** Adapted the control glass and input surround from Mangi-11's [Eta revision 0fbbd4b](https://github.com/Mangi-11/Eta/tree/0fbbd4b0b1a3559815bbc3f2cb830db529775e95), GPLv3, `ui/components/pane/ConversationPaneChrome.kt`, `ui/components/chat/AgentChatBody.kt` and `AgentChatInputBar.kt`. Menu dimensions and choice navigation are AntiGem adaptations. No dependency changes.
- **Verification outstanding.** Extended `NewChatAgentPickerTest.kt` with choice navigation and selection. No builds, tests, installs or verification commands were run.

**Phone checklist**

1. With a draft and keyboard open, tap sliders and choose Reasoning. Only its choices should remain. Use Back, then select a value and reopen to check the mark. Repeat with permissions or mode. In Antigravity check Default, Full machine, Turbo and Custom. Custom should open Settings.
2. Open More on a new chat and a long existing chat. Check width, bottom action access and keyboard clearance. Repeat in a narrow window.
3. Scroll behind the editor in light and dark modes. Check all four corners for a continuous fade without a rectangular cutoff.
4. Move the navigation pill across text. Try expand, double-tap, drag and lock. Check prompt arrows and the solid fallback with Blur effects disabled.

**User result** — Awaiting reply.

### 2026-12-15 · Header More menu height

- The user confirmed the agent dropdowns work and requested a taller header More menu only. Miuix 0.9.5-rc06's `GlassPopupColumn.kt` samples eight direct children for intrinsic height. Dividers and the title counted toward that limit, so increasing only the maximum height left later actions behind a scroll.
- In `ChatHistoryDrawer.kt`, `ChatHeaderActionsMenu` now groups all its rows in one measured column. Menus with conversation actions request at least half the window height when space permits. The shared host still limits the menu to the safe area and keyboard. A fresh chat with only New chat stays compact. Width and agent menus are unchanged.
- No build, test or verification commands run. On an existing chat, open More with the keyboard closed and then open. Check that the action list uses the available height and the last action stays reachable. Repeat with blur off.

### 2026-12-15 · Chat sidebar icon

- At the user's request, restored AntiGem's three-line Material Menu icon in the chat and Teams headers. `ChatCircleButton.kt`, `ChatHeader.kt` and `TeamChatScreen.kt` keep the 28 dp icon slot and 44 dp glass circle adapted from Mangi-11's [Eta AgentAppShell.kt](https://github.com/Mangi-11/Eta/blob/0fbbd4b0b1a3559815bbc3f2cb830db529775e95/app/src/main/kotlin/io/github/mangi/eta/ui/app/AgentAppShell.kt). Nested chats still use Back.
- No verification commands run. On the phone, tap the three lines to open history from chat and Teams.

### 2026-12-15 · New-chat agent dropdown

- Replaced the compact selector's bottom sheet in `CompactAgentPicker.kt` with the shared anchored menu. `ChatMenuHost.kt` supports centered placement in glass and solid modes. Other menus retain end alignment. The picker keeps the current selection, agent status, hold-and-slide gesture and Teams and Jarvis shortcuts. The full badge row remains unchanged.
- Adapted the centered anchor and matching trigger visual from Mangi-11's [Eta AgentModelPicker.kt at 0fbbd4b](https://github.com/Mangi-11/Eta/blob/0fbbd4b0b1a3559815bbc3f2cb830db529775e95/app/src/main/kotlin/io/github/mangi/eta/ui/components/AgentModelPicker.kt), GPLv3. AntiGem uses a 280 dp width and a 520 dp height cap, constrained by available space.
- No builds, tests, installs or verification commands run. In a new chat, type a draft and tap the agent pill. Check centered placement, keyboard retention, selection and draft preservation. Try Back, hold and slide, and the solid fallback.

### 2026-12-15 · Instant jump to latest

- The user reported lag when tapping the down arrow far from the end of a long chat. Restored AntiGem's instant `scrollToItem` in `ChatScreen.kt` in place of the animated scroll adapted from Mangi-11's [Eta AgentChatBody.kt](https://github.com/Mangi-11/Eta/blob/0fbbd4b0b1a3559815bbc3f2cb830db529775e95/app/src/main/kotlin/io/github/mangi/eta/ui/components/chat/AgentChatBody.kt). Kept the bottom anchor after the optional working row, the button's fade and scale, and stream following.
- No build, tests or verification commands run. From the first message of a long chat, tap the down arrow. Expect the latest message immediately and continued following during a reply.

### 2026-12-15 · Agent picker close animation

- The user saw selection close immediately while outside dismissal animated. Switching agents recreated the draft and removed the conversation-scoped anchor. In `CompactAgentPicker.kt` the checkmark and pill preview now update immediately. The selection runs once when the popup releases its anchor after the exit animation. Switching chats or removing the picker cancels the pending choice. Hold-and-slide keeps its direct action.
- Adapted the pending selection pattern from Mangi-11's [Eta AgentModelPicker.kt](https://github.com/Mangi-11/Eta/blob/0fbbd4b0b1a3559815bbc3f2cb830db529775e95/app/src/main/kotlin/io/github/mangi/eta/ui/components/AgentModelPicker.kt), GPLv3, using AntiGem's menu lifecycle for timing.
- Added a regression case to `NewChatAgentPickerTest.kt`. No build, tests or verification commands run. Compare selecting a different agent with tapping outside in both blur modes. Check the return animation, draft retention and single selection with system animations disabled.

### Entry template

- **Date and phase** — …
- **Work completed and files changed** — …
- **Checks run, results and remaining issues** — …
- **Phone checklist** — Number each action and its expected result, or record N/A and explain why.
- **User’s result** — Awaiting reply, confirmed, or issue reported. Include any fixes and retest result.
- **Next action** — …
