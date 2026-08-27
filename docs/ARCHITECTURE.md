# Architecture — 3/4 of null

## 1. Product definition

3/4 of null is a **capability-oriented personal software runtime**, not a traditional AI app builder and not a super-app with hard-coded life features.

The product promise is simple:

> Software adapts to people, not people to software.

Users describe goals and preferences. AI reshapes the software by composing generic primitives: UI, data, workflows, capabilities, packages, connectors, and permissions.

## 2. Core purity rules

1. Core contains generic primitives only.
2. Concrete life concepts such as Diary, Water, Workout, Course, Movie, Gallery, Student, and DeskCubby are Packages, never Core.
3. Official Packages use the same public contracts as community/user/AI-created Packages. No hidden privileged product API.
4. User data outlives UI. A page can be deleted/rebuilt without deleting the underlying data.
5. AI and visual editors must call the same Runtime mutation APIs.
6. Every meaningful persistent mutation is inspectable, transactional, versioned, and undoable.
7. Platform-specific details stay behind Capability Providers.

## 3. System layers

```text
Android Native Shell
        ↓
Core Kernel
        ↓
UI Runtime / Data Runtime / Workflow Runtime
        ↓
Capability + Permission Runtime
        ↓
Package / Extension Runtime
        ↓
AI Orchestrator
```

### Android Native Shell

Own only Android-specific integration:

- Activity/window/lifecycle
- runtime permission requests
- WorkManager/services
- SAF / MediaStore / Share / Intent
- camera and media access
- notifications
- Health Connect
- UsageStats
- Bluetooth / NFC / sensors
- location/network/VPN providers when implemented

The Native Shell must not understand business concepts such as “diary” or “course”.

### Core Kernel

Own:

- stable IDs and versioning
- runtime lifecycle/state
- event bus
- package lifecycle
- extension/provider registry
- dependency resolution
- permission arbitration
- ChangeSet transaction/history
- logging
- recovery/safe mode

Keep it small.

## 4. Seven contracts to design carefully

Version these from day one:

1. UI IR
2. Data Schema
3. Workflow IR
4. Capability API
5. Package Manifest
6. Permission Model
7. ChangeSet / Undo Protocol

These contracts matter more than the initial number of features.

## 5. UI Runtime

Do not represent user-created pages as one Kotlin/Compose screen class per product feature.

Represent editable UI as a tree:

```text
UiNode
- id
- type
- props
- style
- children
- actions
```

Examples: Page, Column, Row, Stack, Text, Button, Card, List, Grid, TextInput, Toggle, Image, Chart abstraction, Navigation container.

### Three UI freedom levels

1. **Semantic UI** — default. High-quality, responsive components and semantic placement.
2. **Style overrides / Component Packs** — colors, radius, typography, spacing, component replacements.
3. **Free layout** — advanced escape hatch for precise/manual layout. Do not make this the default AI output.

Use Design Tokens for typography, spacing, radius, shadow, color, and motion.

AI decides *what* the component means; the Design System decides the default rendering quality.

### Self-editing shell

The user-facing App Shell should be editable through the same Runtime where practical:

- move AI entry
- change navigation form
- alter ordering
- hide/show destinations
- change colors/radius/spacing
- replace button entry with a gesture

However, keep a tiny immutable **Recovery UI** outside the editable tree so the user can always:

- restore the AI entry
- undo the last mutation
- restore default shell
- enter safe mode
- inspect/disable packages
- export data

## 6. Multi-surface UI

UI is not synonymous with “Page”. Treat surfaces explicitly:

- Page
- Android home-screen Widget
- Notification
- Shortcut
- Overlay
- future wearable/desktop surfaces

A component declares which surfaces it supports. A Widget is not a full Page scaled down.

Example: a Water package can expose the same underlying action/data as a full Page, a one-tap Widget, and a notification summary.

## 7. Data Runtime

Data Runtime is Core infrastructure, not an optional lifestyle plugin.

Expose typed, stable APIs instead of raw SQL:

- create/inspect schema
- insert/query/update/delete
- relations
- object/file references
- full-text search
- data-change events
- optional vector index later

The first implementation may use Room/SQLite, but AI-facing contracts must not depend on SQLite syntax.

