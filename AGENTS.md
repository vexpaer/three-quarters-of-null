# AGENTS.md

This repository is built **GitHub-first**.

## Mandatory execution policy

1. Do **not** use a local Android SDK, local emulator, local Gradle installation, or local `./gradlew`/`gradle` build as the source of truth.
2. Do **not** spend time repairing a local machine/toolchain. All Android compilation, lint, unit tests, packaging, and release validation must run in **GitHub Actions**.
3. Work on a feature branch. Edit code, commit, push, inspect the GitHub Actions result/logs/artifacts, fix, and repeat.
4. CI must be green before considering a milestone complete and before moving to the next milestone.
5. Never merge or release with failing CI.
6. The local/agent workspace may be used only to edit/read text and source files. Build/test evidence must come from GitHub Actions.
7. Keep CI independent of private local state. CI must work on a fresh GitHub-hosted runner.

## Mandatory adversarial subagent review

Every milestone, feature, bug fix, refactor, workflow/package/capability change, and final handoff MUST pass an independent adversarial review performed by a **separate subagent that did not author the implementation** before the work may be called complete.

The implementing agent MUST spawn/invoke that reviewer subagent after implementation and before completion. A self-review by the main implementing agent is useful but does **not** satisfy this requirement.

The reviewer must assume the implementation may be wrong and actively search for failures rather than rubber-stamp it. Give the reviewer the relevant requirements, final diff/tree, architecture constraints, and GitHub Actions evidence. The adversarial review must check at least:

- requirement completeness and hidden omissions;
- violations of `docs/ARCHITECTURE.md` or Core/package boundaries;
- API/IR/schema/versioning and migration problems;
- Android lifecycle, concurrency, state, background-work and permission edge cases;
- privacy, capability isolation, package/plugin sandboxing and privilege escalation risks;
- destructive operations, transactionality, rollback/recovery and data-loss scenarios;
- workflow idempotency, retry behavior and duplicate execution;
- import/export and dependency consistency when relevant;
- test quality, missing negative/edge-case tests and CI blind spots;
- maintainability issues likely to cause later architectural lock-in.

The reviewer must return concrete findings with severity, evidence/reasoning, and a recommended fix or test. The implementing agent must:

1. fix every Critical/High finding;
2. fix Medium findings unless there is a documented technical reason not to;
3. push the fixes and obtain fresh green GitHub Actions results;
4. invoke a fresh adversarial subagent review again after the fixes;
5. repeat until there are no blocking findings and CI is green.

If the execution environment genuinely cannot invoke subagents, do **not** silently replace this with self-review and do **not** claim the task complete; explicitly report that the mandatory review gate is blocked.

For final delivery, the adversarial reviewer must review the **final squashed single-commit diff/head**, not merely an earlier iterative branch state.

## Final history rule

During development you may use temporary iterative commits on the working branch so CI can evaluate each step. **Before the final PR is presented as complete, rewrite/reconstruct the branch so all app implementation changes relative to its base are represented by exactly ONE clean commit.**

If interactive rebase is unavailable, create a clean branch from the original base and apply the final repository tree as one commit. Re-run GitHub CI on that final single-commit head, then run the mandatory adversarial subagent review against that exact final head. If review fixes are required, reconstruct/amend the single commit again, rerun CI, and rerun adversarial review. Do not claim completion until both gates pass on the final single-commit state.

## Required reading order

1. `agent/BUILD_APP.md`
2. `docs/ARCHITECTURE.md`
3. `docs/CI_CD.md`
4. `README.md`

The architecture documents are constraints, not inspiration. When a real Android limitation forces a deviation, document the decision and keep the Core smaller rather than adding product-specific shortcuts.
