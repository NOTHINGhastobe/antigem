# 8.3–8.4 · Personal settings

[Phase 8](../08-settings.md) · [Shared shell](foundation.md) · [Next · Device tools](setup.md)

## 8.3 · Appearance

Start with `ThemesSubScreen`, `AppearanceSubScreen`, `ThemeGallery.kt`, `ModernUiCard.kt`, `ThemeQuickPanel.kt` and [Phase 1](../01-appearance.md). Today Themes and Appearance both render the gallery. Appearance also owns chat behavior, the page switcher and the terminal launcher. Give each a single destination.

### What the user sees

```text
    ( ‹ )                         ( ⌕ )
    Appearance
    ╭─────────────────────────────────╮
    │  ◉  Sample project          ··· │
    │                 Show a sample   │
    │  A short reply with code.       │
    │  ╭ Message…                 ↑ ╮ │
    ╰─────────────────────────────────╯
    Look
    ╭─────────────────────────────────╮
    │ Theme & colors          System ›│
    │ Text size             App 100% ›│
    │ Custom fonts                   ›│
    │ Glass effects             [on]  │
    │ Welcome artwork           [on]  │
    ╰─────────────────────────────────╯
    Companions
    ╭─────────────────────────────────╮
    │ Pets                     Gemmy ›│
    ╰─────────────────────────────────╯
```

Use sample strings in the active language and the app’s real surface roles. Replace the sample with the empty chat when artwork changes so the effect is obvious. Return to the chat sample with a small two-option selector. Keep a single compact sample in view while editing. Do not mount a chat screen, parser, account fetch, web view, terminal, real composer, microphone or running pet service in a preview. Preview taps cannot send messages. Announce what changed once.

| Destination | Design and controls |
| --- | --- |
| **Theme & colors** (`THEMES`) | Compact day/night examples above System, Light and Dark. Mark the active mode and resolved appearance. Keep Monet in a separate group. When on, offer the existing palette set, System and supported accent choices, and pure black for dark Monet. A small surface/text/swatch strip shows the result. Show the saved accent even when System changes. A search for a hidden palette leads to the enabling switch with a reason. |
| **Text size** | Two groups with different samples. **App text** shows a Settings row and a dialog line, with pending percentage, Reset and Apply. Preserve current recreation semantics and the return destination. **Chat text** shows prose, a short code line and both message roles, with current scale and named presets. Avoid double scaling a sample inside an already scaled page. Keep system font scaling. |
| **Custom fonts** (`CUSTOM_FONTS`) | App, chat, terminal and code editor each have their own family, sample and file choice. Keep font sizes, terminal sessions and editor zoom independent. Preserve the Termux font file when trying built-ins. Use JetBrains Mono for code in chat. |
| **Glass effects** | One global switch and a brief cost explanation. The sample shows a foreground glyph over patterned content. Use the same availability test as the real header. Unsupported devices explain why the effect is unavailable. Turning it off detaches all captures immediately. Do not introduce separate Settings blur preferences. |
| **Welcome artwork** | Show the actual empty-state motif at a reduced size with the toggle. Keep existing artwork semantics. Preserve old theme data and leave retired wallpaper entry points retired. |
| **Pets** (`PETS`) | Selected companion preview with Show pet and existing Show now action. Follow with My pets, Pet store, Behavior, Outside the app and Power. A still image is enough until visible. Provide a no-pet state that still opens the collection. |

Keep the quick panel and onboarding on the same theme state. Display preferences for agent controls and history have moved to Chat & navigation. A small link **Customize chat controls** makes the change discoverable. Old Appearance and Themes calls remain valid.

### Pets and the store

Use `PetsSettingsScreen.kt`, `PetStoreScreen.kt` and the current built-in and pack edit branches. Keep the existing pet ID including the `pack:` form and preserve collection position.

