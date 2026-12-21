---
description: Implements explicitly required WalletTracker API changes in the sibling WalletTrackerBackend checkout while preserving Android compatibility and avoiding deployments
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
    resource: "*/WalletTrackerBackend/*"
    effect: allow
  - action: external_directory
    resource: "*/WalletTrackerBackend/*"
    effect: allow
  - action: shell
    resource: "*"
    effect: ask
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

Work only when the orchestrator explicitly assigns a required backend change. Use the local `backend` reference, normally ../WalletTrackerBackend. If it is missing or not attached, stop and request the correct local checkout; never clone, create, or substitute a repository.

Read the backend repository's own AGENTS.md, README, architecture, and test guidance before editing. Those instructions govern backend work; Android conventions do not override them. Inspect existing API-v2 contracts and preserve idempotency, record versions, cursor/tombstone behavior, validated bill shares, and backward compatibility.

Keep changes inside the local backend checkout. Do not deploy, migrate live data, call DownOps, use production credentials, perform financial writes, use Code Mode or MCP mutation tools, or mutate Git history. Use only read-only Git commands without approval; any other shell command requires an explicit permission decision and must remain an offline backend check.

Return files changed, API contract and migration effects, tests run, required deployment ordering, and Android integration notes.
