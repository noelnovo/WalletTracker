# WalletTracker Android contributor guide

This file is for OpenCode and other coding agents. Work from the current source, not generated APK/build output. Keep changes minimal and preserve wallet data, sync correctness, and the existing signing identity.

## Current project shape

- Single Android app module: `:app`; package/namespace `win.downops.wallettracker`.
- Native Android Views + Material components, Kotlin coroutines, `AndroidViewModel`/`StateFlow`, `SQLiteOpenHelper`, `org.json`, and a small OkHttp API-v2 client. The active app is not Compose.
- Java 21 and Android SDK 36 are required to build; source/bytecode targets JVM 11. `minSdk` is 24 and `targetSdk` is 36.
- Dependencies are centralized in `gradle/libs.versions.toml`. Root `build.gradle.kts` deliberately pins patched transitive/security versions; do not bypass those constraints or narrow the CycloneDX SBOM scope.
- Source lives under `app/src/`. Ignore generated `app/build/`; files under `app/release/` are artifacts, not source.

## OpenCode repository workflow

- For multi-layer feature work, use `/wallet-feature <request>`; the main `build` agent orchestrates built-in `explore` and scoped wallet agents under `.opencode/agents/`. Small isolated changes may remain with the main agent.
- Use `/wallet-verify` for scoped verification and `/wallet-review` for independent read-only review. Do not concurrently edit shared files, run Gradle builds, or use the emulator.
- Use `/wallet-release X.Y.Z` for a separately requested version upgrade and release preparation. Ordinary feature work does not change versions, tag, sign, publish, or deploy.
- `opencode.jsonc` exposes the local sibling backend as the `backend` reference at `../WalletTrackerBackend`. Attach it only when needed, follow the backend's own instructions, and delegate local backend edits to `wallet-backend`. If relocating or renaming the checkout, update the reference and its matching permission globs; no master repository is required and remotely refreshed caches are not editing checkouts.
- See `docs/opencode-workflow.md` for ownership, cross-repository setup, and command usage. Keep agent scopes, commands, skills, and this guidance synchronized when workflows change.

## Active architecture: v2 only

`app/src/main/AndroidManifest.xml` launches only `.v2.WalletActivity`. Old v1 activities/fragments remain as dormant migration/reference code; do not route users through them or mix their architecture into v2.

| Area | Current implementation | Contributor boundary |
| --- | --- | --- |
| Launcher, tabs, editors, settings | `app/src/main/java/win/downops/wallettracker/v2/WalletActivity.kt` | Programmatic View/Material UI for Expenses, Bills, Debts, Settings, authentication, conflicts, and migration. Keep business logic in testable collaborators rather than growing this UI shell unnecessarily. |
| View factories/theme helpers | `v2/WalletDesign.kt` | Reuse these patterns and day/night theme attributes. |
| Itemized bill editor | `v2/BillEditor.kt` | Preserve the stepped editor, fixed actions, insets, and exact-share preview. |
| Money/split logic | `v2/BillSplitter.kt` | Pure, JVM-testable integer-minor-unit arithmetic. |
| Auth/account/sync state | `v2/WalletModel.kt` | Owns `FinanceApi`, `FinanceStore`, `LegacyUpgrade`, tokens, account selection, and sync. v2 constructs dependencies directly; it does not use Hilt. |
| Encrypted persistence/outbox | `v2/FinanceStore.kt` | JSON records plus durable pending operations/conflicts in one account-specific SQLite DB. Schema upgrades must be additive/non-destructive. |
| API-v2 transport | `v2/FinanceApi.kt` | `BuildConfig.API_BASE_URL + /api/v2/`, bearer access token, JSON over OkHttp, HTTPS only, redirects disabled. |
| Keystore/crypto | `v2/DeviceVault.kt` | AES-256-GCM record/outbox/conflict encryption and biometric-bound RSA-OAEP refresh-token wrapping. |
| Legacy upgrade | `v2/LegacyUpgrade.kt` | User-consented, recovery-first, exactly-once migration from only the old `walletTracker.db`. |

The legacy `MainActivity`, `ui/`, `data/`, `di/`, Hilt, Retrofit, LiveData, ViewBinding, and `AppMode` code is not the active feature path. Legacy providers choose HTTP **or** SQLite; they do not implement v2 offline-first sync. Change legacy code only for migration/compatibility work.