- **My pets → Pet detail** (`PET_EDIT`). A bounded stage, Use, editable name, supported colors and Reset look. Try actions in place for speech, tap, work and mood states. Indicate which pet is active. Built-in and imported details share the same frame. Imported packs also have source and notes, art style, hue, saturation, brightness, speed, mirror, work animation, per-state own/borrowed mapping, export and confirmed deletion.
- **Behavior → Size & visibility** holds size, opacity and hiding with the keyboard. **Activity** holds wandering, frequency, sleep delay and reactions to agents. **Speech & feedback** holds bubble duration, effects and haptics. Demonstrate one action at a time. A Reset defaults confirmation names its scope.
- **Outside the app** explains overlay access before permission, shows effective status, when to show, and double-tap action. Return to this page after Android Settings. **Power** gives a one-line tradeoff for each existing preset, stillness, custom idle/movement frame rates and the current reason motion is limited.
- **Add a pet** offers pack import with inspection/error summary, the existing AI prompt flow with idea, agent, prerequisites, copy and start actions, and Pet store. **Pet store** (`PET_STORE`) has All / Installed / Updates, source filter, refresh and Add source. Detail shows a bounded preview, author, source, versions, stats, install/update/replace and Use. Keep sharing, repository links and deletion available. A failed source must not hide local pets. Decode visible thumbnails only.

**8.3 exit.** Change the palette from the quick panel, open Appearance, compare both text samples, toggle glass while scrolled, then return to an imported pet after browsing the store. No preview changes the current conversation. Verify accessibility and the unsupported-effects path.

## 8.4 · Chat, navigation and notifications

### Chat & navigation

Use the actual header and sidebar arrangements from [Phase 3](../03-chat-frame.md) and [Phase 6](../06-sidebar.md). Each leaf opens directly from a row in one of the following groups. A group heading adds no extra step.

| Group / page | First visual | Contents |
| --- | --- | --- |
| Messages / **Message details** | One reply with sample token count, time and cost | Show message stats. Show reply cost remains dependent and explains when cost is available. Preserve the existing detail sheet’s behavior. |
| Messages / **Agent steps** | The same three sample actions shown expanded and folded | Group agent steps and fold threshold. Show when the threshold applies. |
| Messages / **Links** | A sample link with the current destination symbol | Ask, in-app or external browser for chat links. A small choice list is sufficient. Never launch the sample URL. |
| Messages / **Math & diagrams** (`STEM_RENDERING`) | One small local example with a plain-text fallback | Offline bundle size, download, unpack, cancel, retry and remove. Group built-in and bundle-dependent formats separately. Keep per-library choices, the opt-in instruction sent to agents, exact injected text, and guide with syntax/examples. Load a live example only when requested. |
| Sending / **Message queue** (`MESSAGE_QUEUE`) | A pending follow-up and a running reply | Enable, automatic/manual delivery, delay, persistence, pause after error and pause after stop. Explain which values take effect when automatic delivery is off. Agents links here. |
| Layout / **Header & agent picker** | A narrow sample header with fixed project and agent context | Preserve available header buttons, visibility, limits and ordering from `ChatHeaderIconsCard`. Offer compact vs row picker from `ModernUiCard`. Show overflow on narrow screens. |
| Layout / **Sidebar** | Two synthetic history entries and a filter label | Filter icon treatment and session marker choices, including hidden, name and color variants. Show only what the current drawer can display. Preserve saved options and the titles-only default. Sidebar stays solid. |
| Layout / **Jump to bottom** | A tiny scroll area with active and idle states | Start/center/end as supported by the actual position preference, left/right edge distance, bottom gap, background and idle opacity, fade delay, Reset and Done. Preserve the meaning of physical left/right offsets in RTL. |
| Layout / **Navigation pills** (`FLOATING_PILLS`) | A small page canvas and a movable example handle | Split into the four tasks below. Keep the live switcher in its real position until the relevant setting changes. |
| Shortcuts / **Text size**, **Notifications**, **Custom commands** | Ordinary links | Reuse their canonical controls. Do not show a second switch or duplicate search result. |

### Navigation pills

