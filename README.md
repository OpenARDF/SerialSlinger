# SerialSlinger

SerialSlinger is a desktop app for configuring SignalSlinger devices through a graphical interface instead of raw serial commands.

Download the latest build: [Install SerialSlinger](https://www.jdeploy.com/gh/OpenARDF/SerialSlinger)

License: MIT. See [LICENSE](/Users/charlesscharlau/Documents/GitHub/SerialSlinger/LICENSE).

## What It Does

When a SignalSlinger is connected, SerialSlinger is intended to:

1. connect to the device
2. read the current settings
3. show those settings in a table
4. let you edit them in the app
5. write the requested changes back to the device

The goal is to make SignalSlinger setup practical without memorizing serial commands.

## Using a saved race in the field

On Android and desktop, **Load Clone Settings** saves one local copy of the
source settings. A successful reload or replacement updates that copy.
Connecting another fox, editing its settings or closing the app leaves the
saved record intact.

Open **Saved Clone** with or without a transmitter to review the source,
save time, station ID, schedule, speeds and frequencies. The record shows
the last race you loaded or edited. It cannot confirm what each fox is running.

To revise that copy without a transmitter, choose **Saved Clone** and then
**Edit Clone Settings**. For SignalSlinger you can change the station ID,
event type, start and finish, days to run, code speeds and frequencies.
For Arducon you can change the station ID, schedule and ID speed.
An event that has ended can be rescheduled here.

**Cancel** leaves the saved copy and the current selection alone.
**Save Changes** replaces the one local copy, marks it **Edited locally**
and clears the previous selection. It sends nothing to a transmitter.
Review the revised race and choose **Use for Cloning** when ready.
The original source identity stays with the record for the restore warning.

**The Configuration Cable MUST remain connected throughout cloning and device
configuration.** Disconnecting it interrupts the operation. If prompted to
disconnect external power, disconnect only the external power supply.
Wait until SerialSlinger finishes verification before unplugging the cable.

To configure a spare, select **Use for Cloning**, connect the spare and verify
its fox role. Press **Clone** and follow the power prompt. The spare keeps
its own role and follows the original start, finish and total day count.
After the last scheduled finish, the saved race remains available for review.

To undo an accidental change on the original source, choose **Saved Clone**
and **Use for Cloning**, then press **Clone**. Check the unit and schedule
before choosing **Restore to Source**. The current fox role stays in place.
**Reload Clone Settings** does the reverse and replaces the saved record with
the settings currently on the transmitter.

## Platform Status

- Desktop install and run verified on macOS, Windows, and Linux
- Android is supported for tablet/mobile workflows

## Project Status

The project currently includes:

- a UI for loading, editing, and submitting settings
- automatic serial-port discovery and SignalSlinger probing
- shared protocol, settings, and session logic in a Kotlin Multiplatform core

## More Information

- [SignalSlinger Partner Project](https://github.com/OpenARDF/SignalSlinger)
- [Development workflow](docs/development-workflow.md) — target `Development1` for contributions
- [Release workflow](docs/release-workflow.md)
