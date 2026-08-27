# 3/4 of null

**three quarters of null**

An Android-first, AI-native personal software runtime.

3/4 of null is not a traditional AI app builder and not a feature-heavy super-app. It is a small runtime in which software can continuously reshape itself around the user through semantic UI, data, workflows, capabilities, packages, and extensions.

> Software should adapt to people, not people to software.

## V1 goal

Prove that an almost-empty Android app can grow useful personal software through AI without recompiling the APK for every new page, workflow, or data model.

The permanent product-level system areas are intentionally limited to:

- AI
- Automations
- Extensions
- Control Center

Concrete products such as Diary, Water, Courses, Fitness, Gallery, Student, or DeskCubby-style features must **not** be hard-coded into Core. They belong in downloadable/importable packages.

## Start here

Agents must read `AGENTS.md` first, then execute `agent/BUILD_APP.md`.

Architecture: `docs/ARCHITECTURE.md`

CI/CD policy: `docs/CI_CD.md`

## Core rule

**Core contains primitives. Packages contain products. AI composes both.**
