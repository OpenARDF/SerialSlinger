# Packaging And Release

This document collects packaging details that are useful for maintainers and contributors, while keeping the repository `README.md` focused on end users. The end-to-end release procedure is documented in [release-workflow.md](/Users/charlesscharlau/Documents/GitHub/SerialSlinger/docs/release-workflow.md).

## jDeploy Workflow

From the repository root:

- `npm install`
- increment Android `versionCode` in `androidApp/build.gradle.kts` from the previously deployed build
- `npm run jdeploy:prepare`
- `npm run jdeploy:package`
- `npm run jdeploy:install-local`
- `npm run jdeploy:verify-install`
- `npm run jdeploy:local`
- `npm run jdeploy:pack-preview`
- `npm run jdeploy:release-preflight`
- `npm run release:checklist -- --file <checklist.json> --phase pre-tag`
- `npm run release:notes -- --checklist <checklist.json>`
- `npm run release:checklist -- --file <checklist.json> --phase final`

On macOS, local desktop scripts resolve JDK 17 through `/usr/libexec/java_home`.
Install a registered full JDK 17, such as Eclipse Temurin 17, and verify it with
`/usr/libexec/java_home -V` before running the jDeploy or desktop UI commands.

These tasks prepare and use the executable desktop jar layout that jDeploy expects under:

- `shared/build/jdeploy`

The generated jar is:

- `shared/build/jdeploy/SerialSlinger-jdeploy.jar`

Notes:

- `npm install` pulls in the project-local `jdeploy` CLI used by the smoke-test workflow.
- `npm run jdeploy:prepare` explicitly rebuilds and verifies the generated desktop jDeploy bundle.
- The npm-facing jDeploy commands run through Node wrappers so the same package, install, verify, and local-run commands work from the default Windows npm shell as well as macOS/Linux shells.
- `npm run jdeploy:package`, `npm run jdeploy:install-local`, and `npm run jdeploy:local` automatically prepare the bundle first.
- `npm run jdeploy:package` creates a local `jdeploy-bundle/` directory for install and publish preparation. It is generated output and ignored by git.
- `npm run jdeploy:install-local` also creates a local `jdeploy/` working directory while preparing installer metadata. It is also generated output and ignored by git.
- For local prerelease testing before the first real jDeploy publish, prefer `npm run jdeploy:local`.
- `npm run jdeploy:verify-install` runs jDeploy's installation verification against the current local `package.json`.
- `npm run jdeploy:pack-preview` shows the exact npm and jDeploy package payload without publishing anything.
- `npm run jdeploy:release-preflight` checks that the Gradle version, npm version, jDeploy workflow, intended `v*` release tag, and generated desktop jDeploy bundle are aligned before a public release tag is pushed.
- `npm run release:checklist` verifies that every required release checklist item for a phase is either completed with evidence or explicitly skipped with a skip reason and requester.
- `npm run release:checklist:update` records checklist evidence without hand-editing JSON.
- `npm run release:notes` validates the checked release-notes file named by the checklist.

## Versioning Rules

Android and jDeploy deployments are kept in sync as one SerialSlinger release. Unless a release is explicitly scoped differently, each deployment uses the next plain numeric `x.y.z` version with no alphabetical suffix. Increment the `z` patch field from the previous deployment, keep Android `versionName`, the desktop app display version, and the npm/jDeploy package version aligned to that same `x.y.z`, and increment Android `versionCode` from the previously deployed build.

Alphabetical suffixes are only for local verification builds. Do not publish a jDeploy or Android deployment with an alphabetical suffix unless that exception is explicitly requested.

## Local Verification Builds

For local testable in-progress Android and desktop builds, keep the release version at `x.y.z` and increment only the alphabetical suffix:

- app-visible version: `1.0.98a`
- npm/jDeploy package version: `1.0.98-a`

Current workflow:

1. leave `serialSlingerVersion` in [build.gradle.kts](/Users/charlesscharlau/Documents/GitHub/SerialSlinger/build.gradle.kts) at the intended release version
2. run `just local-version-bump` to increment `serialSlingerVersionSuffix` for each new test build: `a`, `b`, `c`, ... then `aa`, `ab`, ...
3. keep `package.json` and `package-lock.json` aligned to the npm-safe form with a hyphen before the suffix
4. clear the suffix before any deployment so Android and jDeploy publish as plain `x.y.z`