### Personal Data Graph

Build a light graph layer over the Data Runtime. Initial common entity concepts may include Person, Event, Time, Place, Media, Document, Activity, and Metric. Do not require a dedicated graph database in V1; a typed relation table is enough.

Packages use namespaces to avoid schema collisions, e.g. `author.package.entity`.

### Separate three data classes

- **Personal Data**: explicit user-owned facts; editable/exportable.
- **AI Memory**: preferences, habits, conversation-derived memory; inspectable/forgettable.
- **AI Context**: temporary task context; disposable.

Do not collapse them into one opaque vector store.

## 8. Workflow Runtime

Workflow is a first-class programming runtime:

```text
Trigger → Condition → Action → Branch → Output
```

Initial triggers:

- manual
- schedule
- event/data changed
- later: file changed, connector event, website checks

Logic:

- if/switch
- bounded loop
- delay
- retry

Actions can include:

- data.*
- files.*
- http.*
- browser.* when available
- notification.*
- ui.*
- ai.*
- sync.*

Persistent workflows must appear in **Automations** with status, schedule/condition, last run, result, next run, logs, pause, edit, and run-now.

Do not promise unrestricted always-on execution: Android background limits, login/session expiry, CAPTCHAs, battery optimization, and third-party anti-automation rules remain real boundaries.

## 9. Capability Runtime

Capabilities define what AI/Packages can touch or do.

Common future capability families:

- files / SAF / downloads
- media / photos / video
- camera / microphone / audio
- browser / web / HTTP
- PDF / OCR / vision
- Health Connect
- UsageStats
- location / geofencing
- notification access
- calendar / contacts
- clipboard
- VPN / DNS / network diagnostics
- Wi-Fi
- Bluetooth / BLE
- NFC
- sensors
- screen capture/recording
- Accessibility
- Intent / Deep Link / Share
- system settings where Android permits
- optional advanced Shizuku/ADB mode later
- cloud/REST/OAuth/WebDAV/S3
- smart-home/wearable connectors

A capability may resolve to:

1. System Provider
2. Installed Runtime Provider
3. Downloadable Provider
4. Cloud Provider

**Capability does not mean its binary is bundled in the APK.** Keep Core small.

Prefer Android-provided infrastructure when sensible: e.g. System WebView instead of bundling Chromium, Unicode/system font for Emoji instead of shipping a giant image library.

## 10. Capability boundaries: four questions

For every new user request ask:

1. Can the app obtain the data/object under Android and third-party rules?
2. Once obtained, can it convert it into a form AI can understand?
3. Does it have a legal/authorized action it can perform on it?
4. Can that action run unattended over time, or does it need user/session participation?

This is the practical boundary of the product.

## 11. Example compositions

### University timetable import

Browser/HTTP capability → user performs login/2FA/CAPTCHA if needed → AI inspects page/network response → extracts course fields → creates/inserts Data Schema → renders timetable UI.

No university-specific Core feature is required when generic browser/data tools are sufficient.

### PDF analysis

- text PDF → text extraction → AI
- scanned PDF → page render → OCR/vision → AI
- scientific paper → text + page/figure images → analysis

AI can then build notes, flashcards, quizzes, or a research library from generic primitives.

### Usage + sleep analysis

UsageStats + Health Connect + Calendar/Personal Data → cross-source analysis → optional generated dashboard/workflow.

### File organization

User grants SAF directory → files.list/read → AI classifies → files.move/rename with appropriate approval.

### Network/DNS

Normal Android apps cannot behave like unrestricted Linux `sudo`. Use legitimate providers such as VPNService for DNS/routing/filtering where appropriate. Do not assume access to another app’s private process/database.

## 12. Connectors

Do not model “connect another app” as secretly reading its private storage.

Create a Connector API for systems/services such as:

- Health Connect
- Google Calendar/Drive/etc.
- Microsoft services
- GitHub
- WebDAV / CalDAV
- REST / OAuth / Webhook
- RSS
- Home Assistant
- BLE devices

Connectors feed the Personal Data layer through explicit contracts.

## 13. Permissions and trust

Core starts with minimal permissions. Request capabilities on demand.

