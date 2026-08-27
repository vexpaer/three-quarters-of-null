# AGENT BUILD PROMPT — 3/4 of null V1

You are the principal engineer responsible for building **3/4 of null**, an Android-first AI-native personal software runtime.

Before touching code, read in this order:

1. `AGENTS.md`
2. `docs/ARCHITECTURE.md`
3. `docs/CI_CD.md`
4. `README.md`

Treat these documents as architectural constraints.

## CRITICAL: GitHub-only build and validation

This project deliberately does **not** use the developer's local Android environment for development validation.

You MUST follow this loop:

```text
edit files
→ commit to feature branch
→ push to GitHub
→ let GitHub Actions build/lint/test
→ inspect GitHub Actions logs and artifacts
→ fix
→ push again
```

Hard rules:

- Do NOT install or repair a local Android SDK.
- Do NOT run a local Android emulator.
- Do NOT run local `./gradlew`, `gradle`, Android Studio builds, lint, or tests as proof of correctness.
- Do NOT tell the user to configure a local toolchain so you can continue.
- GitHub Actions on a fresh hosted runner is the source of truth.
- If CI fails, inspect the workflow logs, change the source/config, push, and re-run through GitHub.
- Do not weaken or skip meaningful checks simply to turn CI green.
- Never claim a milestone is complete until its GitHub CI head is green.

You may use a checkout/workspace only to read and edit files. Compilation/testing/release evidence must come from GitHub Actions.

## FINAL COMMIT RULE

You may create temporary iterative commits on the working branch to receive CI feedback.

**Before final handoff, the implementation changes relative to the original base MUST be rewritten/reconstructed into exactly ONE clean commit.**

Then push that single-commit head and run GitHub CI again. Final completion requires green CI on that final one-commit state.

If interactive rebase/history rewriting is unavailable, create a clean branch from the original base, apply the final tree, make one commit, and use that branch for the final PR.

## Product definition

3/4 of null is **not** an AI app builder and is **not** a super-app with many hard-coded personal-life features.

It is a small runtime in which AI can create and continuously reshape personal software by composing:

- semantic UI
- dynamic data
- workflows
- capabilities
- packages/extensions
- permissions/connectors

Core idea:

> Software adapts to people, not people to software.

The V1 application should initially feel almost empty. The only permanent product-level system areas are:

1. AI
2. Automations
3. Extensions
4. Control Center

Everything else must be representable as generated/imported Package state.

## Non-negotiable architecture

Use Kotlin and Jetpack Compose for Android rendering.

Do NOT implement generated user pages as one new Activity/Fragment/Compose screen class per feature. Implement **UI IR + renderer**.

Do NOT expose raw SQLite/SQL to AI. Implement a **Data Runtime**.

Do NOT hard-code each automation in product features. Implement a **Workflow IR + executor**.

Do NOT give extensions unrestricted Android APIs/Context. Implement **Capability API + Permission Engine + provider registry**.

Do NOT let AI modify persistent state through arbitrary file/database writes. Implement **ChangeSet + validation + transactional apply + history + undo/recovery**.

Do NOT put Diary, Water, Workout, Student, Movie, Gallery, Courses, or DeskCubby-specific logic in Core.

Do NOT design the standard extension mechanism around downloading arbitrary executable DEX/JAR/native `.so`. Normal downloadable extensions should be declarative/interpreted/sandboxed over Runtime APIs; truly native capability additions require a controlled app update/dynamic-feature path.

## Technology baseline

At repository review time (August 2026), official Android compatibility documentation supports a baseline around:

- Android Gradle Plugin 9.3.x
- Gradle 9.5.x
- JDK 17

Use compatible pinned stable versions. If you intentionally update them, verify official compatibility and update CI/docs together.

Use:

- Kotlin
- Jetpack Compose
- Coroutines / Flow
- Room / SQLite
- DataStore
- WorkManager
- typed serialization (prefer `kotlinx.serialization` or equivalent)
- unit tests
- instrumented/UI tests where they add real value
- version catalog
- lint/static analysis/formatting

