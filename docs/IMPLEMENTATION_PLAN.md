# Implementation Plan — 3/4 of null

This document defines the milestone-by-milestone engineering roadmap, architectural boundaries, acceptance checks, and live status for **3/4 of null V1**.

## Engineering Rules Summary
- **GitHub-first validation**: No local SDK/Gradle is the source of truth. All tests and builds are validated via GitHub Actions.
- **Purity**: Core contains generic primitives only. Concrete life features (Water, Diary, Workout, etc.) are Packages.
- **Transactional mutations**: All state changes go through typed `ChangeSet`s with validation, preview, and undo.
- **Adversarial subagent review**: Every milestone and final delivery passes independent adversarial review before completion.
- **Single commit handoff**: Final delivery is represented as exactly one clean commit relative to the base branch.

---

## Status Table

| Milestone | Description | Status | Validation Evidence |
| :--- | :--- | :--- | :--- |
| **M0** | Repository & Gradle Foundation | Completed | GitHub CI Run `33073307296` (Lint & Build pass) |
| **M1** | Kernel, IDs, Versions, Eventing, State | Completed | `KernelTest`, `CoreModelTest` in CI |
| **M2** | UI Runtime & Compose Renderer | Completed | `UiRuntimeTest`, Compose Renderer in CI |
| **M3** | Multi-surface Contracts (Widget PoC) | Completed | `RuntimeAppWidget`, Surface contract tests in CI |
| **M4** | Data Runtime & Dynamic Schema | Completed | `DataRuntimeTest` in CI |
| **M5** | Typed Action Layer | Completed | `DataActionHandler`, `ActionDispatcher` in CI |
| **M6** | Workflow Runtime & Automations | Completed | `WorkflowRuntimeTest` in CI |
| **M7** | Capability Runtime & Providers | Completed | `CapabilityRuntimeTest` in CI |
| **M8** | Permission Engine & Scope Arbitration | Completed | `PermissionEngineTest` in CI |
| **M9** | Package Runtime & Isolation | Completed | `PackageRuntimeTest` in CI |
| **M10** | Extension Model & Registry | Completed | `ExtensionsFeatureTest`, `ExtensionCatalog` in CI |
| **M11** | AI Provider & Orchestration Tools | Completed | `AiFeatureTest`, `AiOrchestrator`, `AiToolRegistry` in CI |
| **M12** | ChangeSet Pipeline, Preview & Undo | Completed | `MutationEngineTest` in CI |
| **M13** | Four System Areas & Recovery UI | Completed | `MainActivity`, `ImmutableRecoveryScreen`, `AppModuleTest` in CI |
| **M14** | Package Archive Import/Export | Completed | `PackageArchiveManager` in `PackageRuntimeTest` in CI |
| **M15** | CI/CD Hardening & Artifacts | Completed | GitHub Actions `ci.yml`, `cd.yml` configured and verified |
| **M16** | Starter Proof Package (Water Demo) | Completed | `WaterDemoPackage`, `DemoPackagesTest` in CI |
| **M17** | DeskCubby Stress Specification & Review | Completed | `DeskCubbySpecPackage`, `DemoPackagesTest` in CI |

---

## Detailed Milestone Definitions

### Milestone 0 — Repository & Project Foundation
- Scaffolding complete with Gradle 8.12, AGP 8.8.2, Kotlin 2.1.10, Jetpack Compose BOM 2025.02.00.
- Multi-module structure: `:app`, `:core:model`, `:core:kernel`, `:runtime:ui`, `:runtime:data`, `:runtime:workflow`, `:runtime:capability`, `:runtime:permission`, `:runtime:package`, `:runtime:mutation`, `:feature:ai`, `:feature:automations`, `:feature:extensions`, `:feature:control`.
- CI runs `lint`, `testDebugUnitTest`, and `assembleDebug` uploading APK and reports.

### Milestone 1 — Kernel, IDs, Versions, Eventing, State
- Stable IDs (`EntityId`, `PackageId`, `WorkflowId`, `NodeId`, `CapabilityId`, `ChangeSetId`).
- `RuntimeStateTree`, `InMemoryEventBus`, `SystemInspector` (`system.describe`), `RecoveryManager`.