Permission records should answer:

- requester: which Package/Workflow/module
- capability and scope
- reason
- grant state
- optional duration

A new AI-generated change that adds permission needs must surface them before application.

High-risk destructive operations should support preview/dry-run and explicit approval.

## 14. ChangeSet / Mutation Engine

AI does not directly scatter persistent writes around the system.

All meaningful system changes become typed ChangeSets, e.g.:

```text
+ add page Health
+ add schema health_daily
+ add chart dependency
+ add weekly_report workflow
+ modify navigation
```

Pipeline:

```text
propose
→ validate
→ dependency check
→ permission check
→ risk classification
→ preview when needed
→ apply transaction
→ commit history
```

Failure rolls back. Important history is undoable.

## 15. System Inspector

AI must know what the current user-created software looks like before changing it.

Maintain a machine-readable Runtime State Tree. `system.describe()` should expose at least:

- pages/navigation
- UI tree/theme
- schemas/relations
- workflows
- installed Packages/Extensions
- capabilities/providers
- permissions
- connectors

The State Tree is a source of truth; AI should not rely on screenshot guessing for structural changes.

## 16. Event Bus

Use events to decouple modules, e.g.:

- DataChanged
- PackageInstalled
- WorkflowCompleted
- FileChanged
- PageOpened

Avoid direct business-module-to-business-module coupling.

## 17. Package vs Extension

**Package** = product-level composition. It may contain manifest, UI trees, schemas, workflows, assets, theme tokens, dependencies.

**Extension/Provider** = adds a reusable capability, connector, or component.

Extensions UI groups things by user meaning:

- Packs
- Capabilities
- Connectors
- UI Components
- Personal Modules

Users manage purpose; Runtime manages dependency graphs.

## 18. Downloadable extension model

Runtime/interpreted extensions may use declarative IR or a sandboxed scripting model over approved Capability APIs.

Do **not** design the normal Google Play distribution model around downloading and executing arbitrary DEX/JAR/native `.so` from a random URL. Native capability additions that truly require new Android code should come through a controlled app update/dynamic-feature path compatible with platform/store rules.

Use signatures/hashes, trust tiers, permission manifests, and sandboxed Capability Proxies for community extensions.

Never give an extension unrestricted Android `Context`.

## 19. Sync/storage workflows

Abstract sync through Storage Providers rather than hard-code S3/WebDAV:

- S3
- WebDAV
- local/SAF folder
- cloud connector

A typical AI-generated workflow may be:

`export → diff → upload → checksum verify → update sync state → retry/notify on failure`

If a third-party sync client exposes a user-accessible folder, 3/4 of null can write to an authorized folder and let that client sync it. Do not assume access to another app’s private directory.

## 20. Cross-platform policy

Design platform-neutral IR now, but implement Android first.

Later Windows should implement the same protocol/spec tests rather than copy Android internals.

Portable Personal App Packages should eventually contain structure, schemas, workflows, assets/theme, dependencies, and optionally selected user data.

Aim for semantic consistency across platforms, not pixel-identical layouts.

## 21. First-version product UI

Only four permanent system areas:

1. AI
2. Automations
3. Extensions
4. Control Center

Do not add a permanent fifth top-level page merely because a tool is useful. UI Editor, Navigation Editor, Data Explorer, Package browser, etc. can be generated or reached from system areas.

Starter Packages are optional downloadable/importable content, not built-in business features.

## 22. Android implementation direction

Preferred baseline:

- Kotlin
- Jetpack Compose as Renderer
- Coroutines / Flow
- Room / SQLite
- DataStore
- WorkManager
- typed serialization (e.g. kotlinx.serialization)
- Android system APIs behind providers

As of August 2026, the official Android documentation lists AGP 9.3 with Gradle 9.5 and JDK 17 compatibility. Pin compatible stable versions in the project rather than relying on whatever happens to exist on a runner.

## 23. V1 acceptance philosophy

After the Runtime works, build a tiny Water Demo **outside Core** using public package/runtime APIs. Then use a DeskCubby-like specification as a stress test.

If the Runtime cannot express something, add the missing **generic primitive** rather than a DeskCubby-specific shortcut.