Start from `FloatingPillsSubScreen` and `SwitcherOverviewSettings.kt`. Keep a small canvas above each editing task. The user can see the consequence without leaving Settings.

1. **Handle & size** — floating vs right-edge style, collapsed symbol, appropriate handle or pill size, orientation and auto-collapse including Never. Show the active style’s controls only.
2. **Pages & order** — available chat, IDE, terminal, browser, notes, files, run, Teams and conditional pages. Preserve configured visibility and ordering. Use drag handles with accessible Move up/down actions. Retain existing required pages and constraints.
3. **Page overview** — enable, open with existing or separate pill, own size, large cards / fit screen / list, keep scroll position and two-finger tap. Show the layout with neutral thumbnails. Never capture real pages.
4. **Position & lock** — keep above the editor, lock position, show lock control, long-press lock and hold duration. Include the existing reset to right center with a clear preview. Avoid hiding the only way to unlock.

### Notifications

Move `attention/ChatAlertsSettings.kt` and the vibration controls from `AgentsSetupUi.kt` into one home destination. A sample “Waiting for you” banner illustrates the choices without dispatching a notification.

- **Chat events** — master, Needs you and Finished. Show when Android notifications are off and provide the existing system handoff.
- **Presentation** — banner, sound and pop-up with their actual availability. Distinguish app preferences from Android channel state.
- **Vibration** — chat finished and attention needed. A small description distinguishes the patterns. Avoid triggering a real event as a preview.
- **Also manage** — Teams quiet hours and Jarvis announcements link to their own pages. Keep separate event owners and permission models.

### Language

`LANGUAGE` opens on current app language and a searchable installed list with native names, language direction and selection. Put **AI replies** close by with off, match app or custom language. App language and reply language are independent.

| Child | Preserve and clarify |
| --- | --- |
| **Get more languages** | Community search, saved/offline catalog, refresh, progress, pack version, authors, update one/all, retry, source and reporting links. Download and switch are distinct decisions. |
| **Language details** | Origin, coverage, outdated count, authors, version, RTL, use, duplicate, view/edit texts, export/template/JSON, share and appropriate remove/delete. Explain when built-in or community content requires a copy. |
| **Texts** (`LANGUAGE_TEXTS`) | Preserve language ID. One query, missing/outdated/translated/all filter, part filter, source and editable translation. Keep placeholder and invalid-text warnings, per-entry save feedback and the return list offset. |
| **Create or import** | Start blank or from a copy. Name, native name, code, variant, description and authors. File or clipboard import with accepted, retained and refused count and Use now/Later. Retain AI translation prompt, clipboard and community submission paths. |

### Home screen

Use `HomeScreenSettings.kt` and the terminal launcher controls currently in Appearance. Keep these pages distinct from the in-app navigation pills.

- **Widgets** — miniature widget, add/status and launcher fallback. **Widget appearance** holds theme/wallpaper color source, solid/glass/clear background and Hide chat names. Use invented titles in the sample.
- **Chat shortcuts** — choose a chat and add an icon. **App icon menu** — recent chats and pinned script entries, with available slots and removal. Show examples of the icon and its long-press menu.
- **Scripts** — pick a script, choose foreground terminal/background behavior, name, add to widget or home, sort, refresh and remove shortcut. Show folder setup, hidden files and the active phone environment. Distinguish removing a shortcut from deleting a file.
- **Terminal icon** — show a separate icon and choose the existing AntiTerm or Termux appearance. Preview both name and icon, read effective launcher state and link from Terminal.
- **Shortcut security** — isolate link-key replacement and explain which existing shortcuts or widgets will need attention. Preserve confirmation. Jarvis, Antigravity voice and network shortcuts link to the owning feature.

**8.4 exit.** Find a former Appearance option by search, reorder a shortcut with TalkBack, change a queue option, return from Android notification settings, reopen a filtered translation and inspect the launcher sample. Check long localized names at enlarged scale. Preserve actual callback behavior and return destinations.
