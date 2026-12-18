# Migration record

[Start here](README.md) · [Android evidence](ANDROID.md) · [Acceptance](RELEASE.md)

**[DL05 · Discovery and connection recovery](../device_link_guide/DL05.md) · Source complete, evidence pending.** Next in sequence when requested — [DL06 · Host permissions and revocation](../device_link_guide/DL06.md). Preserve the original Android path while [00](00-baseline.md) and [DL00](../device_link_guide/DL00-inventory.md) evidence is outstanding.

Use Planned, Active, Source complete, Evidence pending, Blocked, Accepted or Reopened. Enter evidence per target. Use N/A only for a documented platform boundary. A row marked Source complete is still open. A narrow rollback reopens its dependent evidence.

Use this single ledger for both guides. Headless means the standalone Go service. Record pair direction, protocol, runtime role and permission state with Device Link results.

| Phase | State | Android | macOS | Windows | Linux | Headless | Handoff |
|---|---|---|---|---|---|---|---|
| [00 · Android baseline and scope](00.md) | Evidence pending | A1–A11 pending | Intel host recorded | Host unconfirmed | Host unconfirmed | VPS unconfirmed | [Reference and gaps](00-baseline.md) |
| [DL00 · Scope, peer identity and migration inventory](../device_link_guide/DL00.md) | Evidence pending | Legacy and 32-bit runs pending | Pair pending | Pair pending | Pair pending | Attach pending | [Routes, identity and workloads](../device_link_guide/DL00-inventory.md) |
| [01 · Isolated desktop build](01.md) | Evidence pending | A1, A11 pending | Host details pending | Launch pending | Launch pending | N/A · JVM window only | [User reported launch success, host unspecified](01.md#selecting-the-desktop-build) |
| [02 · Localization and generated text](02.md) | Evidence pending | A1, A10, A11 pending | 3 tests passed, live UI pending | Locale checks pending | Locale checks pending | N/A · Kotlin UI only | [Shared generator and pack locations](02.md#source-handoff) |
| [03 · Protocol generation](03.md) | Evidence pending | A1, A2, A11 and linkage pending | 8 tests passed | JVM fixtures pending | JVM fixtures pending | N/A · Kotlin client only | [Generation, dependencies and fixtures](03.md#dependency-decision) |
| [04 · Chat models and agent identities](04.md) | Evidence pending | Debug compile and 38 tests passed, A1/A2/A11 pending | 5 model tests passed | JVM fixtures pending | JVM fixtures pending | N/A · Kotlin clients only | [Shared sources and persistence](04.md#source-handoff) |
| [05 · Trajectory processing and inline media](05.md) | Evidence pending | Debug compile and 28 tests passed, phone pending | 42 tests passed | JVM fixtures pending | JVM fixtures pending | N/A · Kotlin clients only | [Parser and media boundaries](05.md#source-handoff) |
| [06 · Profiles, preferences and secrets](06.md) | Evidence pending | Debug compile and 53 tests passed, phone pending | 55 tests passed, vault pending | Native paths and credentials pending | XDG and Secret Service pending | N/A · desktop JVM storage | [Owner, storage and recovery](06.md#source-handoff) |
| [07 · Bridge and hub transport](07.md) | Evidence pending | Debug compile and 63 tests passed, phone pending | 70 tests passed, live bridge pending | JVM and network runs pending | JVM and network runs pending | N/A · Kotlin clients | [Bindings and lifecycle](07.md#source-handoff) |
| [08 · Session state, drafts and durable queues](08.md) | Evidence pending | Debug compile and 65 tests passed, phone pending | 102 tests passed, real backend pending | Native storage and lifecycle pending | Native storage and lifecycle pending | N/A · Kotlin clients | [Session ownership and recovery](08.md#source-handoff) |
| [DL01 · One executable and three operating modes](../device_link_guide/DL01.md) | Evidence pending | ABI, chroot and phone pending | 25 Go tests and 3 race runs passed | Pipe and Chrome dispatch pending | Native lifecycle pending | Local role fixtures passed, VPS pending | [Roles and lease](../device_link_guide/DL01.md#source-handoff) |
| [DL02 · Private Kotlin and Go integration](../device_link_guide/DL02.md) | Evidence pending | Debug compile and 70 tests passed, phone pending | 107 JVM and 30 Go tests passed, packaged IPC pending | Handle isolation pending | Native pipes pending | Rejects interactive IPC in fixtures, service pending | [IPC, lifetime and recovery](../device_link_guide/DL02.md#source-handoff) |
| [DL03 · Identity, pairing and recovery](../device_link_guide/DL03.md) | Evidence pending | Debug compile and 73 tests passed, real Keystore pending | 112 JVM and 35 Go tests passed, native vault pending | Vault and ACLs pending | Secret Service and console pending | Synthetic operator flow passed on Mac, Linux pending | [Identity, enrollment and recovery](../device_link_guide/DL03.md#source-handoff) |
| [DL04 · QUIC sessions and encrypted fallback](../device_link_guide/DL04.md) | Evidence pending | Debug compile and 73 tests passed, phone pending | 112 JVM and 45 Go tests passed, synthetic sessions | Runtime pending | Runtime pending | Operator fixture on Mac, Linux pending | [Authenticated sessions and fallback](../device_link_guide/DL04.md#source-handoff) |
| [DL05 · Discovery and connection recovery](../device_link_guide/DL05.md) | Evidence pending | Debug compile and 78 tests passed, physical NSD pending | 117 JVM and 48 Go tests passed, multicast pending | Discovery and resume pending | Discovery and resume pending | Manual endpoint only, VPS pending | [Discovery and recovery](../device_link_guide/DL05.md#source-handoff) |
| [DL06 · Host permissions and revocation](../device_link_guide/DL06.md) | Planned | — | — | — | — | — | — |
| [DL07 · Concurrent devices and traffic scheduling](../device_link_guide/DL07.md) | Planned | — | — | — | — | — | — |
| [DL08 · Headless VPS operation](../device_link_guide/DL08.md) | Planned | — | — | — | — | — | — |
| [DL09 · Agent and workspace routing](../device_link_guide/DL09.md) | Planned | — | — | — | — | — | — |
| [09 · Desktop shell and attach mode](09.md) | Planned | — | — | — | — | — | — |
| [10 · First real Codex turn](10.md) | Planned | — | — | — | — | — | — |
| [11 · Shared theme and UI foundations](11.md) | Planned | — | — | — | — | — | — |
| [12 · Windowed chat feed](12.md) | Planned | — | — | — | — | — | — |
| [13 · Markdown, media and browser-free fallbacks](13.md) | Planned | — | — | — | — | — | — |
| [14 · Composer and interactions](14.md) | Planned | — | — | — | — | — | — |
| [15 · History, navigation and workspace switching](15.md) | Planned | — | — | — | — | — | — |
| [16 · Antigravity and cloud sessions](16.md) | Planned | — | — | — | — | — | — |
| [17 · Claude Code](17.md) | Planned | — | — | — | — | — | — |
| [18 · OpenCode](18.md) | Planned | — | — | — | — | — | — |
| [19 · DeepSeek Harness](19.md) | Planned | — | — | — | — | — | — |
| [20 · Local inference](20.md) | Planned | — | — | — | — | — | — |
| [21 · Local bridge ownership](21.md) | Planned | — | — | — | — | — | — |
| [DL10 · Device dashboard and hosting controls](../device_link_guide/DL10.md) | Planned | — | — | — | — | — | — |
| [22 · Linked devices and headless servers](22.md) | Planned | — | — | — | — | — | — |
| [23 · Accounts, providers and model controls](23.md) | Planned | — | — | — | — | — | — |
| [24 · Settings, search and localization tools](24.md) | Planned | — | — | — | — | — | — |
| [25 · MCP, plugins, skills and commands](25.md) | Planned | — | — | — | — | — | — |
| [26 · External browser extension](26.md) | Planned | — | — | — | — | — | — |
| [27 · Projects, files and attachments](27.md) | Planned | — | — | — | — | — | — |
| [DL11 · Resumable transfer engine](../device_link_guide/DL11.md) | Planned | — | — | — | — | — | — |
| [DL12 · Send, receive and shared inbox](../device_link_guide/DL12.md) | Planned | — | — | — | — | — | — |
| [DL13 · Clipboard and link sharing](../device_link_guide/DL13.md) | Planned | — | — | — | — | — | — |
| [DL14 · Notifications, replies and focus](../device_link_guide/DL14.md) | Planned | — | — | — | — | — | — |
| [DL15 · Wireless trackpad and keyboard](../device_link_guide/DL15.md) | Planned | — | — | — | — | — | — |
| [28 · IDE and editor](28.md) | Planned | — | — | — | — | — | — |
| [29 · Git, diffs and checkpoints](29.md) | Planned | — | — | — | — | — | — |
| [30 · Terminal](30.md) | Planned | — | — | — | — | — | — |
| [31 · Run and output](31.md) | Planned | — | — | — | — | — | — |
| [32 · Notes, memory and context](32.md) | Planned | — | — | — | — | — | — |
| [33 · Teams](33.md) | Planned | — | — | — | — | — | — |
| [34 · Jarvis, audio and voice](34.md) | Planned | — | — | — | — | — | — |
| [35 · Private Space](35.md) | Planned | — | — | — | — | — | — |
| [36 · Pets and motion](36.md) | Planned | — | — | — | — | — | — |
| [37 · Desktop lifecycle and attention](37.md) | Planned | — | — | — | — | — | — |
| [38 · Feature reconciliation and diagnostics](38.md) | Planned | — | — | — | — | — | — |
| [DL16 · Device status, power and find device](../device_link_guide/DL16.md) | Planned | — | — | — | — | — | — |
| [DL17 · Media and presentation remote](../device_link_guide/DL17.md) | Planned | — | — | — | — | — | — |
| [DL18 · Workspace and conversation handoff](../device_link_guide/DL18.md) | Planned | — | — | — | — | — | — |
| [DL19 · Developer workflows and remote jobs](../device_link_guide/DL19.md) | Planned | — | — | — | — | — | — |
| [DL20 · Capture from another device](../device_link_guide/DL20.md) | Planned | — | — | — | — | — | — |
| [DL21 · Real-time media transport](../device_link_guide/DL21.md) | Planned | — | — | — | — | — | — |
| [DL22 · Screen viewing and interactive assistance](../device_link_guide/DL22.md) | Planned | — | — | — | — | — | — |
| [DL23 · Webcam, microphone and audio routing](../device_link_guide/DL23.md) | Planned | — | — | — | — | — | — |
| [DL24 · Shared input and secondary displays](../device_link_guide/DL24.md) | Planned | — | — | — | — | — | — |
| [DL25 · Folder synchronization and cross-device drag](../device_link_guide/DL25.md) | Planned | — | — | — | — | — | — |
| [DL26 · User-defined automation](../device_link_guide/DL26.md) | Planned | — | — | — | — | — | — |
| [DL27 · Internet reachability and relay](../device_link_guide/DL27.md) | Planned | — | — | — | — | — | — |
| [DL28 · Privacy, failure and performance review](../device_link_guide/DL28.md) | Planned | — | — | — | — | — | — |
| [DL29 · Replace legacy connection flows](../device_link_guide/DL29.md) | Planned | — | — | — | — | — | — |
| [39 · Android performance decision](39.md) | Planned | — | — | — | — | — | — |
| [40 · macOS distribution](40.md) | Planned | — | — | — | — | — | — |
| [41 · Windows distribution](41.md) | Planned | — | — | — | — | — | — |
| [42 · Linux distribution](42.md) | Planned | — | — | — | — | — | — |
| [DL30 · Cutover and final interoperability](../device_link_guide/DL30.md) | Planned | — | — | — | — | — | — |
| [43 · Final acceptance and maintenance](43.md) | Planned | — | — | — | — | — | — |

## Handoff template

Copy a dated entry below per session. Use one entry per substep for 33, 34, 38 and any multi-part DL phase. Keep private data, command output containing credentials and actual customer content out of this file.

- Date, phase, step, status and input revision or snapshot
- Source files, actual module names and changed responsibilities
- Behaviors retained on Android and excluded from desktop
- Applicable source attribution and existing unresolved issues
- Explicitly authorized checks and links to evidence by target
- Phone comparison, noise or reason pending
- Unresolved failure, impact, owner and how to recover without data loss
- First remaining action and next phase when requested

## Decisions already supplied

- Keep Android native and prioritize phone performance.
- Extend the existing Go executable with pkg/devicelink and integrate it with Kotlin. No second networking daemon. Retire SSH-based app connectivity and the old VS Code dependency after parity.
- Desktop uses an external browser extension. Exclude embedded browsing and Mini Apps.
- Execute one phase at a time. [Standing permission](README.md#verification-permissions) covers Kotlin compilation and automated tests without installation. The user handles installs.

## Session history

2026-12-18 · Planning — documented a static Kotlin dependency and feature map and proposed phase sequence. No desktop runtime, library combination, package, device measurement or platform behavior has been validated in this pass.

2026-12-18 · Scope revision — interleaved DL00–DL30 into the existing sequence and added a server evidence column. Earlier Kotlin-only scope is superseded. All rows remain planned.

### 2026-12-18 · 00 · Android baseline and scope · Evidence pending

- Clean input `926c37d2048529cce14180f97a3fe8c05e22bf2b`. [Reference record](00-baseline.md) captures app identity, host inventory, Android startup and retention, prior issues, workload owners and desktop exclusions. Only guide records changed. No module, runtime, installed data or default server changed.
- Source and historical records only. No builds, tests, installs, emulator or device measurements requested or run. Prior Eta and chat results cannot establish current variation. A1–A11, legacy SSH, 32-bit remote access and package sizes remain open. No platform accepted.
- First remaining action for 00 is to identify a matching phone artifact, private test profile, agent versions and frozen inputs before authorized reference sampling. Keep original Android code and data available. If the input differs, open a separate sheet and retain this record. Carry transport gaps into DL00 when requested.

### 2026-12-18 · DL00 · Scope, peer identity and migration inventory · Evidence pending

- Clean input `4aeac34da39dab23e1719f21826c85e70d7f152c`. [Inventory](../device_link_guide/DL00-inventory.md) maps Android routes, SSH consumers, callbacks, agent state, queues and files to owners for 04–08 and later cutover. Source records only. No changes to app, bridge, user data, standalone SSH or browser registration.
- Same-URL tunnels can collide. Keep ambiguous queues paused and originals intact. Preserve phone features and desktop exclusions. DL01/02 own feasibility of an ABI-matched lightweight build of the same bridge. DL29 remains blocked without demonstrated remote-only access.
- No verification or device runs requested or performed. Sizes, process counts, startup, both pair directions, identical workspace names and T1/M1/I1 remain unmeasured. First evidence step is to identify matched artifacts and physical ABI coverage before authorized sampling. Recovery requires no runtime change. Next when requested is 01.

### 2026-12-18 · 01 · Isolated desktop build · Evidence pending

- Clean input `0ad648bd8c1080e9f22431fd39134574ebc197ac`. Added the standalone [desktop build](../../desktop/settings.gradle.kts), `:desktopApp`, empty resizable window, application coroutine lifetime and host packaging configuration. Shared only the catalog and wrapper. Android build files, source, channel settings, generated assets and Termux modules remain untouched. No bridge, agent, browser or Mini Apps runtime was added.
- [Version sources and limitations](01.md#version-and-packaging-decisions) include the Intel Mac runtime choice and the unresolved AGP range for future KMP UI. No Gradle, compilation, launch, package, test or device checks were requested or run. All desktop targets need resolution, resize, shutdown and idle activity evidence. Android A1/A11 and dependency isolation remain unmeasured.
- First evidence step when authorized is a desktop-only launch on the recorded Intel Mac with JDK 21. If it fails, keep the Android root invocation unchanged and isolate the failure under `desktop/`. No Android rollback is needed. Next when requested is 02.

### 2026-12-18 · 01 follow-up and 02 · Localization · Evidence pending

- User reported that desktopApp run worked before Phase 02. Input `0ad648bd8c1080e9f22431fd39134574ebc197ac` plus the local Phase 01 desktop tree and guide edits. No OS-specific or shutdown sign-off inferred.
- Extracted the Android string task to shared build source. Desktop now has an isolated buildSrc and JVM `:i18n-core` consumer. [Phase 02](02.md) records the classpath resources, local updates, ICU4J, single language invalidation and test fixtures. No Android runtime logic, stored keys, bridge or web features changed.
- No commands for verification, builds, tests or installs were requested or run. Next evidence is generation and lookup parity, live RTL switching, malformed updates, incremental rebuild behavior and Android A1/A10/A11. If desktop loading fails, retain English and disable the desktop consumer. If Android generator wiring fails, restore the original task declaration in Android i18n-core without changing assets or user packs. Next when requested is 03.

### 2026-12-18 · 03 · Protocol generation · Evidence pending

- Input `d6b85931315a6f10e9238b57d554e1f060125442` with Phase 02 edits present. Added isolated desktop `:wire-proto` and its desktopApp dependency. Both builds use the same proto inputs. Added shared app-level Wire fixtures and a desktop loopback stream fixture. No Android production code, bridge, schema, filter, shrinker or transport changes.
- [Dependency decision](03.md#dependency-decision) records Wire's 5.5.0 OkHttp request and existing Android 4.12.0 forces. No resolution, binary linkage, builds, tests or phone checks requested or run. No platform accepted. Keep A1/A2/A11 and the previous localization evidence open.
- First evidence step when authorized is to compare both consumers' production and test graphs, then verify generation and the fixtures in each build. If linkage fails, isolate the desktop dependency and fixtures without changing Android's pins. Next when requested is 04.

### 2026-12-18 · 02–03 · Desktop compilation and tests

- Intel macOS, Microsoft JDK 21, input `858f349e2802e2ce80623dd9059b9ccc86eaa1d9` with local permission edits. Reproduced `GC overhead limit exceeded` in `:wire-proto:compileKotlin` with the default 512 MiB compiler heap. [Desktop-only Gradle settings](../../desktop/gradle.properties) now allow a 4 GiB Kotlin heap with G1 and one Gradle worker. Android settings are unchanged.
- `./gradlew -p desktop :desktopApp:compileKotlin --console=plain` passed in 3m 29s. Then `./gradlew -p desktop test --console=plain` passed in 27s. DesktopLanguageTest 3, HubProtoJsonTest 4, WireProtocolTest 3 and WireStreamTest 1. All 11 passed with no skips. Generated Wire and shared hub codec warnings remain.
- Results cover desktop JVM compilation and tests on this Mac. Android, other hosts, live UI changes and packaged linkage remain open. No install or app launch.

### 2026-12-18 · 04 · Chat models and agent identities · Evidence pending

- Clean input `272dec25f47e90ee4f8708326c837d5fa75e4f87`. [Source handoff](04.md#source-handoff) covers the desktop JVM `:chat-models` consumed by `:desktopApp`, the unchanged Android library configuration and the move of Conversation and AgentKind into the existing model source tree. No platform UI, browser, Mini Apps, bridge, cache or storage changes.
- Intel macOS, JDK 21. `./gradlew -p desktop :desktopApp:compileKotlin :chat-models:compileKotlin --console=plain` passed. First desktop test run failed one new draft assertion because omitted clock defaults differed by 1 ms. Fixed the fixture to use fixed times for full comparisons and check saved draft fields independently. Production defaults are unchanged. `./gradlew -p desktop test --console=plain` then passed 16/16 with no skips, including five shared model tests.
- Android debug Kotlin passed. Unit-test compilation initially failed on stale [SettingsNavigationTest](../../app/src/test/java/ai/antigem/ui/settings/navigation/SettingsNavigationTest.kt) APIs. Updated only tests to use visit-scoped agent edits for leave guards and the current search state. The first rerun exposed a stale Claude breadcrumb. Included the documented Agents parent and covered keeping edits separately from discarding them. These tests exercise the common guard, not Android server draft creation.
- Final `./gradlew -Pandroid.builder.sdkDownload=false :app:compileDebugKotlin :app:testDebugUnitTest --tests 'ai.antigem.domain.model.ChatModelCompatibilityTest' --tests 'ai.antigem.data.agent.queue.*' --tests 'ai.antigem.ui.settings.navigation.SettingsNavigationTest' --console=plain` passed 38/38 with no skips (5 model, 5 queue file, 16 queue manager, 12 navigation). Existing compiler and deprecation warnings remain.
- No installation, emulator, device or packaging checks. Next evidence is to reopen a matching pre-change profile on a phone, check draft restoration, and compare A1/A2/A11 including Compose skipping. Windows and Linux still need JVM runs. If Android regresses, move the two definitions back to app together and detach their desktop consumer tests until resolved. Retain the stored files unchanged. Next when requested is 05.

### 2026-12-18 · 05 · Trajectory processing and inline media · Evidence pending

- Clean input `9840ab0ac0240adc3ddce164e5c4269295471637`. [Source handoff](05.md#source-handoff) records the shared `:chat-engine`, Android adapters, desktop worker bindings, cache limits and fallback. Kept parser state and locking on the existing processor. Android retains its application initialization, bridge bindings and cache names. No browser, Mini Apps, backend activation or profile migration. Existing desktop ignore rules cover the new module's build directory.
- Intel macOS, JDK 21. First desktop compile found the JVM JSON port returns untyped keys. Converted the single key to a string before lookup. Final `./gradlew -p desktop :desktopApp:compileKotlin test --console=plain` passed 42/42 with no skips. Includes 20 shared trajectory and numbered-line tests, 6 desktop media tests and the prior 16 tests. Covered partial steps, replays, changed output, unchanged object reuse, error cards, idle, 3 MiB media, URI escaping, eviction, failed storage and cancellation.
- `./gradlew -Pandroid.builder.sdkDownload=false :app:compileDebugKotlin :app:testDebugUnitTest --tests 'ai.antigem.domain.chat.*' --tests 'ai.antigem.domain.model.ChatModelCompatibilityTest' --console=plain` passed 28/28 with no skips. Includes 20 shared tests, 3 Android app error/Markdown tests and 5 model tests. Compiler warnings remain. The idle test now reflects on the processor where its fields are declared.
- No install, emulator, launch or device sampling. Android A1/A2/A4/A5/A11 pending. First compare a matched phone replay with large media, including startup cleanup, actual Android decoder and org.json behavior, parse counts, heap and first frame. Check Windows and Linux paths and permissions on those hosts. If a phone regression appears, restore the prior Android store and parser calls together while keeping the files and directory intact. Next when requested is 06.

### 2026-12-18 · 06 · Profiles, preferences and secrets · Evidence pending

- Clean input `5539481dac11d0e1b63b435879455d0a7db51aeb`. [Source handoff](06.md#source-handoff) covers desktop-only owner IDs, profile and session preferences, OS roots, language pack path reuse, private media/draft/queue locations, credential adapters and the asynchronous client factory gate. No Android source, dependency or data changes. No new module. Existing desktop ignore rules cover generated resources, test reports and build outputs. JNA is desktop-only and Jimfs is test-only.
- Intel macOS, JDK 21. `./gradlew -p desktop :desktopApp:compileKotlin test --console=plain` passed 55/55 with no skips. Includes 9 storage and 4 credential tests plus the previous 42. Covered owner changes, inactive records, restart by ID, copied files, busy lock and competing edits, damaged and future schemas, denied replacement, private directories, simulated Windows drive and UNC paths, missing and locked credentials, targeted removal and a profile edit during lookup. Review caught a permission reset before completion. Existing read-only directories now stay read-only, covered in the final run. Loaded macOS framework symbols only. Vault behavior used a fake with synthetic bytes.
- `./gradlew -Pandroid.builder.sdkDownload=false :app:compileDebugKotlin :app:testDebugUnitTest --tests 'ai.antigem.data.agent.queue.*' --tests 'ai.antigem.data.agent.opencode.OpenCodeAuthTest' --tests 'ai.antigem.domain.model.ChatModelCompatibilityTest' --tests 'ai.antigem.domain.chat.*' --console=plain` passed 53/53 with no skips (21 queue, 4 auth, 5 model, 23 chat). Existing warnings remain.
- No launch, install, packaging, emulator, physical phone or live vault operations. A1/A10/A11 and prior phone gaps remain open. Next evidence on each desktop OS is a disposable profile with real vault lock/unlock, failed deletion, restart, competing processes and interrupted replacement. Check Windows ACLs, Linux Secret Service and recovery UI when available. On failure stop activation, preserve preferences and vault entries and follow [recovery](06.md#evidence-for-completion). No phone rollback needed. Next when requested is 07. Bind the validated owner and endpoint to a cancellable transport generation before constructing clients.

### 2026-12-18 · 07 · Bridge and hub transport · Evidence pending

- Clean input `cba53545a1e72f4aaf267ea77c336b8f9cfdbfa1`. [Source handoff](07.md#source-handoff) covers the allowlisted transport sources in `:desktopApp`, Android bindings, desktop generation lifecycle, named OwnerService, authority fingerprint, bounded inspection, retry and recovery. The profile field is optional on read. Explicit binding is required for desktop attachment. Preserved phone singleton ownership, connectivity callbacks, stored keys, PC behavior and streaming readers. Credentialed clients reject redirects. No dependency changes, new module, Go changes or activation in the desktop window. Existing ignore rules cover build outputs.
- Intel macOS, JDK 21. `./gradlew -p desktop :desktopApp:compileKotlin test --console=plain` passed 70/70 with no skips. Includes 15 new loopback and policy tests with a synthetic credential store. Covered HTTP/2 and WebSocket hub calls, upgrade incompatibility, SSE resubscription, endpoint replacement during a stream, version mismatch, bad frames, gzip, refused redirect, late hub token changes, no replay on lost acknowledgement, account change and revocation after attach.
- `./gradlew -Pandroid.builder.sdkDownload=false :app:compileDebugKotlin :app:testDebugUnitTest --tests 'ai.antigem.data.agent.queue.*' --tests 'ai.antigem.data.agent.opencode.OpenCodeAuthTest' --tests 'ai.antigem.domain.model.ChatModelCompatibilityTest' --tests 'ai.antigem.domain.chat.*' --tests 'ai.antigem.data.remote.core.*' --console=plain` passed 63/63 with no skips. Initial 60 passed before adding three policy tests. One new fixture failed when Android's local JSONObject stub returned null. Switched only that fixture to the existing Kotlin JSON parser and reran successfully. Existing compiler and Gradle warnings remain.
- No install, emulator, app launch, package or device runs. Next evidence is a matched phone comparison with real bridge, hub, proxy and network transitions (A1/A2/A4/A9/A10/A11). Native OS, TLS, real vault and packaged linkage checks remain open. [Recovery](07.md#evidence-for-completion) starts by closing the affected slot and retaining all data. Next when requested is 08. Bind the session store and queues to the durable owner, cancel generation-specific operations on switch and hold uncertain sends for reconciliation.

### 2026-12-18 · 08 · Session state, drafts and durable queues · Evidence pending

- Clean input `7355e0ab7c93ae82a189b64e2e34cc46cb4ee44a`. [Source handoff](08.md#source-handoff) covers the shared AgentChatBackend, ChatSessionStore commands and flow, QueueFiles split and MessageQueueManager. DesktopApp uses an exclusive window writer, one injected backend per attached generation and an owner-bound journal for selection, drafts, attachment references and queue reservations. Android retains its composition root, callbacks, lifetime, draft paths, queue schema, no-backup files and preferences. No new module, Android dependency, Go work or desktop activation. Coroutines test is desktop test-only. Existing root and desktop ignore rules cover generated files, test reports and module build outputs.
- Intel macOS, JDK 21. Final `./gradlew -p desktop :desktopApp:compileKotlin test --console=plain` passed 102/102 with no skips. Includes 70 previous tests, 23 shared queue fixtures and 9 desktop session tests. Covered owner mismatch, signed-out rejection, contention, independent windows, suspended drafts, cursor and media restoration, adoption, reordering, double click, scoped stop, disconnect during interruption and before acknowledgement, late callbacks, explicit reconciliation, failed storage and quarantined data. Review found that editing restored chips could drop spooled bytes. Preserved media on text edits and remapped retained bytes by chip ID on reorder. The expanded fixture passed.
- Final `./gradlew -Pandroid.builder.sdkDownload=false :app:compileDebugKotlin :app:testDebugUnitTest --tests 'ai.antigem.data.agent.queue.*' --tests 'ai.antigem.data.agent.opencode.OpenCodeAuthTest' --tests 'ai.antigem.domain.model.ChatModelCompatibilityTest' --tests 'ai.antigem.domain.chat.*' --tests 'ai.antigem.data.remote.core.*' --console=plain` passed 65/65 with no skips. Added protection against overwriting an unreadable queue and losing an unconfirmed pause on another restart. Existing compiler warnings remain.
- No installation, launch, emulator, packaging or physical measurements. Both acceptance items remain open. Next compare A1/A2/A4/A9/A10/A11 on matched phones and exercise native contention, forced shutdown, real bridge reconciliation and window disposal across desktop OSes. Tests use a synthetic backend. [Recovery](08.md#evidence-for-completion) starts by stopping the affected writer and retaining the owner index and sidecars. Never replay ambiguous sends. Next when requested is [DL01](../device_link_guide/DL01.md). Preserve early native-host and relocate-debs dispatch and separate full, link-only and headless startup in the existing executable.

### 2026-12-18 · DL01 · One executable and three operating modes · Evidence pending

- Clean input `3bcf06a0305049e471bf178486244d8daa2b2ba0`. [Source handoff](../device_link_guide/DL01.md#source-handoff) documents agy_ide_bridge/main.go, pkg/devicelink, Android DNS and certificate setup, CLI validation, private parent control, profile lock, generation, in-process promotion, headless selection and shutdown. Retained ordinary full startup, early Chrome and relocation routing, Android launcher and packaging paths. No new module, dependency or generated repository output. Existing ignores cover assets, embedded version and build products.
- Intel macOS, local Go 1.27.3, from agy_ide_bridge. `GOTOOLCHAIN=local GOPROXY=off go test -count=1 -json . ./pkg/devicelink ./pkg/nativehost ./pkg/relocate ./pkg/security` passed 25/25 top-level tests with no skips (2 entry, 8 Link, 5 native host, 4 relocation, 6 security). `GOTOOLCHAIN=local GOPROXY=off go test -race -count=3 ./pkg/devicelink` passed. Covered invalid combinations, early dispatch, untouched temporary home in link-only, private socket, contention, bind failure, promotion, parent loss, cancellation and rebind.
- Local Go lifecycle fixtures only. No pair direction, peer protocol or grants. UDP reservation has no peer service. No install, launch, emulator, packaging or cross-target build. No Kotlin changes or Kotlin rerun. L01, real headless service with closed stdin, Windows named pipe and native-host stdout, other OSes, multi-process shutdown, process and size deltas, 32-bit delivery and Android A1/A2/A9/A11 remain open. [Recovery](../device_link_guide/DL01.md#evidence-to-record) starts by draining the owner and using the original full launcher. Next when requested is [DL02](../device_link_guide/DL02.md). Bind one lazy Kotlin owner with authenticated versioned IPC, generation checks and teardown without exposing local agent endpoints.

### 2026-12-18 · DL02 · Private Kotlin and Go integration · Evidence pending

- Clean input `425668713f850b7cb3e483627dd0d0b9168533b6`. [Source handoff](../device_link_guide/DL02.md#source-handoff) covers the inherited-pipe adapter in agy_ide_bridge, Kotlin lease, Android activity and private asset path, desktop session and transport ownership, bounded provider stream, cancellation and shared v1 fixtures. No new executable, module, dependency, profile change, queue migration or startup activation. Existing ignores cover generated bridge assets, embedded version and app and desktop build outputs.
- Intel macOS, JDK 21. `./gradlew -p desktop :desktopApp:compileKotlin test --console=plain` passed 107/107. `./gradlew -Pandroid.builder.sdkDownload=false :app:compileDebugKotlin :app:testDebugUnitTest` with the Phase 08 filters plus `--tests 'ai.antigem.data.devicelink.*' --console=plain` passed 70/70. No skips. Five shared tests per target cover authenticated fixtures, malformed and replayed events, concurrent lease denial, recreation, chunking, cancellation, child loss and separate agent lifetime. In-memory child and synthetic bytes. Existing compiler and Gradle warnings remain.
- From agy_ide_bridge, `GOTOOLCHAIN=local GOPROXY=off go test -count=1 -json . ./pkg/devicelink ./pkg/nativehost ./pkg/relocate ./pkg/security` passed 30/30 top-level tests with no skips (2 entry, 13 Link, 5 native host, 4 relocation, 6 security). `GOTOOLCHAIN=local GOPROXY=off go test -race -count=3 ./pkg/devicelink` passed. Includes wrong owner, profile, generation, sequence, protocol and MAC rejection, truncation, excessive lengths, cancellation, promotion, headless isolation and a Go test subprocess using real inherited pipes and EOF.
- Private local v1 only. No pair direction, interactive permissions, peer traffic, installs, app launches, emulator, packaging or device runs. Actual Kotlin-to-packaged-bridge interop, UI death with real providers and agents, cross-platform runtime, Windows handle isolation, chroot and 32-bit support, L01/L14, binary and cached size and phone A1/A2/A9/A11 remain pending. [Recovery](../device_link_guide/DL02.md#evidence-and-recovery) starts by canceling the UI lease, waiting for drain and retaining the original launcher and all durable state. Next when requested is [DL03](../device_link_guide/DL03.md). Establish protected installation identity separately from the ephemeral local key and require explicit pairing approval with no implicit grants.

### 2026-12-18 · DL03 · Identity, pairing and recovery · Evidence pending

- Clean input `f0a0dddf526762827639de841350871830f0ae67`. [Source handoff](../device_link_guide/DL03.md#source-handoff) covers P-256 installation signers, Android Keystore, desktop vault slots, private Linux operator storage and console, signed offers, requests and approval receipts, local QR and review surfaces, protected strings, guest expiry and offline pin management. ZXing core 3.5.3 on both Kotlin targets. No new module or executable. Existing ignores cover generated strings, bridge assets, module outputs and test reports. No change to legacy PC pairing, startup, queue data or HTTP and Wire routes.
- Intel macOS, JDK 21. `./gradlew -p desktop :desktopApp:compileKotlin test --console=plain` passed 112/112 with the [optional cross-language fixture](../device_link_guide/DL03.md#evidence-status) enabled through Go test -exec. Two synthetic JVM clients exchanged a QR offer and full-text signed replies through two private pipe connections to temporary Go test processes. Both observed the expected fingerprints with no operational grants. Tests also cover vault locks, separate installation and build slots, key loss, reset, QR bounds, signer replacement and protected consent strings. No installed app, bridge main, real keychain or physical pairing.
- `./gradlew -Pandroid.builder.sdkDownload=false :app:compileDebugKotlin :app:testDebugUnitTest` with DL02 filters passed 73/73. Shared JVM fixtures only. Existing compiler and Gradle warnings remain.
- From agy_ide_bridge, `GOTOOLCHAIN=local GOPROXY=off go test -count=1 -json . ./pkg/devicelink ./pkg/nativehost ./pkg/relocate ./pkg/security` passed 35/35 top-level tests with no skips (2 entry, 18 Link, 5 native host, 4 relocation, 6 security). `GOTOOLCHAIN=local GOPROXY=off go test -race -count=3 ./pkg/devicelink` passed. Covered wrong signer, stale decisions, invalid, reused, canceled and expired messages, guest expiry, key mismatch, denied resumes, offline revocation, foreign and damaged storage and synthetic console input. Linux terminal dispatch remains untested.
- No short PIN flow without a reviewed PAKE. Independent protocol review, packaged navigation and camera integration, physical pair directions, real OS credentials and restore, Linux terminal isolation, Windows replacement, live revocation, L02/L14, phone A1/A2/A9/A11 and size evidence remain pending. No install, app launch, emulator, release build or real pairing. [Recovery](../device_link_guide/DL03.md#pins-and-recovery) starts by canceling enrollment and revoking the old pin on each owner. Recover the original credential or explicitly reset and pair afresh. Preserve all unrelated state. Next when requested is [DL04](../device_link_guide/DL04.md). Bind fresh and resumed transport sessions to current verified keys and revisions without early application data.

### 2026-12-18 · DL04 · QUIC sessions and encrypted fallback · Evidence pending

- Clean input `7f413f04240d98d28f43cc7ce1e3b5f87ced628e`. [Source handoff](../device_link_guide/DL04.md#source-handoff) and [wire contract](../device_link_guide/PROTOCOL.md#session-wire-v10) cover the integrated bridge, quic-go v0.66.0 and indirect x/crypto v0.61.0, short-lived installation-signed TLS credentials, revision-bound tickets, bidirectional streams, explicit TCP permission and owner teardown. No new module or executable. Existing ignores cover generated versions, bridge assets, Android and desktop build outputs and test reports. No changes to agent routes, native host dispatch, queue formats, stored profiles or default startup.
- Intel macOS, Go 1.27.3, from agy_ide_bridge. `GOTOOLCHAIN=local GOPROXY=off go test -count=1 -json . ./pkg/devicelink ./pkg/nativehost ./pkg/relocate ./pkg/security` passed 45/45 top-level tests (2 entry, 28 Link, 5 native host, 4 relocation, 6 security). `GOTOOLCHAIN=local GOPROXY=off go test -race -count=3 ./pkg/devicelink` passed. Initial tests exposed idle versus handshake timeout classification, TLS/TCP ticket reissue before final verification and a single-peer assumption in the enrollment fixture. Fixed those paths and reran. No skips.
- Synthetic v1.0 loopback A to B with reverse probes over the same generation, no operational grants. IPv4 QUIC and UDP-silent TLS/TCP, fresh and resumed TLS, distinct generations, IPv6 QUIC, wrong enrolled identity with TCP trap, disabled fallback, invalid hello versions and capabilities, malformed lengths, stale tickets, guest expiry, revocation, stalled bulk, bounded writes and cancellation. Unix operator listener, credential lease and shutdown exercised with temporary keys on macOS. No production service or physical pairing.
- JDK 21. [Go test wrapper](../device_link_guide/DL03.md#evidence-status) ran `./gradlew -p desktop :desktopApp:compileKotlin test --console=plain` with 112/112 passing and no skips. Two synthetic JVM clients enrolled through inherited authenticated pipes, activated loopback QUIC in link-only Go test children and observed the same connection generation. `./gradlew -Pandroid.builder.sdkDownload=false :app:compileDebugKotlin :app:testDebugUnitTest` with the DL02 filters passed 73/73 without skips. Repeat reused up-to-date Android tests. The configured debug bridge prerequisite ran. No installation, emulator, app launch, packaging or release build.
- Pending L01–L04/L14 physical and cross-platform cases, independent review of credential delegation and protocol, OS vaults, live Linux headless renewal, real packet loss and blocked UDP, packaged UI integration, Android A1/A2/A9/A11, 32-bit compatibility, per-ABI size, memory, latency, CPU, wakeups and throughput comparisons. [Recovery](../device_link_guide/DL04.md#evidence-to-record) starts with disconnect or offline and owner drain. Preserve pin history and durable queues. Next when requested is [DL05](../device_link_guide/DL05.md). Supply scoped discovery and manual candidates to the pinned dialer, resolve simultaneous attempts, cancel stale generations and retry only eligible reachability failures. Never replay ambiguous operations.

### 2026-12-18 · DL05 · Discovery and connection recovery · Evidence pending

- Clean input `d1f10874f7fd052080cd47ad97648ca95ef25ae5`. [Source handoff](../device_link_guide/DL05.md#source-handoff) and [route contract](../device_link_guide/PROTOCOL.md#route-selection-and-recovery) cover scoped DNS-SD windows, manual and QR routes, current pin revisions, simultaneous dial arbitration, event-driven bounded retry and reconciliation. Android network-scoped NSD requires API 33+. Keep manual and QR below 33 and when multicast is unavailable. JmDNS 3.6.5 is desktop-only. Headless stays manual without unsolicited advertising. No new Go dependency, executable, module, startup work, permission request or storage migration. Existing ignores cover generated localization, bridge assets, Android and desktop outputs and test reports.
- Intel macOS, Go 1.27.3. From agy_ide_bridge, `GOTOOLCHAIN=local GOPROXY=off go test -count=1 -json . ./pkg/devicelink ./pkg/nativehost ./pkg/relocate ./pkg/security` passed 48/48 top-level tests (2 entry, 31 Link, 5 native host, 4 relocation, 6 security). `GOTOOLCHAIN=local GOPROXY=off go test -race -count=3 ./pkg/devicelink` passed. Synthetic A and B dialed each other over IPv4 loopback on QUIC and with UDP silent on permitted TLS/TCP. Both agreed on the winning generation and exchanged reverse probes. Covered IPv6 zones, stale disconnect, pin revision invalidation, resume probe and safe network error classification.
- JDK 21. [Go test wrapper](../device_link_guide/DL03.md#evidence-status) ran `./gradlew -p desktop :desktopApp:compileKotlin test --console=plain` with 117/117 passing. The synthetic JVM requester and host used two link-only Go test children, authenticated inherited pipes and v1.0 QUIC with no operational grants. They observed a shared generation, probed it, disconnected and agreed on a new generation through the manual route. `./gradlew -Pandroid.builder.sdkDownload=false :app:compileDebugKotlin :app:testDebugUnitTest` with DL02 filters passed 78/78. No skips. Five new shared tests per target exercise QR scopes, stale and duplicate resolution, collector cancellation, bounded retries, reconciliation and pause cancellation. DNS-SD callbacks were simulated. No installed UI, app launch, emulator, packaging, real pairing or production network.
- Both acceptance items stay open for L03/L04/L14 physical Wi-Fi, offline LAN, hotspot, VPN, Ethernet, DHCP changes, actual NSD/JmDNS records and teardown, permission denial, firewall and isolation behavior, OS sleep and resume, VPS and cross-platform interoperability. Product navigation, independent security review, binary size and matched Android A1/A2/A9/A11, idle and discovery costs remain pending. [Recovery](../device_link_guide/DL05.md#evidence-to-record) starts by canceling discovery and retries and draining the affected generation. Retain the manual endpoint and verified pin separately. Next when requested is [DL06](../device_link_guide/DL06.md). Enforce default-deny host grants per peer, actor, profile, resource and authenticated generation. A successful probe grants no authority.
