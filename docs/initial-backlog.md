# Initial Backlog

## Foundation

- choose the implementation stack for desktop and future mobile support
- document the first supported settings table
- define the initial device settings model
- define connection and error states

## TDD First Targets

- a `DeviceSettings` model test
- a field validation test suite
- a settings diff test suite
- a protocol parser/encoder test suite
- an application workflow test suite for `load -> edit -> submit`

## First UX Questions To Answer

- Which settings are always visible in the first table?
- Which fields are read-only vs editable?
- How should invalid values be shown before submit?
- Should submit send all values or only changed values?
- Should the UI refresh from device after submit automatically?

## Future Device Controls

- evaluate an advanced thermal shutdown threshold control; keep the cutoff
  read-only until firmware command semantics, safety limits, validation, and
  tester guidance are defined

## Near-Term Firmware Update UX

- when checking for a firmware update, show the connected device's installed
  version and the newest compatible version available from GitHub before asking
  the user to proceed
- if GitHub is unavailable and a newer compatible update is stored locally,
  identify it as the newest version saved on the device rather than implying
  that it is the latest GitHub release
- make updating to the displayed version the primary action; keep locally
  stored and specifically selected versions available through a secondary
  choice for uncommon update and recovery needs
- use shared update-selection and presentation logic where practical so Android
  and desktop provide the same review information before an update begins

## Near-Term Schedule Editing UX

- when changing a start or finish time would affect Days To Run, ask the user to
  choose the desired number of days before submitting the schedule; validate the
  chosen count and resulting multi-day duration, then perform a fresh device
  readback on both Android and desktop

## Release Workflow

- evaluate Developer ID signing and Apple notarization after the main-only,
  dry-run-first release workflow has completed a production deployment
- evaluate automated Play production staged rollouts only after the protected
  internal-testing upload has been exercised and its readback is reliable