The Justfile local app/package recipes (`desktop-run`, `android-debug`, `jdeploy-prepare`, `jdeploy-package`, `jdeploy-install-local`, `jdeploy-local`, `jdeploy-pack-preview`, `macos-app-image`, and `macos-dmg`) run `just local-version-bump` first. Compile/test and release-preflight recipes do not auto-bump.

This keeps local Android and desktop builds visibly distinct during testing without accidentally publishing a suffixed version.

## GitHub Release Workflow

The repository includes a macOS-focused GitHub Actions workflow at [.github/workflows/jdeploy-release.yml](/Users/charlesscharlau/Documents/GitHub/SerialSlinger/.github/workflows/jdeploy-release.yml).

It:

- uses pinned macOS, Java, Node, and GitHub Action revisions
- accepts only a manual request from protected `main` whose exact commit already passed required CI
- defaults to a complete dry run with no tag or public mutation
- prepares and verifies final assets locally before any upload
- reruns packaging-specific desktop verification and jDeploy preflight without duplicating the full Android/desktop source gate
- targets GitHub releases rather than npm publishing
- applies macOS wrapper branding and the final ad-hoc signature before archiving, then verifies a fresh extraction
- creates SHA-256 release evidence and GitHub artifact attestations
- requires the protected `production` environment for publication
- reads back every draft asset before making the release public
- refreshes moving `jdeploy` metadata only after the immutable release succeeds, while preserving the previous primary as its fallback

Pull requests and pushes to `Development1` and `main` run the desktop/Android build-and-test workflow. Checklist/release-note-only changes use the same required check but skip the Android SDK and Gradle lane; source, script, workflow, build, and general documentation changes receive the complete gate. Separate pinned Linux and Windows workflows install the local jDeploy package and execute its hardware-free version probe through the genuine installed launcher on native x64 and ARM64 GitHub-hosted runners. Their manual path accepts a `release_tag`, downloads the exact public installer for that tag, and probes the installed release.

The intended release flow is:

1. increment the shared release label in `build.gradle.kts`, `package.json`, and `package-lock.json` to the next plain `x.y.z` version, with no alphabetical suffix
2. increment Android `versionCode` in `androidApp/build.gradle.kts` from the previously deployed build
3. run `just release-check` and `just secret-check`
4. review platform parity:
   - ask whether any Android app changes in the release should also be carried into the desktop app
   - ask whether any desktop app changes in the release should also be carried into the Android app
   - either carry the needed changes across or explicitly record why no cross-platform change is needed