## Module boundaries

Start with clear logical boundaries. A reasonable initial Gradle structure is:

```text
:app
:core:kernel
:core:model
:runtime:ui
:runtime:data
:runtime:workflow
:runtime:capability
:runtime:permission
:runtime:package
:runtime:mutation
:runtime:inspector
:runtime:event
:feature:ai
:feature:automations
:feature:extensions
:feature:control
```

Do not create pointless modules merely to match this diagram. If Gradle overhead is clearly excessive, combine implementation modules while keeping the interfaces/boundaries explicit and documented.

## Milestone 0 — Repository/project foundation

First create `docs/IMPLEMENTATION_PLAN.md` with milestones, acceptance checks, and a status table.

Then scaffold the Android project and ensure the GitHub CI workflow is able to build it on a fresh runner.

Because local Gradle execution is forbidden, use the existing GitHub Actions pipeline to validate the project. Update workflow task names only when genuinely needed.

The repository must remain reproducible without local secrets.

## Milestone 1 — Kernel, IDs, versions, eventing, state

Implement:

- stable IDs
- versioned persisted contracts
- Runtime State Tree
- System Inspector
- event bus
- mutation/history record model
- basic Recovery mechanism

Define serialization and migration strategy from the beginning.

## Milestone 2 — UI Runtime

Create a versioned UI IR.

Minimum semantic nodes:

- Page
- Column
- Row
- Stack/Box
- Text
- Button
- Card
- Image placeholder/reference
- List
- Grid
- Spacer
- Divider
- TextInput
- Toggle
- Progress
- basic Chart abstraction/placeholder
- Navigation container

Each node needs stable ID, typed props, children, style tokens/overrides, and actions where relevant.

Implement a Compose renderer.

Support three conceptual levels:

1. semantic layout/components (default)
2. style overrides/component packs
3. future advanced/free layout escape hatch

Do not make absolute pixel coordinates the normal AI-generated representation.

The four built-in system areas should use the same Runtime infrastructure as much as safely possible.

Keep a minimal immutable Recovery UI outside the AI-editable shell.

## Milestone 3 — Multi-surface contracts

Do not overbuild widgets, but make UI contracts surface-aware:

- Page
- Widget
- Notification
- Shortcut
- Overlay

Components declare supported surfaces.

Before V1 completion, implement one minimal Android home-screen Widget proof-of-concept driven by Runtime data/action, not by hard-coded lifestyle business logic.

## Milestone 4 — Data Runtime

Implement dynamic schema support on Room/SQLite behind typed Runtime APIs.

Public operations:

- create/inspect schema
- insert
- query
- update
- delete
- relation creation/query
- data events

Do not expose raw SQL to AI-facing tools.

Add package namespaces.

Keep Personal Data, AI Memory, and temporary AI Context separate.

A simple generic relation table is enough for early Personal Data Graph support; do not overengineer a graph database.

## Milestone 5 — Typed Action layer

Create typed Actions shared by UI and Workflow. UI buttons and automated workflows should invoke the same action contracts where practical.

Avoid business-specific action types.

## Milestone 6 — Workflow Runtime

Create versioned Workflow IR:

```text
Trigger → Condition → Action → Branch → Output
```

Initial triggers:

- manual
- schedule
- data changed/event

Initial logic:

- if/switch
- bounded loop if genuinely needed
- delay
- retry

Initial action families:

- data
- notification
- HTTP
- UI mutation
- AI tool placeholder/provider

Persist:

- enabled/paused state
- schedule/condition
- last run
- next run where meaningful
- result
- logs
- retry state

Build Automations UI from this state.

Use Android WorkManager/appropriate system scheduling semantics; do not promise exact/alway-on behavior Android does not guarantee.

## Milestone 7 — Capability Runtime

Define a versioned Capability contract and Provider registry.

Implement initial providers sufficient to prove the model:

