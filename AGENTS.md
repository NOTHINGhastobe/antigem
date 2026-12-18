
## For every AI agent (all models)
- For work in the [multiplatform and Device Link roadmap](docs/multiplatform_guide/README.md#verification-permissions), the user grants standing permission to compile Kotlin and run automated tests that require no installation. The user handles installs.
- Outside that exception, do not run compile checks, builds, tests, lint, Gradle tasks, installs or other verification commands unless the user explicitly requests that specific action in the current prompt. Such permission applies only to that prompt.
- Never use emulator in the system for testing(only if user said you in prompt to start and run inside)
- Project notes & deferred fixes live in `notes.md`; check it for known follow-up items and add future deferred-fix notes there when asked.

### Eta chat UI reference
- For Eta visual or interaction work, read `docs/eta_ui_guide/PROGRESS.md` and the relevant phase. Compare against the actual [pinned Eta source](https://github.com/Mangi-11/Eta/tree/0fbbd4b0b1a3559815bbc3f2cb830db529775e95) in `.references/Eta/` before choosing measurements, materials, icons or motion. This local checkout is ignored by Git and is for reference only.
- Under `.references/Eta/app/src/main/kotlin/io/github/mangi/eta/ui/`, start with `app/AgentAppShell.kt`, `components/TopBarBackdrop.kt` and `components/AgentModelPicker.kt` for the header. See `components/GlassBackdrop.kt`, `components/chat/AgentChatBody.kt` and `components/chat/AgentChatInputBar.kt` for the empty and populated chat backdrops, footer gradient and input glass.
- Keep AntiGem's project and agent controls and its taller editor as specified in the guide. Record adaptations and source attribution in the phase log.

### Settings design for every page and subpage
- Read [Settings design rules](docs/eta_ui_guide/08-settings/design.md) before changing Settings UI. Follow [8.alpha](docs/eta_ui_guide/08-settings/alpha.md) for Appearance and Chat & navigation. These rules supersede the earlier nested tile and summary designs.
- Match `SettingsHome` at every depth. Use shared card colors, spacing, plain 24 dp outline icons with no tile or colored background, and title-only links with a mirrored chevron. No subtitle, description, value or badge on a link. Keep search context in search.
- Put every option, checkbox, switch, choice, slider, reorder item, action and subsection in a grouped card, including single rows. Use theme roles for controls and actions. Keep previews small, clearly labeled, local to the choice and free of real side effects. Preserve necessary warnings, accessibility, search targets and caller history.

### Settings search: tag every new Settings row
Settings has a search (`app/src/main/java/ai/antigem/ui/settings/search/`). Pages are found automatically (the
`SettingsSection` enum and the agents' sub-page enums); a single row is found only when it is tagged.
When you add a row to any Settings page (switch, slider, choice, text field, action button, card title), tag it where
it is written, with the same `L.…` title text the row shows:

```kotlin
SearchableSetting(SettingsSection.TERMINAL, L.a.b.title, hint = L.a.b.description, keywords = "other words") {
    MyRow(title = L.a.b.title, …)
}
// or, when the row takes a modifier:
modifier = Modifier.searchableSetting(SettingsSection.TERMINAL, L.a.b.title)
```

- Arguments must be plain: `SettingsSection.X` (the page that shows the row), `L.a.b.c` texts (no L functions with
  `{placeholders}`, no templates, no variables), string literals for `keywords` / `page` / `jarvis`.
- Claude Code / OpenCode / Codex / DeepSeek Harness sub-pages: section `CLAUDE_PAGE` (`OPENCODE_PAGE`, `CODEX_PAGE`,
  `DSH_PAGE`) plus `page = "ENUM_NAME"`. `jarvis = "key"` only for a key of JarvisMcp's `settings` list (search then
  shows its value, a switch for true/false ones).
- No separate search file and no extra en.json text: the `generateSettingsIndex` build task writes the index from these
  tags and stops the build on a wrong argument (it names the file and line).
- Don't tag rows of user data (each server, theme, plugin) or rows that only open another page. Full notes:
  `ui/settings/search/SettingsSearchApi.kt`.

-- This whole below prompt only applies to you iig you are gemini models
## 3. Communication & User Interaction Rules

- **Answer Questions First**: When the user asks a question, points out an issue, or argues a design point, ALWAYS answer and explain directly to the user in text first.
- **Do Not Stealth-Edit Files**: Never start modifying code in silence instead of answering the user's question or addressing their direct feedback.
- **Format Parity**: Both JSON and binary gRPC return the exact same protobuf schema and fields from the daemon; never assume or claim they return different keys or formats.
- **Only do what user has told you to do**: Never touch a single line that user has not told to do, if user said to do Task X then do that nothing else not even add a signle extra space somewhere, if need such things to chagne mroe than user has asked for, alwasy explain user that you want to do this too.

-- "Dont try building release build ever"
-- "Dont try git push pull commit, stash etc ever"

-- While running new command for build/etc always check for previous if ther is runnign smae thigns then either kill it then start new or wait for old (Dont run both);

-- Always check running process before exectuing new task run(so that you dont execute same task twice or more times)

-- Always explain user every single details that you are going to change to fix or add something(Dont need line by line but still enoough) and dont start editing, alwasy explain to user, and stop there, user will respond back with continue,do it or whatever or ask you more question,arguement

- "Dont do gralew install or any install relelated command(Only applies to gemini models)


- If you are not 100% sure for someting how to do, never try to do, always ask user for direction this case without understanding what user want.