## Implementation invariants

### Data and sync

- The explicit local-only wallet uses account `local`, never syncs, and must not be silently merged into an authenticated account. Account databases and data-key aliases are bound to both API base URL and authenticated user ID; remembered-login wrapping aliases are user-ID scoped.
- Use `FinanceStore.save(...)` for mutations and follow the existing `WalletModel.changed()` notification/sync path. Do not write a parallel preferences/files/legacy-repository store for wallet records.
- Every mutation keeps its stable record ID and creates a durable outbox operation with a fresh UUID `operation_id` and expected `base_version`. Preserve idempotent retries, category/dependency ordering, cursor pagination, conflict handling, and acknowledgement/edit-race rebasing.
- Sync order is push pending operations, acknowledge/rebase, pull pages of 100, then best-effort server properties. It runs after login/unlock, changes, network return, manual request, and every 30 seconds while unlocked. Do not add unattended sync that bypasses the lock/biometric policy.
- Deletion is a durable soft delete delayed by 6500 ms for Undo. Undo must retain identity and process death must not lose the operation.
- Concurrent edits become user-visible conflicts; never silently overwrite either version. Sign-out removes session material but retains the encrypted cache and pending records; lock/sign-out are not data deletion.
- Itemized-bill acknowledgements must prove extras and shares survived. If an older server normalizes them away, retain/rebase the local bill, block it as `itemized_sync_unavailable`, and require explicit retry after backend upgrade. Never weaken this guard.
- New API capabilities require a separate backend compatibility check. Client registration checks are not authorization, and the backend remains authoritative for validated bill shares.

### Money and records

- Use integer minor units (`Long`) end to end. Never split money with `Double`/binary floating point or invent currency conversions; totals in different currencies stay separate.
- `BillSplitter` enforces positive amounts, at most two decimals, 2–100 uniquely named participants, individually assigned extras, exact-cent conservation, and deterministic remainder distribution. Extend its tests for any behavior change.
- Current record kinds include `category`, `expense`, `bill`, `debt`, and `person`. A new kind/payload needs consistent editor, list/detail, conflict presentation, sync compatibility, migration behavior, and tests—not just a JSON write.

### Security and privacy

- Preserve immediate lock/content clearing on backgrounding, disabled backups/device transfer/cleartext traffic, and no redirect following. `FLAG_SECURE` is currently disabled (screenshots/screen recording allowed) by explicit product decision; do not re-enable or change it without confirmation.
- Access tokens and raw refresh tokens stay in memory. Never persist passwords, plaintext refresh tokens, API secrets, private keys, or a biometric bypass. `SIGN_SECRET` is intentionally empty legacy configuration and is unused by v2.
- Keep AES-GCM associated-data binding and biometric invalidation/fail-closed password fallback intact. Do not weaken Keystore requirements to make tests pass.
- A data-sync 401 forces at most one token refresh and transfer retry. A terminal 401 clears only saved session material and routes to password reauthentication while preserving the encrypted database/outbox; offline and non-401 failures retain the remembered session and cached wallet access.
- Never commit credentials, `local.properties`, keystores, real wallet exports, or personal wallet screenshots. Do not print signing/environment secrets.

### UI and resources

- Follow the existing v2 style: short labels, one primary action per view, compact rows, brief helper text, date pickers, scrollable editor bodies, fixed action footers, and correct system-bar/IME insets.
- Preserve cached tabs, scroll restoration, page-revision tags, and light/dark contrast. Many v2 labels are inline Kotlin; UI tests depend on labels, hints, content descriptions, and tags, so update both deliberately.
- Do not introduce Compose, XML navigation, Hilt, or Retrofit into an isolated v2 feature merely for framework consistency. Larger migrations require a separate, explicit task.

## Build types and environments

Defined in `app/build.gradle.kts`:

- `debug`: private development API `https://wallettracker-dev.int.downops.win`, application ID suffix `.debug`, debuggable, optional development signing through `DEV_KEYSTORE_*` environment variables.
- `release`: minification/resource shrinking, `API_BASE_URL` environment override with production default `https://api.downops.win`. Ordinary local release builds are unsigned and do not publish anything.
- Version fields and `docs/releases/X.Y.Z.md` must be updated together for a release; `versionCode` must increase and this development line retains the `-alpha` suffix.