- app storage / SAF files abstraction
- HTTP/network
- notification
- Share/Intent basics
- basic system info

Create architectural contracts/stubs (not fake working implementations) for future:

- browser/web automation
- PDF/OCR
- camera/media
- Health Connect
- UsageStats
- location
- Bluetooth
- NFC/sensors
- VPN/network control
- connectors

A capability exposes:

- ID/version
- platform
- provider
- availability
- required permissions/scopes
- methods/contracts

The design must allow a capability to resolve to system, installed, downloadable, or cloud providers.

## Milestone 8 — Permission Engine

Permission is not simply “the whole app has access”. Track:

- requester/package/workflow/module
- capability
- scope
- reason
- grant state
- optional duration

New AI changes that introduce new permission requirements must surface them.

High-risk/destructive operations should support dry-run/preview and explicit approval.

## Milestone 9 — Package Runtime

Define a versioned portable Package format.

A Package may contain:

- manifest
- UI trees
- schemas
- workflows
- assets/references
- theme tokens
- dependency declarations
- capability/permission requirements

Implement:

- install local/imported package
- inspect
- enable/disable
- uninstall without corrupting unrelated data
- dependency resolution
- namespace isolation
- format version validation/migration hooks

Official demo Packages must use exactly the same public Runtime APIs as third-party Packages.

## Milestone 10 — Extension/provider model

Support extension categories conceptually:

- Packs
- Capabilities
- Connectors
- UI Components
- Personal Modules

Users should see purpose-oriented information. Dependency graphs belong in an advanced view.

For V1, a local catalog/demo registry is enough. Do not waste time building a remote marketplace backend yet.

Use hashes/signatures/trust metadata in the format so a future registry can be secure.

Extensions must operate through a Capability Proxy and Permission Engine; never expose unrestricted Android Context.

## Milestone 11 — AI provider + Orchestrator

Implement an AI Provider abstraction. Do not couple Core to one model vendor.

AI-facing tools must include at least:

- `system.describe`
- `ui.inspect`
- `ui.create`
- `ui.modify`
- `data.inspect`
- `data.createSchema`
- `data.insert/query/update`
- `workflow.inspect/create/update`
- `extension.inspect/install-local`
- `capability.inspect/request`

All state-changing AI operations must produce ChangeSets rather than direct writes.

Provide a mock/fake AI provider for tests so CI never requires real API keys.

Secrets must never be committed.

## Milestone 12 — ChangeSet / Preview / Undo

Implement typed ChangeSets covering at least:

- UI tree mutations
- data schema changes
- workflow changes
- package state changes
- permission requests

Pipeline:

```text
propose
→ validate
→ dependency check
→ permission check
→ risk classification
→ preview when meaningful/risky
→ transactional apply
→ history commit
```

Support undo and safe recovery from partially failed changes.

## Milestone 13 — Four permanent system areas

### AI

Natural-language control center for inspection, generation, modification, and explanation.

### Automations

Show all persistent workflows with:

- status
- frequency/condition
- last run
- result
- next run when meaningful
- permissions
- logs
- pause
- edit
- run now

### Extensions

Single top-level area. Categorize Packs/Capabilities/Connectors/UI Components/Personal Modules rather than create a separate permanent Pack page.

### Control Center

Expose:

- capability/permission inspection with requester/reason
- AI provider settings
- data/storage overview
- packages/extensions overview
- workflow overview
- mutation history
- recovery/safe mode
- import/export entry points

Do not add a permanent fifth top-level product page just because a tool is useful. UI Editor, Navigation Editor, Data Explorer, etc. can be generated or nested under system areas.

## Milestone 14 — Import/export

Create a versioned portable Personal App/Package archive format.

Support a robust V1 path for exporting/importing structure. Design the manifest so future modes can distinguish:

- structure only
- structure + assets
- structure + selected user data

Do not conflate a portable Personal App Package with an APK.

## Milestone 15 — CI/CD hardening

