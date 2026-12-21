---
name: WalletTracker Release Preparation
description: Prepare WalletTracker app version upgrades, release notes, compatibility checks, and offline validation without tagging, signing, publishing, or deploying
---

# WalletTracker release-preparation workflow

Use this only when the user supplies an exact target version `X.Y.Z`. This workflow prepares local metadata and evidence; it does not perform a production release.

## 1. Inspect current state

Read `app/build.gradle.kts`, `docs/releasing.md`, existing `docs/releases/`, current changes in both repositories when applicable, and `config/ci/integration-contract.json`.

Require the semantic `(major, minor, patch)` tuple to increase lexicographically; a higher `versionCode` alone must never authorize a semantic downgrade. Require every component to be in `0..99` so the current encoding remains injective and leaves room for later upgrades. Then compute:

```text
versionCode = major * 10000 + minor * 100 + patch
```

The resulting code must increase, remain consistent with the numeric fields, and stay within Android's positive integer versionCode range. Preserve the current `-alpha` versionName policy unless the user explicitly requests a reviewed policy change.

## 2. Update local release metadata

- Set `majorVersion`, `minorVersion`, and `patchVersion` in `app/build.gradle.kts`.
- Create or update `docs/releases/X.Y.Z.md` using only actual implemented changes and verification evidence; do not invent notes or approvals.
- Add the new version to the release-notes index in `README.md` and remove no earlier entries.
- Update other documentation only when the release workflow or compatibility contract changed.

Do not create a tag, move an existing tag, commit, push, sign, publish, or run a manual release job.

## 3. Check cross-repository compatibility

Determine whether included Android features require new API-v2 behavior. If so, inspect the attached local backend source and its current verification evidence. Confirm compatibility read-only and document the required backend-before-Android deployment order.

Never assume the recorded production runtime supports unreleased API-v2 features. Do not deploy the backend, run database migrations, use production data, or invoke DownOps from release preparation.

## 4. Verify

Run the relevant offline checks from AGENTS.md. For an app release candidate, normally include:

```sh
python3 -m scripts.ci.verify_contract
python3 -m unittest discover -s tests/automation -p 'test_*.py'
python3 -m unittest discover -s ci -p 'test_*.py'
sh gradlew testDebugUnitTest jacocoTestReport assembleDebug assembleRelease cyclonedxBom assembleDebugAndroidTest
```

Also run relevant backend offline checks when its source changed. An ADB-connected developer phone may be used for authorized in-place DEV installation and non-mutating acceptance; execute guarded synthetic wallet-mutation instrumentation only serially on an isolated emulator, otherwise report it as unrun. Do not bypass failed checks or alter quality gates.

## 5. Independent review and handoff

Run `wallet-review` on the final diff and address findings. Summarize version/code changes, test evidence, backend dependencies, and remaining checks.

Finish with the owner-only procedure from `docs/releasing.md`: merge through the required green pipelines, create a fresh protected `vX.Y.Z` tag on exact current MAIN, await fresh tag checks/security, and let the authorized owner run the manual release job. These steps require separate explicit authorization and are not performed by this skill.