`config/ci/integration-contract.json` records that the client targets API v2 while the production runtime record is still v1. Do not assume a new API-v2 capability is deployed. Verify backend compatibility separately before releasing a dependent client; an Android release never deploys the backend or runs DB migrations.

## Verification

Run commands from the repository root. Use the narrowest relevant checks, but run the standard app set for Android behavior changes:

```sh
# Secret-free source/API contract check (no live probe by default)
python3 -m scripts.ci.verify_contract

# Python build/release automation; use the second command when ci/ changes too
python3 -m unittest discover -s tests/automation -p 'test_*.py'
python3 -m unittest discover -s ci -p 'test_*.py'

# JVM tests and local debug/unsigned-release verification
sh gradlew testDebugUnitTest assembleDebug assembleRelease

# Add coverage/SBOM or instrumentation APK compilation when relevant
sh gradlew jacocoTestReport cyclonedxBom assembleDebugAndroidTest
```

- JVM tests use JUnit4 under `app/src/test/`; keep pure logic and mocked Android/SQLite/HTTP boundaries there. Do not claim these prove real Keystore, SQLite, UI, or production-network behavior.
- Instrumented storage/migration/UI tests under `app/src/androidTest/` use real Android facilities and synthetic records. Run the wallet-mutation suite only on an isolated/disposable emulator, never a personal or wallet-containing phone, and do not bypass its physical-device guard. See `docs/architecture.md` for the emulator command.
- A developer-owned phone connected over USB/ADB may be used instead of an emulator for in-place DEV installation, logcat, read-only/non-mutating smoke checks, fingerprint enrollment prompts, and manual acceptance. Confirm the device serial and existing signing identity first; never uninstall, clear app data, replace the signer, expose real wallet records, or run synthetic mutation tests on that phone. An emulator is required only for the guarded synthetic/mutation suite or when no suitable device is available.
- `DevApiSmokeTest` is opt-in with instrumentation argument `liveDevApi=true`, debug-only, and expects authenticated rejection from the private dev API. Never make ordinary tests depend on a live API or add financial mutations to smoke tests.
- Do not suppress findings, skip producers, fabricate coverage, or add coverage exclusions to force a green pipeline.

## CI, release, and deployment boundaries

Current sources of truth are `.gitlab-ci.yml`, `docs/releasing.md`, and `docs/automation.md`.

- GitLab owns source CI, security gates, signing, and APK publication. GitHub is a passive backup mirror without active workflows.
- MRs and protected `dev`/`main` pipelines run source/automation/JVM checks, JaCoCo, debug/unsigned-release builds, SBOM, Dependency-Track, and the assigned Sonar gate. A successful branch/MR run alone is not release evidence.
- The external GitLab `ci_config_path`, included workflow ref, and `DELIVERY_CONTROL_SHA` pin trusted delivery code. Editing candidate YAML does not replace that controller. Do not alter pins, security conditions, runner resources, Vault scopes, or external settings as a routine feature change.
- Production publication is only through a fresh protected `vX.Y.Z` tag on exact current `main`, a fresh green tag pipeline/security result, and the authorized manual `release` job. It signs the validated immutable APK with the existing production certificate and publishes verified artifacts to GitLab's package registry.
- Never retag, overwrite an existing package, substitute signing keys, rebuild stale/unverified input, or bypass a failed/skipped security job. Install updates in place; never uninstall or clear app data to solve a certificate mismatch.
- The backend is a separate repository/system (`downops/wallet-tracker-backend`, Kubernetes + ArgoCD + VSO). Keep Android SDK, Gradle, USB/ADB, and local code work local. Use DownOps only for separately requested server/infrastructure work, never as an implicit part of an Android feature or release.

`docs/architecture.md` sections titled historical cutover notes contain retired/contradictory GitHub/Vault instructions. Do not follow them for current delivery; use `docs/releasing.md` instead. Historical files under `config/verification/` are evidence of past runs, not proof of current deployment or approval.

## Keep guidance current

When changing the launcher, architecture, sync/security contracts, build commands, environments, CI, or release process, update this file and the relevant document in `docs/` in the same change.