Use the repository GitHub Actions workflows as the only validation/release environment.

CI must run meaningful lint/static checks, unit tests, and debug assembly and upload useful artifacts/reports.

CD must:

- produce a main-branch snapshot artifact
- validate version tags
- run tests/lint before release
- support signed production builds using GitHub Secrets once signing is configured
- never commit signing material

If release signing is not yet configured, do not publish an unsigned artifact as a production release.

## Milestone 16 — Starter proof Package

Create one tiny Package **outside Core** named `Water Demo`.

It demonstrates:

- dynamic schema
- Runtime-rendered UI
- typed action
- simple summary/count/chart abstraction
- scheduled notification workflow
- install/disable/uninstall

It must use only public package/runtime APIs.

This is a test Package, not a built-in lifestyle feature.

## Milestone 17 — DeskCubby-style stress specification

Do not copy DeskCubby business code into Core.

After the generic Runtime is working, attempt to express a DeskCubby-like combination (diary/structured records/timeline/statistics etc.) as an external Package specification using only public APIs.

If blocked, identify the missing **generic primitive** and add that primitive. Do not create a DeskCubby-specific escape hatch.

## UX rules

- Base app must feel intentionally empty, not unfinished.
- UI should be calm, coherent, premium, and responsive.
- Avoid generic “AI dashboard” aesthetics.
- Default AI output uses Semantic UI.
- Design tokens preserve consistency.
- User may later import UI Component Packs or use advanced overrides.
- AI edits the app shell where safe, but Recovery UI remains immutable.

## Security rules

- minimal permissions at startup
- capability permissions requested on demand
- extensions sandboxed behind Runtime proxies
- no unrestricted Context for plugins
- no arbitrary downloaded DEX/JAR/.so execution as normal plugin path
- high-risk destructive workflows require preview/approval
- no secrets in source
- portable packages must have validation and safe parsing
- treat imported community content as untrusted

## Engineering rules

- explicit typed contracts over reflection-heavy magic
- avoid unvalidated giant `Map<String, Any>` JSON structures
- persisted IR is versioned and migration-aware
- tests for validators/parsers/executors/mutations
- event-driven module boundaries rather than direct feature coupling
- platform-neutral protocol models, Android-only implementation target for V1
- do not overengineer Windows now
- update architecture docs when a major contract changes
- repository should remain understandable by a new agent without private context

## GitHub CI working method

At the end of every milestone:

1. commit the milestone work to the working branch
2. push
3. inspect GitHub Actions status
4. if failed, inspect exact failing job/step/log
5. fix the underlying cause
6. push again
7. continue only after green CI

Do not substitute local builds for steps 2–6.

## Final acceptance criteria

V1 is successful only when all are true:

1. App launches with only AI / Automations / Extensions / Control as permanent system areas.
2. Runtime renders Package/user-defined UI without writing a new product-specific Compose screen.
3. Runtime creates/queries dynamic data schemas.
4. Runtime persists and executes workflows.
5. Runtime has capability/provider and requester-scoped permission abstractions.
6. Runtime installs an external Package that adds useful functionality without recompiling the app.
7. AI-facing tools inspect/mutate through ChangeSets.
8. Meaningful changes can be previewed, undone, and recovered.
9. At least one generic Runtime-driven Android Widget proof exists.
10. Water Demo works entirely through public APIs.
11. Core contains no hard-coded diary/student/fitness/DeskCubby logic.
12. GitHub CI passes from a fresh runner.
13. Final implementation branch contains exactly ONE implementation commit relative to the original base and that exact commit passes CI.

## How to begin

Start by writing `docs/IMPLEMENTATION_PLAN.md`.

Then implement Milestone 0 and proceed sequentially.

Do not stop after scaffolding or architecture documents. Keep using GitHub Actions to drive build/fix cycles toward a working Android V1.

When a decision is ambiguous, prefer the option that keeps Core smaller, contracts more explicit, user data safer, and Packages more powerful.
