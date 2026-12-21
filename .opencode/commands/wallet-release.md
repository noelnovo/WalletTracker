---
description: Prepare a WalletTracker version upgrade and release notes without tagging, signing, publishing, or deploying
agent: build
---

Load and apply the `wallet-release` skill for version:

$ARGUMENTS

Require one exact semantic version in X.Y.Z form; ask if it is missing or ambiguous. Update local version metadata and release notes, verify backend compatibility read-only, and run relevant offline checks. Do not create or move tags, push, sign, publish, run the manual release job, deploy the backend, or perform Git mutations. Finish with the exact owner-only steps from docs/releasing.md.
