# OpenCode feature and release workflow

This repository includes project-scoped OpenCode agents, commands, skills, and a named backend reference. The root `AGENTS.md` remains the always-on architecture and safety contract.

## Repository locations

The portable default expects sibling local checkouts:

```text
<development-folder>/
├── WalletTracker/                 # Android; start OpenCode here
│   ├── AGENTS.md
│   ├── opencode.jsonc
│   └── .opencode/
└── WalletTrackerBackend/        # Optional unless backend work is required
```

A common parent directory is **not mandatory**. `opencode.jsonc` names the backend as `backend` and points to `../WalletTrackerBackend`; relative reference paths resolve from the config file's directory. If the backend lives elsewhere, change that entry to an absolute or home-relative local path. No master repository or master repository ID is required.

The default permission globs deliberately match the canonical `WalletTrackerBackend` directory name. When relocating or renaming that checkout, update both the reference and the matching `external_directory`/`edit` rules in `opencode.jsonc`, `.opencode/agents/wallet-backend.md`, and `.opencode/agents/wallet-review.md`. Changing only the reference is not sufficient.

Use a local path for backend edits. A remote Git reference is refreshed/reset in OpenCode's shared cache and is suitable for reading, not a safe editing checkout. References do not bypass permissions: external-directory access may still require approval.

The Android and backend repositories retain independent branches, instructions, tests, CI, and deployment processes. Backend work must follow the backend repository's own `AGENTS.md` and documentation.

## Included agents

| Agent | Purpose |
| --- | --- |
| `wallet-domain` | Pure Kotlin calculations/validation and JVM tests |
| `wallet-sync` | Android encrypted storage, outbox/sync, API transport, Keystore, and migration |
| `wallet-ui` | Programmatic Material UI, resources, and UI tests |
| `wallet-backend` | Explicitly required changes in the local sibling backend checkout; never deploys |
| `wallet-automation` | Offline Python automation and documentation changes |
| `wallet-review` | Read-only findings across Android and, when needed, backend diffs |

The main `build` agent orchestrates and integrates. Built-in `explore` handles discovery. Agents have scoped edit permissions and cannot launch more subagents. Do not give multiple agents ownership of the same file or run concurrent Gradle/device work.

An ADB-connected developer phone can replace emulator use for authorized in-place DEV installation, logcat, and non-mutating manual acceptance. Confirm the serial and signing identity and never uninstall or clear wallet data. Guarded synthetic wallet-mutation instrumentation still requires an isolated emulator; a physical phone is not a substitute for that suite.

## Create a feature

Start OpenCode in the Android repository and invoke:

```text
/wallet-feature Add recurring expenses with monthly scheduling and offline sync
```

Replace the example with the actual feature and acceptance criteria. The orchestrator will:

1. Explore the active v2 code and identify whether backend work is necessary.
2. Freeze the data/API and verification contract.
3. Delegate only relevant, disjoint work to the wallet agents.
4. Integrate changes and update documentation when contracts changed.
5. Run scoped offline verification and an independent read-only review.

Attach the `backend` reference through the client when cross-repository inspection or editing is needed. If the configured path is unavailable, correct it or provide the local checkout; the workflow must not clone or invent a backend repository.

Ordinary feature implementation does **not** bump versions, tag, deploy, or publish. Run verification separately when needed:

```text
/wallet-verify
```

Run the read-only review with:

```text
/wallet-review
```

## Prepare a version upgrade

Use a separate explicit release-preparation command with an exact version:

```text
/wallet-release 3.3.0
```

The `wallet-release` skill calculates and validates the increasing `versionCode`, updates `app/build.gradle.kts`, prepares `docs/releases/X.Y.Z.md`, checks backend compatibility read-only, runs offline validation, and requests an independent review. It preserves the current `-alpha` policy unless separately changed.

It deliberately does not commit, push, tag, sign, publish, invoke the manual production job, deploy the backend, or run migrations. After preparation, follow `docs/releasing.md` for the separately authorized protected-tag and owner-release procedure.

## Maintenance

Keep `.opencode/agents/`, `.opencode/commands/`, `.opencode/skills/`, `opencode.jsonc`, `AGENTS.md`, and this guide in version control. Update them together when responsibilities, paths, verification, or release policies change.
