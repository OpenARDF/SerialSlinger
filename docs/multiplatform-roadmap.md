# SerialSlinger Multiplatform Roadmap

## Current State

SerialSlinger supports Android, macOS, Windows, and Linux. The apps share
Kotlin protocol, settings, and session logic for reading and configuring
connected devices. See the [developer guide](developer-guide.md) for the
platform architecture and the [release workflow](release-workflow.md) for
validation and distribution.

## Near-Term Roadmap

### Google Play production readiness

Complete these items before applying for production access for
`com.SerialSlinger.openardf`. Review this checklist monthly and before applying.
Update the review date and open items here. When closing an item, link the
build, test result, or dated Play Console observation that supports it.

**Last reviewed December 7, 2026.** Play confirmed 2.1.1 (35) was available
to internal testers in release 23. The signed bundle passed the Android 15
16 KB emulator smoke test. Physical USB testing was waived for this release.
USB and temperature-log continuity on foldables, the screenshot inventory,
closed-test progress, and production eligibility still need evidence.
[Internal release in Play Console](https://play.google.com/console/u/1/developers/7559128284059430620/app/4972834265890279115/tracks/4699612350894218954/releases/23/details) · [2.1.1 verification checklist](release-checklist-2.1.1.json)

- [ ] Allow the folded outer screen to use portrait. The activity currently
  requests `sensorLandscape`, while its narrow layout already stacks the controls.
  Check that device settings, action buttons, and logs are reachable in that layout.
- [ ] Keep an active temperature log running when Android recreates the main
  activity. Its `onDestroy()` handler currently disables logging. Verify that
  a real USB session and temperature log continue through rotation or folding
  and that the operator can still stop logging explicitly.
- [ ] Run the Tier 3 tests on both 1:1 and 4:3 foldable profiles. Rotate, fold,
  unfold, and resize in split-screen while editing device settings. Verify that
  unsent values and scroll position survive, controls respond, and the app fills
  the window without clipping or letterboxing. Record the build, emulator
  results, and hardware-session evidence. [Android Tier 3 tests](https://developer.android.com/docs/quality-guidelines/adaptive-app-quality/tier-3)
- [ ] Complete the listing and verify its screenshots in Play Console. Capture
  two standard phone screenshots and three foldable views from a passing build
  (1:1 unfolded, 4:3 unfolded, and 10:16 folded portrait). Google accepts
  emulator captures. Tier 3 and foldable screenshots are required from April
  2027. [Google Play adaptive quality requirements](https://developer.android.com/blog/posts/google-play-adaptive-quality-standards)
- [ ] Check this package's production-access dashboard. Record the required
  tester count and duration if Play requires a closed test, complete the test,
  and verify eligibility. Recheck the candidate's target API, merged release
  permissions, outstanding policy declarations, and listing status before
  applying. The verified 2.1.1 bundle targets API 37 and requests no device
  location, SMS, or call-log permissions. The January 27, 2027 precise-location
  declaration does not apply to this build. [Play location policy](https://support.google.com/googleplay/android-developer/answer/17033915)
- [ ] Review Android vitals for process and bitmap memory ahead of the February
  2027 thresholds. Record the 28-day metrics or that Play has insufficient
  data. The signed 2.1.1 bundle contains 7,228,876 bytes of uncompressed DEX,
  below the 10 MB app threshold for mandatory code optimization. Recheck the
  production candidate in App Bundle Explorer. [Play technical quality requirements](https://support.google.com/googleplay/android-developer/answer/17492799)

### Firmware updates on Android and desktop

- Before asking the operator to program a device, show its installed firmware
  version and the newest compatible version available on GitHub.
- If GitHub is unavailable and a newer compatible version is stored locally,
  label it as the newest version saved on this phone, tablet or computer.
  Make clear that the latest GitHub version could not be verified.
- Make programming the displayed version the primary action. Keep a secondary
  option to choose a saved or specific version for recovery.
- Share version selection and the information shown before programming across
  Android and desktop so operators can make the same choice on either platform.

### Schedule editing on Android and desktop

- When a change to the start or finish time would affect **Days To Run**, ask
  the operator to choose the intended day count before submitting the schedule.
- Validate the chosen count and the resulting multi-day duration. After
  configuring the transmitter, read the schedule back from the device and
  verify that it matches the requested settings.

### Future Device Controls

- evaluate an advanced thermal shutdown threshold control; keep the cutoff
  read-only until firmware command semantics, safety limits, validation, and
  tester guidance are defined

### Release Workflow

- evaluate Developer ID signing and Apple notarization after a successful
  dry run and production deployment from protected `main` under the
  [development workflow](development-workflow.md)
- evaluate automated Play production staged rollouts only after the protected
  internal-testing upload has been exercised and its readback is reliable

## Initial Planning Notes

These were the foundation tasks and design questions from the initial backlog.
The [stack decision](stack-decision.md), [first settings table](first-settings-table.md),
and [domain model](domain-model.md) document the resulting design.

### Foundation

- choose the implementation stack for desktop and future mobile support
- document the first supported settings table
- define the initial device settings model
- define connection and error states

### TDD First Targets

- a `DeviceSettings` model test
- a field validation test suite
- a settings diff test suite
- a protocol parser/encoder test suite
- an application workflow test suite for `load -> edit -> submit`

### First UX Questions To Answer

- Which settings are always visible in the first table?
- Which fields are read-only vs editable?
- How should invalid values be shown before submit?
- Should submit send all values or only changed values?
- Should the UI refresh from device after submit automatically?