5. run `just android-signing-check`; record the signed AAB and matching Play upload-certificate fingerprint
6. run `just android-instrumentation` on a physical Android device and record the device/OS/test-count evidence
7. with explicit destructive-write approval, run `./scripts/android-regression.sh --serial <adb-serial>` against the named attached SignalSlinger and record its final readback
8. run the desktop app regression series on macOS with a real attached SignalSlinger
9. run `just macos-installed-smoke`, review the hosted Windows Intel x64, Windows ARM64, Linux Intel x64, and Linux ARM64 candidate results, and dispatch the ARM64 workflows with the release tag after publication; record concrete evidence for each architecture or an explicit skip reason and requester
10. create `docs/release-notes/vX.Y.Z.md` from [release-notes-template.md](/Users/charlesscharlau/Documents/GitHub/SerialSlinger/docs/release-notes-template.md), validate it with `npm run release:notes -- --checklist <checklist.json>`, and provide the Android release-notes section as copyable Play Console text
11. copy [release-checklist-template.json](release-checklist-template.json), record the acceptance evidence and leave `merged-to-main` pending
12. follow [candidate preparation](release-workflow.md#candidate-preparation) to merge into `Development1`, promote to protected `main` by PR and sync back by PR. Record the resulting check in an evidence-only topic, validate the pre-tag checklist, repeat promotion and sync, and verify the final source commit's required check
13. dispatch `jDeploy Release` with `publish=false`, review the proven artifact and generated manifest, and correct any failure before publication
14. dispatch the same version from the same protected `main` commit with `publish=true`, approve the `production` environment job, and watch it through publication and metadata readback
15. download the public release, verify it against `release-manifest.json`, and verify the GitHub attestation; the manifest and workflow run replace tag-only and post-publication evidence commits

The release checklist gate is mandatory unless the user specifically asks to skip an item. A skipped item must be recorded in the checklist with both a concrete reason and the requester.

Keep desktop and Android releases in sync by default. Do not run a separate Android-only release flow with different versioning, tests, or parity checks unless that difference is explicitly requested for the release.

Do not push a normal public release tag until physical instrumentation and both real-device regression passes have completed:

- complete Android instrumentation on a physical Android device. This is a non-destructive app/lifecycle gate and does not replace attached-transmitter acceptance.
- automated Android regression on a real attached SignalSlinger test device. The regression is destructive to the attached device settings and starts from normal Android UI mode before exercising normal-mode load, setting submit, schedule, raw command, log, and clone paths. Obtain explicit target and write-risk approval before running it. The helper snapshots and restores the original identity, event profile, speeds, schedule, and running state even when a step fails, then records direct final readback. With one attached unit, the required clone-path evidence is safe rejection of a same-device clone; an actual clone write requires a distinct target unit.
- desktop app regression on macOS with the SerialSlinger desktop UI launched against a real attached SignalSlinger. The pass should exercise the actual app window, not only the desktop smoke CLI: connect/load, normal-mode setting edits and submit, relative start-time scheduling, disable event, sync/set time, raw command/log behavior, clone where appropriate, and post-test CLI readback to confirm the device is left in a known acceptable state. Before GUI automation, close any installed SerialSlinger app, launch the checkout with Gradle, and confirm the tested window/log session shows the intended version, process ID, and launch directory so installed-app sessions do not contaminate the regression log.

Do not treat cross-platform desktop support as covered by the macOS regression alone. The release checklist must include packaged-app smoke items for Windows Intel x64, Windows ARM64, Linux Intel x64, and Linux ARM64. If one of those architectures cannot be tested for a specific release, record it as a skipped checklist item with the concrete reason and the requester who accepted the risk. Linux install/run has been demonstrated, so a skipped Linux smoke item is an evidence gap for that release, not a statement that Linux is unsupported or only aspirational.

The chosen public package identity is `serialslinger`. The shared public and app version line is the current plain `x.y.z` value in `build.gradle.kts`.

The publish guards are enforced by [scripts/check-jdeploy-publish.mjs](/Users/charlesscharlau/Documents/GitHub/SerialSlinger/scripts/check-jdeploy-publish.mjs) through `package.json`'s `prepublishOnly` hook and by the workflow-only `SERIALSLINGER_ALLOW_GITHUB_RELEASE_PUBLISH=1` guard. The jDeploy launcher dependencies are explicitly bundled so GitHub release tarballs remain self-contained.

## macOS Packaging

From the repository root on macOS:

- `./gradlew verifyDesktopPackagingEnvironment`
- `./gradlew desktopAppImage`
- `./gradlew desktopDmg`

The generated packaging artifacts are written under:

- `shared/build/packaging/output`

Notes:

- `desktopDmg` currently produces an unsigned `.dmg` for local drag-and-drop testing.
- Apple signing and notarization can be added later for normal end-user distribution.
- The jDeploy macOS wrapper receives a final ad-hoc signature after customization so its bundle integrity is valid, but it is not a Developer-ID/notarized direct-distribution artifact. `syspolicy_check distribution` must become a required gate when Apple signing credentials are introduced.
- The packaged macOS installer version, the in-app SerialSlinger version, and the jDeploy/npm version all come from the same version declaration in `build.gradle.kts`.
- The packaging preflight task checks that the active JDK actually includes `jpackage` before packaging starts.

## Windows Packaging

From the repository root on Windows:

- `gradlew.bat verifyDesktopPackagingEnvironment`
- `gradlew.bat desktopExe`
- `gradlew.bat desktopMsi`

The generated packaging artifacts are written under:

- `shared\\build\\packaging\\output`

Notes:

- `desktopExe` is the simplest Windows installer target to start with.
- `desktopMsi` may require Windows packaging tooling such as WiX depending on the local JDK and `jpackage` setup.
- Windows installers use the same shared version line as macOS packaging, the in-app SerialSlinger version, and the jDeploy/npm package.
- Release validation must explicitly cover Windows Intel x64 and Windows ARM64 packaged-app smoke, or record an approved checklist skip for the missing architecture. The pinned Windows workflow uses native GitHub-hosted runners for both architectures and supports a tag-specific retrospective ARM64 installer probe.

## Linux Packaging

Use the jDeploy package as the default Linux desktop distribution path. The desktop app has been demonstrated to install and run on Linux. The pinned Linux workflow installs and probes candidates on native GitHub-hosted x64 and ARM64 runners and supports a tag-specific retrospective ARM64 installer probe. For release validation, record those exact-commit or exact-tag results; if a required run is unavailable, record an approved checklist skip with the concrete reason and requester.

## Android Signed Bundles

SerialSlinger's Android module can load release signing inputs from either:

- a local `keystore.properties` file in the repository root
- environment variables prefixed with `SERIALSLINGER_UPLOAD_`

The recommended local setup is:

1. copy [keystore.properties.example](/Users/charlesscharlau/Documents/GitHub/SerialSlinger/keystore.properties.example) to `keystore.properties`
2. fill in:
   - `storeFile`
   - `storePassword`
   - `keyAlias`
   - `keyPassword`
   - optional `certificateSha256` only when intentionally overriding the checked
     [Play upload-certificate fingerprint](/Users/charlesscharlau/Documents/GitHub/SerialSlinger/docs/android-upload-certificate.sha256)

The real `keystore.properties` file is ignored by git and should not be committed.

Useful commands:

- `./gradlew printAndroidReleaseSigningStatus`
- `just android-signing-check`

`scripts/build-signed-bundle.sh` prefers the ignored local `keystore.properties` file when its password fields are complete. When either password is absent or blank on macOS, it defaults the keystore path and alias to the established SerialSlinger upload-key locations and reads the shared PKCS#12 store/key password from the `SerialSlingerUploadStorePassword` login-Keychain service without printing it. `SERIALSLINGER_UPLOAD_KEY_PASSWORD` remains available if a future keystore uses a separate private-key password. The checked certificate fingerprint was independently matched to Play Console on October 1, 2026. The final verification rejects unsigned AABs and certificates that do not match that fingerprint. A plain `bundleRelease` can still produce an unsigned bundle when signing inputs are absent and therefore is not proof of Play-upload readiness.

The hosted [Android Play deployment workflow](/Users/charlesscharlau/Documents/GitHub/SerialSlinger/.github/workflows/android-play-deploy.yml) is deliberately separate from desktop/jDeploy publication. It uses an official Google Play Publishing API edit transaction and is limited to the internal-testing track. Its `commit_edit=false` default uploads and validates the signed bundle inside an edit, then deletes the edit so nothing becomes live. `commit_edit=true` commits the validated edit for internal testers. Production promotion remains a separate explicit Play Console action.

Configure these values as secrets on the protected `android-play-internal` GitHub environment:

- `ANDROID_UPLOAD_KEYSTORE_BASE64`
- `ANDROID_UPLOAD_STORE_PASSWORD`
- `ANDROID_UPLOAD_KEY_ALIAS`
- `ANDROID_UPLOAD_KEY_PASSWORD`
- `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON`

The service account should have only the Play Console permissions needed to upload releases to internal testing. The workflow materializes credentials only in the ephemeral runner, verifies the upload certificate before contacting Play, attests the signed AAB, serializes edits through workflow concurrency, and removes temporary credential files in an `always()` step.

For normal releases, use the same shared release flow above before building or uploading an Android bundle. That means the shared release label and Android `versionCode` move together, platform parity is reviewed, and the Android tablet regression remains part of the release gate. Only diverge from the jDeploy release procedure when a release is intentionally scoped to Android and that exception is recorded.
