# Phase 7 · Verify the chat pass

[Plan](README.md) · [Previous · Sidebar](06-sidebar.md)

**Status.** This is the test plan for implementation. No device results are claimed. Use debug builds and physical devices. Record untested cases explicitly. Chat sign-off is an internal milestone. Public release waits for the rest of the application.

## 1. Build a repeatable comparison

1. Use the same physical Android 14+ phone for Eta and AntiGem. Record device, OS, refresh rate, window size, locale, display density, font scale, keyboard, navigation mode, app revisions and Miuix version. Compare identical synthetic content at the same scroll offset and keyboard height.
2. Start with classic Light and Dark, 100% text settings, default display size and blur off. Check measured dp, sp, line breaks and resolved colors before testing effects. Compare equivalent roles, such as project versus model subtitle. Use the same title and subtitle strings for width tests where possible.
3. Capture the same frames with blur on. Use a numbered list with alternating dark and bright lines. Stop with one line behind the header, then the input, then the history dock. Behind the chat controls the background detail should soften while the title, draft and caret stay sharp. History, its dock and its menus should stay solid with blur on or off. Capture the start, midpoint and end of a menu transition and drawer drag.
4. Compare typography and solid patches at native resolution. A full-screen pixel diff will flag intentional differences. Mask status bar time, cursor blink and live content. Account for project/status replacing model, taller composer, agent-specific controls and customized shortcuts. Investigate every other visible discrepancy.
5. Repeat the unsupported path on a physical API 24 device if available, an Android 12 device and a supported device with effects disabled. Include Android 13 for the first supported shader path. Eta itself requires Android 14. Use AntiGem’s solid reference on older systems.

## 2. Test fixtures and expected results

Use a fixed transcript or debug fixture for layout comparisons. A fresh model response is variable. For live behavior repeat the relevant rows with each available agent.

| Fixture | Interaction | Pass condition |
| --- | --- | --- |
| Empty, connecting, signed out, offline, retry | Open a project and switch agents | Correct primary action. Agent picker, notices and editor never overlap. |
| Long title and project, cloud and outside workspace | Tap label, dot, Back and More. Long-press title. | Correct semantics, ellipsis and destination. Only eligible shortcuts appear. |
| Repeated prose, H1–H6, bold, lists, inline code, quotes and tables | Compare at rest and after reload | Same wrapping, heading hierarchy, table movement and paragraph rhythm as the reference. |
| Mixed scripts, emoji, combining marks and RTL | Stream, select across rows and copy | No broken clusters, duplicate text, missing glyphs or mirrored code. |
| Large code block, diff, command output and nested tools | Expand while streaming and scroll sideways | Stable item key and viewport. Output loads on demand. No sidebar steal. |
| Approval, question, error, summary and checkpoint | Fold nearby steps, answer, cancel retry | Pending actions remain visible and fire once. Confirmations retain their meaning. |
| Images, audio, video, math, Mermaid and interactive page | Open, scroll, return and rotate | Correct preview and actions. No blank sample, duplicate player or lost state. |
| Drafts of 1, 3, 6 and 20 lines | Toggle keyboard, expand, collapse and switch chats | One-line height retains AntiGem baseline. Selection, undo, composing text and draft stay with the right chat. |
| Attachment-only message, failed upload, offline send, queue and recording | Paste, remove, retry, cancel and stop | No accidental send, orphaned attachment, hidden Stop or duplicate request. |
| Effort Off/On, three efforts, 8 simple models, 9 models and grouped quotas | Change choice at top and bottom with keyboard open | Toggle, popup or sheet follows Phase 5. Correct selected value, quota and focus after closing. |
| Pinned, archived, workspace, team, Jarvis and child sessions | Filter, search message contents, long-press last row and cancel delete | Correct order, parent reveal, accessible last action, unchanged active chat. |
| Long history with a live tail | Load older pages, jump to prompt, go to latest, reopen | No reparse of unchanged history, false auto-follow or jump when earlier messages arrive. |

## 3. Exercise configuration and migration

