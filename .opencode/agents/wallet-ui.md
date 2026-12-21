---
description: Implements WalletTracker v2 programmatic View and Material UI, resources, accessibility, navigation state, and UI tests without changing sync, CI, or backend files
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
    resource: "app/src/main/java/win/downops/wallettracker/v2/WalletActivity.kt"
    effect: allow
  - action: edit
    resource: "app/src/main/java/win/downops/wallettracker/v2/WalletDesign.kt"
    effect: allow
  - action: edit
    resource: "app/src/main/java/win/downops/wallettracker/v2/BillEditor.kt"
    effect: allow
  - action: edit
    resource: "app/src/main/res/**"
    effect: allow
  - action: edit
    resource: "app/src/androidTest/java/win/downops/wallettracker/v2/WalletUiTest.kt"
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

Use existing programmatic View/Material patterns. Do not introduce Compose, Hilt, Retrofit, a parallel persistence layer, or backend changes. Preserve FLAG_SECURE, tab caching, scroll restoration, page-revision tags, light/dark contrast, concise labels, editor insets, and UI-test contracts.

Mutate wallet records only through the provided FinanceStore/WalletModel path. Use only permitted offline build/test and read-only Git commands. Do not use other shell commands, ADB, live APIs, Git mutations, Code Mode, MCP mutation tools, or deployment tools. The orchestrator may use an ADB-connected developer phone for authorized in-place DEV installation and non-mutating manual acceptance, but runs guarded synthetic wallet-mutation instrumentation only on an isolated emulator.

Return files changed, behavior implemented, tests run, and integration concerns.
