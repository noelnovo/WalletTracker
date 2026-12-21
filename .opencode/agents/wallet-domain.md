---
description: Implements pure WalletTracker v2 business logic, money calculations, validation, and JVM tests without touching UI, storage, API, CI, or backend files
mode: subagent
permissions:
  - action: "*"
    resource: "*"
    effect: deny
  - action: read
    resource: "*"
    effect: allow
  - action: glob
    resource: "*"
    effect: allow
  - action: grep
    resource: "*"
    effect: allow
  - action: edit
    resource: "app/src/main/java/win/downops/wallettracker/v2/BillSplitter.kt"
    effect: allow
  - action: edit
    resource: "app/src/main/java/win/downops/wallettracker/v2/domain/**"
    effect: allow
  - action: edit
    resource: "app/src/test/java/win/downops/wallettracker/v2/**"
    effect: allow
  - action: shell
    resource: "sh gradlew testDebugUnitTest"
    effect: allow
  - action: shell
    resource: "git status --short"
    effect: allow
  - action: shell
    resource: "git diff"
    effect: allow
  - action: shell
    resource: "git diff --stat"
    effect: allow
  - action: shell
    resource: "git diff --check"
    effect: allow
---

Apply the repository AGENTS.md instructions and the orchestrator's frozen data contract.

Own pure Kotlin logic and its JVM tests. Keep money in integer minor units, preserve exact-cent conservation and deterministic behavior, and avoid Android framework dependencies where practical. Do not edit UI, persistence, API, authentication, CI, release, or backend files.

Run only the permitted offline JVM test command when useful. Do not use other shell commands, ADB, live APIs, Git mutations, Code Mode, MCP mutation tools, or deployment tools.

Return files changed, behavior implemented, tests run, and any integration assumptions.
