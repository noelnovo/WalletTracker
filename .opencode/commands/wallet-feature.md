---
description: Implement a WalletTracker feature with scoped agents, optional sibling-backend work, verification, and review
agent: build
---

Load and apply the `wallet-feature` skill for this request:

$ARGUMENTS

If the request is empty or too ambiguous to establish acceptance criteria, ask before editing. Use the main agent as orchestrator, built-in explore for discovery, and only the relevant wallet-* agents. Attach the local `backend` reference and delegate wallet-backend only when a backend change is genuinely required. Do not bump the app version, deploy, publish, or perform Git mutations as part of ordinary feature implementation.
