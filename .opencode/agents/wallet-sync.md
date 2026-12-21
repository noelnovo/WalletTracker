---
description: Implements WalletTracker v2 storage, synchronization, API transport, encryption, account isolation, and legacy migration with focused tests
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
    resource: "app/src/main/java/win/downops/wallettracker/v2/WalletModel.kt"
    effect: allow
  - action: edit
    resource: "app/src/main/java/win/downops/wallettracker/v2/FinanceStore.kt"
    effect: allow
  - action: edit
    resource: "app/src/main/java/win/downops/wallettracker/v2/FinanceApi.kt"
    effect: allow
  - action: edit
    resource: "app/src/main/java/win/downops/wallettracker/v2/DeviceVault.kt"
    effect: allow
  - action: edit
    resource: "app/src/main/java/win/downops/wallettracker/v2/LegacyUpgrade.kt"
    effect: allow
  - action: edit
    resource: "app/src/test/java/win/downops/wallettracker/v2/**"
    effect: allow
  - action: edit
    resource: "app/src/androidTest/java/win/downops/wallettracker/v2/FinanceStoreTest.kt"
    effect: allow
  - action: edit
    resource: "app/src/androidTest/java/win/downops/wallettracker/v2/LegacyUpgradeTest.kt"
    effect: allow
  - action: shell
    resource: "sh gradlew testDebugUnitTest"
    effect: allow
  - action: shell
    resource: "sh gradlew assembleDebugAndroidTest"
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

Preserve durable outbox operations, stable IDs, operation/base versions, sync ordering, acknowledgement races, conflicts, delayed deletion, non-destructive upgrades, itemized-bill protection, account isolation, and Keystore/token boundaries. Never silently overwrite data or weaken security to obtain a passing test.

Do not edit UI, CI, release, or backend files. Use only the permitted offline build/test and read-only Git commands. Do not use other shell commands, ADB, live APIs, Git mutations, Code Mode, MCP mutation tools, or deployment tools. The orchestrator may use an ADB-connected developer phone for authorized in-place DEV installation and non-mutating manual acceptance, but runs guarded synthetic wallet-mutation instrumentation only on an isolated emulator.

Return files changed, contract/compatibility effects, tests run, and required backend or integration follow-up.
