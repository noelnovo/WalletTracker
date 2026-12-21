---
name: WalletTracker Feature
description: Implement WalletTracker Android features with scoped subagents, optional sibling-backend changes, verification, and independent review
---

# WalletTracker feature workflow

## 1. Establish scope

Read AGENTS.md and clarify the requested behavior and acceptance criteria. Keep the change minimal. Do not bump app versions, create tags, deploy, or publish during feature implementation.

Use built-in `explore` to map affected v2 files, tests, record payloads, and backend dependencies. Ignore generated build output and dormant v1 code unless migration compatibility is involved.

## 2. Freeze the contract before delegation

Define the data shape, integer-minor-unit fields, stable identity/version behavior, UI states, API compatibility, migration behavior, and test expectations. If no backend change is needed, state why existing API v2 is sufficient.

If backend work is required, attach the local `backend` reference. Read the backend repository's own AGENTS.md/instructions and verify that its checkout and branch are the ones the user intends to modify. Stop if the configured sibling path is missing; never clone or invent a backend repository.

## 3. Delegate only independent work

The main `build` agent remains the integrator. Use the smallest useful set of agents:

- `wallet-domain`: pure calculations/validation and JVM tests.
- `wallet-sync`: Android storage, outbox/sync, transport, crypto, migration, and associated tests.
- `wallet-ui`: programmatic Material UI, resources, navigation state, and UI tests after the contract is stable.
- `wallet-backend`: only explicitly required local backend changes and offline backend tests.
- `wallet-automation`: only explicitly required Python automation/docs work.

Give every delegation the frozen contract, exact file ownership, relevant invariants, and acceptance checks. Do not nest subagents. Parallelize read-only exploration or disjoint writes only. Do not concurrently edit shared files, run Gradle builds, or use the emulator. Sequence substantial features that cannot safely share the checkout; request separate authorization before any worktree or other Git operation.

## 4. Integrate

Review every change against AGENTS.md and the backend's instructions. Resolve contract mismatches before testing. Keep backend deployment ordering explicit: an Android release does not deploy the backend, and unreleased API capabilities must not be assumed available.

Update AGENTS.md and relevant docs when architecture, workflows, environments, verification, or release behavior changed. Do not change app version metadata here; use `/wallet-release X.Y.Z` separately.

## 5. Verify and review

Run the narrowest complete offline checks from AGENTS.md for each changed repository. Use `/wallet-verify` when helpful. An ADB-connected developer phone may be used for authorized in-place DEV installation, logcat, and non-mutating manual acceptance; guarded synthetic wallet-mutation tests remain serial and isolated-emulator-only. Live API and deployment checks require separate authorization.

Finish with `/wallet-review` or the `wallet-review` agent. Address actionable findings and rerun affected checks. Report implemented behavior, changed files in each repository, test results, backend/deployment dependencies, and residual risks.
