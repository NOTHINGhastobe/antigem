# Phase 6 · Conversation sidebar

[Plan](README.md) · [Previous · Composer](05-composer.md) · [Next · Verification](07-verification.md)

**Goal.** The chat moves with the finger to reveal history. A glass header and search dock frame a calm, dense list. The current session stands out even when agent markers are hidden.

Read Eta’s [ConversationSidePaneScaffold](https://github.com/Mangi-11/Eta/blob/0fbbd4b0b1a3559815bbc3f2cb830db529775e95/app/src/main/kotlin/io/github/mangi/eta/ui/components/pane/ConversationSidePaneScaffold.kt), [motion calculation](https://github.com/Mangi-11/Eta/blob/0fbbd4b0b1a3559815bbc3f2cb830db529775e95/app/src/main/kotlin/io/github/mangi/eta/ui/components/pane/ConversationPaneMotion.kt), [chrome](https://github.com/Mangi-11/Eta/blob/0fbbd4b0b1a3559815bbc3f2cb830db529775e95/app/src/main/kotlin/io/github/mangi/eta/ui/components/pane/ConversationPaneChrome.kt) and [panel](https://github.com/Mangi-11/Eta/blob/0fbbd4b0b1a3559815bbc3f2cb830db529775e95/app/src/main/kotlin/io/github/mangi/eta/ui/components/pane/ConversationPanePanel.kt). AntiGem owns the contents through [ChatHistoryDrawer](../../app/src/main/java/ai/antigem/ui/drawer/ChatHistoryDrawer.kt), [ChatHistoryFilters](../../app/src/main/java/ai/antigem/ui/drawer/ChatHistoryFilters.kt) and [ChatScreen](../../app/src/main/java/ai/antigem/ui/chat/ChatScreen.kt).

## 1. Separate the history list from the drawer mechanism

1. Keep the current search query, agent filters, workspace groups, pinned IDs, archived state, expanded subagents, list position and callbacks above the moving surface. Retain the current list data, ordering and keys. Use one source of truth for open, closed, dragging and settling.
2. Replace the current 82%-width modal sheet presentation with Eta’s coordinated movement. Adapt the current open, close, Back and accessibility hooks before removing the old container. Never place two horizontally draggable drawers around the feed.
3. Keep the list composed across ordinary open/close cycles where affordable. Suspend backdrop capture, shimmer and hidden interaction targets when closed. Preserve focus restoration and the menu-tip anchor. Opening the separate artifacts panel or floating terminal must keep the covered content out of TalkBack traversal.

## 2. Match the movement

| Behavior | Phone / narrow window | Wide window, at least 840 dp |
| --- | --- | --- |
| Width | Smaller of 84% of available width and 340 dp | 28% of available width, clamped to 280–320 dp |
| Chat | Translate at full width | Lay out in remaining width, recenter the feed |
| Edge | Black scrim up to 16% light or 34% dark | 1 dp divider up to 65% opacity |
| Spring | Damping 1.0, stiffness 146, visibility threshold 0.5 px | Damping 0.94, stiffness 380 |

1. Measure using actual window width and platform density. Recalculate anchors after folding, rotation and split-screen changes. Use pane width in pixels for motion. Resolve zero or invalid widths to the closed state.
2. For a narrow window, clamp displacement `d` to `0…width`. Move chat by `d` and history by `d − width`. Multiply the scrim by `d / width`. At half travel, half the pane is visible and the text in chat has not rewrapped. Settle at the halfway threshold for slow drags and honor fling direction. Mirror start/end for AntiGem’s RTL layout.
3. Read continuous progress during layout and drawing. Avoid recomposing or reparsing every message on each frame. Keep the same anchor when switching to docked mode. In docked mode remove the full-window drag and let the header button collapse or expand the column.
4. Keep horizontal tables, code, image gestures, selection handles, interactive content and system Back usable. Give an active child gesture priority. While a narrow drawer is open, tapping dimmed chat dismisses it without activating the message below. Close a menu or search first, then the pane, then the conversation.

## 3. Lay out the history pane

| Region | Placement |
| --- | --- |
| Header | Safe top inset, 56 dp row, 16 dp side padding. AntiGem label at start and Eta’s New Message glass button at end, 44 dp with a 28 dp glyph. |
| Shortcuts | 12 dp side margin, 16 dp card corners, 48 dp rows, 22 dp symbols and 13 dp icon-to-label gap. Use existing destinations. |
| Filters | Preserve the current horizontal agent filters, All, Jarvis and Teams when available. Keep archive and date/workspace grouping accessible from the history heading. |
| Sessions | Pinned first, then existing date sections or collapsible workspace groups. Preserve current project, active thread and nested subagents. |
| Bottom dock | Glass search capsule and compact action buttons above bottom safe area. Keep Settings and an overflow for secondary actions. |

1. Use `surfaceVariant` for the pane. Use `background` for raised blocks in light mode and `surfaceContainer` for them in dark mode. Use an independent list backdrop while revealed. Keep backgrounds opaque behind names.
2. Use a 12 dp list margin. Give the first section 18 dp above it, later sections 20 dp and all labels 6 dp below. Use 13 sp Medium for labels. Give rows a 46 dp minimum height, 14 dp rounded corners, 2 dp separation and 12 dp horizontal content padding. Let extra labels grow the row.
3. Use 15.5 sp Normal for titles and Medium for the selected session. Use 12 sp secondary text with a 2 dp gap for project, time or run state. Avoid repeating the project in every row when already grouped by workspace. Keep a concise accessible summary with full names.
4. For the current chat use the raised card color in light mode and white at 9% opacity over the pane in dark mode. A 6 dp active-run dot with 8 dp separation indicates work independently of selection. Preserve actual waiting and error states. A hidden agent marker must not hide pending decisions.
5. Keep AntiGem’s marker modes, nested indentation, expand/collapse affordances and member identity. Opening a child should reveal its parents and correct group. Preserve “show more” and jump-to-current behavior. Recalculate indices when inserting headers or shortcuts. Prefer session keys to fixed row counts.
6. Apply [Phase 2’s bands](02-glass-and-interactions.md) to the history header and bottom dock. Ramp top opacity over the first 24 dp scrolled and bottom opacity over the last 24 dp of content remaining, including after-content padding. A short list fitting between the controls has neither band active. Measure bar heights and reserve their space inside the list.

## 4. Make search and quick actions fit

1. Move the existing inline query into Eta’s bottom search capsule. Keep one query source. Use a 44 dp dock height, 10 dp vertical padding, 8 dp gaps and 44 dp buttons with 20 dp icons. Handle safe corners and keyboard insets only on the revealed pane.
2. When focused, expand search into the buttons’ space using damping 0.88 and stiffness 360. Fade and slide actions together, disable hidden targets, then show Clear and Close. Keep the field mounted so text selection and keyboard composition survive the animation.
3. Filter the current list while typing. Keep **Search message contents** available with its original time and workspace filters, result count and jump target. Show separate states for no history, no matches and loading. Closing search clears the query, releases focus and restores the earlier filter and list position.
4. Keep Settings, appearance quick panel, accounts, Mini Apps and Connect to PC reachable with existing visibility conditions. Use existing shortcut rows or overflow when needed. The appearance shortcut follows [the theme handoff](01-appearance.md). Retain archive, grouping and exit confirmation. Do not import Eta-specific services or create destinations solely to fill a slot.

## 5. Keep actions attached to their row

- A tap switches once, keeps the previous draft and closes only a narrow pane. New chat uses the [same action as the header](03-chat-frame.md). Canceling a drag must never select a conversation.
- A long press gives one haptic, keeps the chat closed and opens an anchored menu. Reuse `chatActionGroups`. Preserve pin, rename, share, export, shortcut, agent-specific, archive and delete actions where applicable. Keep confirmations and running-subagent restrictions.
- Near the bottom, position the menu above the row. With a long menu, allow internal scrolling to the final action. If filtering removes its anchor, dismiss it. Run delayed actions against the original ID. Return focus to the originating row or the nearest remaining one after deletion.

**Exit check.** Open and close midway through a stream, search and clear, change grouping, find a pinned child, long-press the last session and cancel deletion. Resize across 840 dp. Confirm the same session, draft and reading position survive and the hidden pane does no rendering work.

[Next · Verification →](07-verification.md)