- [ ] Fresh install follows System. Force Light and Dark, then switch back. Compare every classic color role in [Phase 1](01-appearance.md).
- [ ] Test the ten palette styles, System and eight explicit accents using parameterized resolver checks. Inspect representative dynamic pairs on the same phone. Pure black only applies to dark Monet.
- [ ] Restore with default, custom, missing and malformed legacy IDs and a saved picture. Migrate twice. Retain explicit mode, text sizes and dormant user files. After stage C, no wallpaper decodes or old choices reappear.
- [ ] During migration open the existing Themes route, quick panel, settings search, tools and terminal. Check fallback colors and readable controls. After handoff verify every entry reports the same active selection. Keep fallback deletion pending until the full app has moved.
- [ ] Change app text size alone, then chat size alone, then Android font size. Check both chat windows, anchored menus and sheets. Reset to defaults and compare line breaks again.
- [ ] Try a narrow window, landscape cutout, three-button navigation, gesture navigation and split-screen across 600 and 840 dp. Open the keyboard in chat and history separately. Confirm no double bottom gap.
- [ ] Use TalkBack, D-pad, keyboard Escape, reduced animations and system haptics off. Verify focus order, current selection, labels, visible focus and action count. Check an interrupted swipe and a dismissed popup never leave invisible controls.
- [ ] Change blur with the keyboard visible, while streaming and with the drawer open. Check cold launch and return from background. Confirm there is no shader initialization on unsupported devices.

## 4. Add regression coverage

Extend the existing instrumentation cases alongside implementation. Preserve behavioral assertions if the popup host changes from a separate window to an in-tree overlay.

| Existing tests | Cases to add |
| --- | --- |
| [ChatMenuTest](../../app/src/androidTest/java/ai/antigem/ui/components/ChatMenuTest.kt) | Anchor moves, keyboard shown, one tap, final item reachable, one dismissal, restored focus |
| [ChatPickerSheetTest](../../app/src/androidTest/java/ai/antigem/ui/components/ChatPickerSheetTest.kt) | Short and long sheets, query filtering, selected model visible, no clipped moving surface |
| [NewChatAgentPickerTest](../../app/src/androidTest/java/ai/antigem/ui/components/NewChatAgentPickerTest.kt) | Fresh chat, startup, offline and expanded input with different scales |

Add unit coverage for scheme resolution, idempotent migration, the blur capability matrix, Markdown gaps, model threshold, drawer gestures, immediate chat selection and independent text scales. Run the Settings index generator after appearance controls change. Check [the existing chat tests and memory soak](../chat_fixes/11-testing.md) for history and playback regressions.

## 5. Measure the cost and close the phase

1. Repeat each Phase 0 run at least three times under comparable thermal conditions. Compare baseline, updated basic rendering and updated glass on the same phone. Separate cold opens from warm reopens.
2. Use [ChatPerf](../../app/src/main/java/ai/antigem/ui/chat/ChatPerf.kt) for tap-to-first-rows, row parsing and memory. Use Android frame tracing for median and p95 frame times, missed frames and GPU work. Record the display deadline, for example 16.7 ms at 60 Hz or 8.3 ms at 120 Hz.
3. Run a 30-second stream while typing and scrolling, three long flings, ten drawer open/close cycles and ten popup open/dismiss cycles. Check that layer allocations settle after idle. With blur off, require zero glass capture and blur work. With it on, history should never sample and dismissed overlays should stop sampling.
4. Investigate repeatable regressions against the same-device baseline. Start with duplicate capture, layers hidden behind menus, full-feed recomposition and unnecessary remeasurement. Retain basic rendering as the fallback for an affected device. Never remove history limits or shorten responses to make an effect seem faster.
5. Record the result per case. If a capability was unavailable, write “untested” and the device or fixture still needed. Keep failures open until corrected.

| Device / revision | Mode and fixture | Expected | Observed and evidence | Result |
| --- | --- | --- | --- | --- |
| To be measured | Baseline / basic / glass | Phase-specific check | Screenshot, trace or test name | Pending |

**Phase complete when** the matched surfaces pass visual comparison, differences are documented, behavior survives both rendering paths and there are no unresolved input, accessibility, history or performance regressions. The final removal of the two fallback themes belongs to the full-app handoff.

[Return to the phase index](README.md)
