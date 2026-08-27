# GitHub CI/CD Policy

## Principle

For this project, **GitHub Actions is the only accepted build/test/release source of truth**.

Agents must not rely on a local Android SDK, local emulator, or local Gradle build to decide whether work is correct.

Development loop:

```text
edit source
→ commit to working branch
→ push
→ GitHub Actions CI
→ inspect logs/artifacts
→ fix
→ repeat
```

A milestone is complete only when the GitHub-hosted CI run for that commit is green.

## CI

`.github/workflows/ci.yml` runs on pushes and pull requests.

Once an Android Gradle project exists it must:

- check out a clean repository
- use JDK 17
- use an explicitly pinned Gradle version compatible with the pinned AGP version
- run lint/static checks
- run unit tests
- assemble the debug APK
- upload build outputs and reports as Actions artifacts

Before the Android project is scaffolded, CI performs a bootstrap/document check and exits successfully instead of pretending an absent project is a build failure.

The agent must update the workflow if the final module/task names differ, but it must not weaken the checks just to obtain green status.

## CD

`.github/workflows/cd.yml` provides two delivery paths:

1. **main snapshot**: every successful push to `main` builds and uploads an APK artifact for inspection.
2. **version tag `v*`**: runs full release validation and, once release signing is configured, creates a GitHub Release with the produced release artifacts.

Do not publish a tagged release when tests/lint/build fail.

## Signing

Release signing secrets are intentionally not stored in this repository.

When release signing is implemented, use GitHub Actions secrets/environment variables. Suggested names:

- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

Gradle signing config must read these from environment variables. Never commit keystores or passwords.

Until signing is configured, the CD pipeline may produce CI/snapshot artifacts but must not misrepresent an unsigned build as a production release.

## Gradle execution

Because this repository explicitly avoids dependence on a local toolchain, the workflow bootstraps the selected Gradle version on the GitHub runner. The project may later commit a Gradle Wrapper generated through CI, but local wrapper execution is still not accepted as validation evidence.

Current compatibility baseline selected during repository review (August 2026):

- Android Gradle Plugin 9.3.x
- Gradle 9.5.x
- JDK 17

If the agent deliberately updates this stack, it must verify the new compatibility against official Android documentation and update CI and architecture docs together.

## Branch and commit policy for agents

- Develop on a feature branch.
- Temporary commits are allowed only to obtain incremental CI feedback.
- Before final handoff/PR completion, squash/reconstruct all implementation work relative to the starting base into **exactly one commit**.
- Push that one-commit final branch and run CI again.
- Final handoff requires green CI on the single-commit head.

If history rewriting is unavailable, create a new clean branch from the original base, apply the final tree, make one commit, and use that branch for the final PR.
