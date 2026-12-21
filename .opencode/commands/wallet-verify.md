---
description: Run WalletTracker verification appropriate to the current Android, automation, or cross-repository changes
agent: build
---

Inspect the current diff and AGENTS.md, then run the narrowest complete set of relevant offline verification. Include Android JVM/debug/unsigned-release checks for app behavior changes, Python suites for automation changes, and the backend repository's own checks for backend changes. Compile instrumented tests when relevant. An ADB-connected developer phone may be used for authorized in-place DEV installation, logcat, and non-mutating manual acceptance; run guarded synthetic wallet-mutation instrumentation only serially on an isolated emulator and never on a personal phone.

Do not use live APIs, deploy, publish, or mutate Git. Report commands, results, and remaining unrun device or production checks.