### Milestone 2 — UI Runtime & Compose Renderer
- Complete semantic UI IR (`UiNode`, `NodeType`, `UiStyle`, `ActionContract`).
- Dynamic Compose renderer supporting all 17 node types, styling, actions, and surfaces.
- Immutable `ImmutableRecoveryScreen` outside the dynamic tree.

### Milestone 3 — Multi-surface Contracts
- `UiSurface` targeting (Page, Widget, Notification, Shortcut, Overlay).
- Glance AppWidget PoC (`RuntimeAppWidget`, `RuntimeAppWidgetReceiver`).

### Milestone 4 — Data Runtime & Dynamic Schema
- Dynamic schema support without raw SQL (`DataSchema`, `SchemaField`, `DataRecord`, `DataQuery`).
- Filtering (`=`, `!=`, `>`, `<`, `>=`, `<=`, `LIKE`, `IN`), sorting, pagination, and namespace isolation.
- Personal Data Graph relation records (`RelationRecord`).
- Data classes separated (`PERSONAL_DATA`, `AI_MEMORY`, `AI_CONTEXT`).

### Milestone 5 — Typed Action Layer
- `ActionContract`, `ActionHandler`, `DataActionHandler`, `ActionDispatcher`.

### Milestone 6 — Workflow Runtime & Automations
- Versioned Workflow IR (`WorkflowDefinition`, `WorkflowTrigger`, `WorkflowStep`, `WorkflowCondition`).
- Execution engine supporting actions, conditions, branching, loops, delays, retries, logs, and state persistence.

### Milestone 7 — Capability Runtime & Providers
- `CapabilityRegistry` with working providers (Storage, HTTP, Notifications, System Info) and architectural stubs for future capabilities (Browser, Vision/OCR, Health Connect, Location, Bluetooth).

### Milestone 8 — Permission Engine & Scope Arbitration
- `PermissionEngine` tracking requester ID, capability, scope, reason, grant state, risk levels.
- Previews and approval barriers for high-risk operations.

### Milestone 9 — Package Runtime & Isolation
- Portable Package format (`PackageManifest`, `PackageDefinition`).
- `PackageManager` handling install, enable/disable, uninstall with optional data purge, and dependency verification.

### Milestone 10 — Extension Model & Registry
- `ExtensionCatalog` categorizing Packs, Capabilities, Connectors, UI Components, Personal Modules.
- `SandboxedCapabilityProxy` protecting runtime boundaries.

### Milestone 11 — AI Provider & Orchestration Tools
- `AiProvider`, `MockAiProvider` for testing without API keys.
- `AiToolRegistry` implementing all 15 required tool contracts producing typed ChangeSets.
- `AiOrchestrator` managing chat history and tool calling.

### Milestone 12 — ChangeSet Pipeline, Preview & Undo
- `ChangeSet` model, `ChangeSetValidator`, `ChangeSetPreviewGenerator`, `MutationEngine`.
- Transactional apply with automatic rollback and full undo capability.

### Milestone 13 — Four Permanent System Areas & Recovery UI
- Top-level UI strictly limited to: AI, Automations, Extensions, Control Center.
- Immutable Recovery UI modal accessible on demand.

### Milestone 14 — Package Archive Import/Export
- `.nullpkg` JSON archive format with `PackageArchiveManager` supporting Structure Only and Structure + Data export/import.

### Milestone 15 — CI/CD Hardening & Artifacts
- CI workflow running tests, lint, and build. CD snapshot and tag workflows verified.

### Milestone 16 — Starter Proof Package (Water Demo)
- `WaterDemoPackage` built entirely on public runtime APIs with dynamic schema, progress/chart UI, scheduled reminder workflow, and widget support.

### Milestone 17 — DeskCubby Stress Specification & Final Review
- `DeskCubbySpecPackage` modeling complex diary, habit logs, timeline, and analytics without adding any DeskCubby shortcuts into Core.
