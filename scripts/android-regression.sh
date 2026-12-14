#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
TARGET_SERIAL="${ANDROID_SERIAL:-}"
DEVICE_NAME=""
OUTPUT_DIR="$ROOT_DIR/build/android-regression/$(date +%Y%m%d-%H%M%S)"
APP_ID="com.SerialSlinger.openardf"
MAIN_ACTIVITY="com.SerialSlinger.openardf.MainActivity"
DEFAULT_ANDROID_SDK_ROOT="$HOME/Library/Android/sdk"

usage() {
	cat <<'EOF'
Usage:
  ./scripts/android-regression.sh [--serial <adb-serial>] [--device-name <usb-device-name>] [--output-dir <path>]

Runs a destructive Android tablet regression pass against the attached
SignalSlinger. The pass starts from normal mode by clearing the Android UI
preference file, then exercises normal-mode load, setting submit, schedule,
raw command, log, and clone paths through the debug receiver.
Keep the tablet unlocked and respond to event and target power prompts on it,
including during restoration. Verify external power or the dummy load first.
EOF
}

while [ "$#" -gt 0 ]; do
	case "$1" in
	--serial)
		TARGET_SERIAL="${2:-}"
		shift 2
		;;
	--device-name)
		DEVICE_NAME="${2:-}"
		shift 2
		;;
	--output-dir)
		OUTPUT_DIR="${2:-}"
		shift 2
		;;
	-h | --help)
		usage
		exit 0
		;;
	*)
		echo "Unknown argument: $1" >&2
		usage >&2
		exit 1
		;;
	esac
done

cd "$ROOT_DIR"

if ! command -v adb >/dev/null 2>&1; then
	if [ -x "$DEFAULT_ANDROID_SDK_ROOT/platform-tools/adb" ]; then
		export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$DEFAULT_ANDROID_SDK_ROOT}"
		export ANDROID_HOME="${ANDROID_HOME:-$ANDROID_SDK_ROOT}"
		export PATH="$ANDROID_SDK_ROOT/platform-tools:$PATH"
	else
		echo "adb was not found on PATH, and no SDK was found at $DEFAULT_ANDROID_SDK_ROOT." >&2
		exit 1
	fi
fi

DEVICE_COUNT="$(adb devices | awk 'NR > 1 && $2 == "device" { count++ } END { print count + 0 }')"

ADB_ARGS=()
if [ -n "$TARGET_SERIAL" ]; then
	ADB_ARGS=(-s "$TARGET_SERIAL")
fi

if [ "$DEVICE_COUNT" -eq 0 ]; then
	echo "No authorized Android device is connected." >&2
	exit 1
fi

if [ "$DEVICE_COUNT" -gt 1 ] && [ -z "$TARGET_SERIAL" ]; then
	echo "More than one Android device is connected. Pass --serial or set ANDROID_SERIAL." >&2
	exit 1
fi

COMMON_ARGS=()
if [ -n "$TARGET_SERIAL" ]; then
	COMMON_ARGS+=(--serial "$TARGET_SERIAL")
fi
if [ -n "$DEVICE_NAME" ]; then
	COMMON_ARGS+=(--device-name "$DEVICE_NAME")
fi

mkdir -p "$OUTPUT_DIR"
SUMMARY_FILE="$OUTPUT_DIR/summary.tsv"
printf 'step\tstatus\tdetails\n' >"$SUMMARY_FILE"

record_pass() {
	printf '%s\tpass\t%s\n' "$1" "${2:-ok}" >>"$SUMMARY_FILE"
}

record_fail() {
	printf '%s\tfail\t%s\n' "$1" "${2:-failed}" >>"$SUMMARY_FILE"
}

run_debug_command() {
	./scripts/android-debug-command.sh "${COMMON_ARGS[@]}" "$@"
}

run_step() {
	local name="$1"
	shift
	local output_file="$OUTPUT_DIR/${name// /-}.txt"

	if "$@" >"$output_file" 2>&1; then
		record_pass "$name" "$output_file"
	else
		record_fail "$name" "$output_file"
		echo "Regression step failed: $name" >&2
		echo "Output: $output_file" >&2
		exit 1
	fi
}

load_with_retry() {
	local output_file="$1"
	for _attempt in 1 2 3 4 5; do
		if run_debug_command load >"$output_file" 2>&1; then
			return 0
		fi
		if ! rg -q "Probe already in progress" "$output_file"; then
			return 1
		fi
		sleep 3
	done
	return 1
}

snapshot_value() {
	local key="$1"
	local snapshot_file="$2"
	awk -F= -v key="$key" '$1 == key { print $2; exit }' "$snapshot_file"
}

verify_snapshot_value() {
	local key="$1"
	local expected="$2"
	local snapshot_file="$3"
	local actual
	actual="$(snapshot_value "$key" "$snapshot_file")"
	if [[ "$actual" != "$expected" ]]; then
		record_fail "restore-verify-$key" "expected=$expected actual=$actual"
		return 1
	fi
	record_pass "restore-verify-$key" "value=$actual"
}

future_compact_minutes() {
	local minutes="$1"
	node -e '
const minutes = Number(process.argv[1]);
const d = new Date(Date.now() + minutes * 60 * 1000);
const pad = (value) => String(value).padStart(2, "0");
process.stdout.write(
  pad(d.getFullYear() % 100) +
  pad(d.getMonth() + 1) +
  pad(d.getDate()) +
  pad(d.getHours()) +
  pad(d.getMinutes()) +
  "00"
);
' "$minutes"
}

compact_minutes_before() {
	local compact_time="$1"
	local minutes="$2"
	node -e '
const value = process.argv[1];
const minutes = Number(process.argv[2]);
if (!/^\d{12}$/.test(value) || !Number.isFinite(minutes)) process.exit(1);
const d = new Date(
  2000 + Number(value.slice(0, 2)),
  Number(value.slice(2, 4)) - 1,
  Number(value.slice(4, 6)),
  Number(value.slice(6, 8)),
  Number(value.slice(8, 10)),
  Number(value.slice(10, 12))
);
d.setMinutes(d.getMinutes() - minutes);
const pad = (part) => String(part).padStart(2, "0");
process.stdout.write(
  pad(d.getFullYear() % 100) +
  pad(d.getMonth() + 1) +
  pad(d.getDate()) +
  pad(d.getHours()) +
  pad(d.getMinutes()) +
  pad(d.getSeconds())
);
' "$compact_time" "$minutes"
}

current_compact_time() {
	node -e '
const d = new Date();
const pad = (value) => String(value).padStart(2, "0");
process.stdout.write(
  pad(d.getFullYear() % 100) +
  pad(d.getMonth() + 1) +
  pad(d.getDate()) +
  pad(d.getHours()) +
  pad(d.getMinutes()) +
  pad(d.getSeconds())
);
'
}

RESTORE_ARMED=false
RESTORE_RUNNING=false

run_restore_command() {
	local name="$1"
	shift
	local output_file="$OUTPUT_DIR/${name// /-}.txt"
	if run_debug_command "$@" >"$output_file" 2>&1; then
		record_pass "$name" "$output_file"
	else
		record_fail "$name" "$output_file"
		return 1
	fi
}

restore_original_settings() {
	local restore_failed=0
	local restore_time
	local schedule_restore_time
	local restored_snapshot="$OUTPUT_DIR/restore-get-snapshot.txt"
	local restored_event="$OUTPUT_DIR/restore-query-event.txt"

	restore_time="$(current_compact_time)"
	run_restore_command "restore-load" load || restore_failed=1
	run_restore_command "restore-station-id" set-station-id "$ORIGINAL_STATION_ID" || restore_failed=1
	run_restore_command "restore-id-speed" set-id-speed "$ORIGINAL_ID_SPEED" || restore_failed=1
	run_restore_command "restore-pattern-speed" set-pattern-speed "$ORIGINAL_PATTERN_SPEED" || restore_failed=1
	run_restore_command "restore-event-type" set-event-type "$ORIGINAL_EVENT_TYPE" || restore_failed=1
	run_restore_command "restore-fox-role" set-fox-role "$ORIGINAL_FOX_ROLE" || restore_failed=1
	if [[ "$ORIGINAL_START_TIME" < "$restore_time" ]]; then
		# The individual CLK S command rejects past starts. Reconstruct the first
		# day before restoring time, including when a later day is still running.
		schedule_restore_time="$(compact_minutes_before "$ORIGINAL_START_TIME" 10)"
		run_restore_command "restore-clock-before-expired-schedule" set-current-time "$schedule_restore_time" || restore_failed=1
		run_restore_command "restore-start-time" set-start-time "$ORIGINAL_START_TIME" || restore_failed=1
		run_restore_command "restore-finish-time" set-finish-time "$ORIGINAL_FINISH_TIME" || restore_failed=1
		run_restore_command "restore-days-to-run" set-days-to-run "$ORIGINAL_DAYS_TO_RUN" || restore_failed=1
		run_restore_command "restore-current-time" set-current-time system || restore_failed=1
	else
		run_restore_command "restore-time-sequence" set-time-sequence \
			system "$ORIGINAL_START_TIME" "$ORIGINAL_FINISH_TIME" "$ORIGINAL_DAYS_TO_RUN" || restore_failed=1
	fi
	run_restore_command "restore-get-snapshot" get-snapshot || restore_failed=1

	if [[ -f "$restored_snapshot" ]]; then
		verify_snapshot_value stationId "$ORIGINAL_STATION_ID" "$restored_snapshot" || restore_failed=1
		verify_snapshot_value eventType "$ORIGINAL_EVENT_TYPE" "$restored_snapshot" || restore_failed=1
		verify_snapshot_value foxRole "$ORIGINAL_FOX_ROLE" "$restored_snapshot" || restore_failed=1
		verify_snapshot_value idCodeSpeedWpm "$ORIGINAL_ID_SPEED" "$restored_snapshot" || restore_failed=1
		verify_snapshot_value patternCodeSpeedWpm "$ORIGINAL_PATTERN_SPEED" "$restored_snapshot" || restore_failed=1
		verify_snapshot_value startTime "$ORIGINAL_START_TIME" "$restored_snapshot" || restore_failed=1
		verify_snapshot_value finishTime "$ORIGINAL_FINISH_TIME" "$restored_snapshot" || restore_failed=1
		verify_snapshot_value daysToRun "$ORIGINAL_DAYS_TO_RUN" "$restored_snapshot" || restore_failed=1
	fi

	# Never re-arm the temporary test schedule after a failed restore.
	if [[ "$restore_failed" -eq 0 && "$ORIGINAL_EVENT_ENABLED" == "true" ]]; then
		# GO 1 starts a manual event aligned to the hour. GO 2 re-arms the
		# configured schedule, preserving the slot and the original finish.
		run_restore_command "restore-event-state" raw-command "$ORIGINAL_START_COMMAND" || restore_failed=1
	else
		run_restore_command "restore-event-state" raw-command "GO 0" || restore_failed=1
	fi
	run_restore_command "restore-query-event" raw-command "EVT" || restore_failed=1
	run_restore_command "restore-query-clock" raw-command "CLK" || restore_failed=1
	run_restore_command "restore-query-station-id" raw-command "ID" || restore_failed=1
	run_restore_command "restore-query-fox-role" raw-command "FOX" || restore_failed=1
	run_restore_command "restore-query-id-speed" raw-command "SPD I" || restore_failed=1
	run_restore_command "restore-query-pattern-speed" raw-command "SPD P" || restore_failed=1

	if [[ "$ORIGINAL_EVENT_ENABLED" == "true" ]]; then
		if ! rg -qi "enabled=1|User launched|Time remaining|Running forever|On the air|Starts in|In progress" "$restored_event"; then
			record_fail "restore-verify-event-state" "running event not confirmed"
			restore_failed=1
		else
			record_pass "restore-verify-event-state" "running event confirmed"
		fi
	elif ! rg -q "enabled=0|Not scheduled|Stopped|will not run|Event start disabled" "$restored_event"; then
		record_fail "restore-verify-event-state" "stopped event not confirmed"
		restore_failed=1
	else
		record_pass "restore-verify-event-state" "stopped event confirmed"
	fi

	return "$restore_failed"
}

restore_on_exit() {
	local regression_status=$?
	trap - EXIT
	if [[ "$RESTORE_ARMED" == "true" && "$RESTORE_RUNNING" == "false" ]]; then
		RESTORE_RUNNING=true
		if ! restore_original_settings; then
			regression_status=1
		fi
	fi
	exit "$regression_status"
}

run_clone_step() {
	local output_file="$OUTPUT_DIR/normal-clone.txt"
	if run_debug_command clone-wait >"$output_file" 2>&1; then
		record_pass "normal-clone" "$output_file"
	elif rg -q "same unit that supplied the clone template" "$output_file"; then
		record_pass "normal-clone" "self-clone protection confirmed in $output_file"
	else
		record_fail "normal-clone" "$output_file"
		echo "Regression step failed: normal-clone" >&2
		echo "Output: $output_file" >&2
		exit 1
	fi
}

adb "${ADB_ARGS[@]}" shell am force-stop "$APP_ID" >/dev/null || true
adb "${ADB_ARGS[@]}" shell "run-as $APP_ID rm -f shared_prefs/serialslinger_android_ui.xml" >/dev/null 2>&1 || true
adb "${ADB_ARGS[@]}" shell am start -n "$APP_ID/$MAIN_ACTIVITY" >/dev/null
sleep 8
# A clock or USB permission prompt can occupy the same screen position as the
# event notice. Never tap a fixed coordinate to dismiss a startup dialog.
echo "Choose Keep running if prompted. Review any clock power prompts on the tablet, including during restore."
sleep 8

# The ADB load path can send GO 0. Capture the interactive startup read before
# that first load so a running event cannot be mistaken for a stopped one.
for _attempt in {1..30}; do
	if run_debug_command get-snapshot >"$OUTPUT_DIR/startup.txt" 2>&1 &&
		grep -Eq '^eventEnabled=(true|false)$' "$OUTPUT_DIR/startup.txt"; then
		break
	fi
	sleep 1
done
ORIGINAL_EVENT_ENABLED="$(snapshot_value eventEnabled "$OUTPUT_DIR/startup.txt")"
if [[ "$ORIGINAL_EVENT_ENABLED" != true && "$ORIGINAL_EVENT_ENABLED" != false ]]; then
	echo "No confirmed startup event state. Check USB access and choose Keep running before retrying." >&2
	exit 1
fi
ORIGINAL_START_COMMAND="GO 2"
if [[ "$ORIGINAL_EVENT_ENABLED" == true ]]; then
	run_step "startup-event" run_debug_command raw-command "EVT"
	if rg -qi 'User launched|Running forever' "$OUTPUT_DIR/startup-event.txt"; then
		ORIGINAL_START_COMMAND="GO 1"
	fi
fi
run_step "normal-clear-log" run_debug_command clear-log
run_step "normal-get-state" run_debug_command get-state
run_step "normal-get-snapshot" run_debug_command get-snapshot

SNAPSHOT_FILE="$OUTPUT_DIR/normal-get-snapshot.txt"
ORIGINAL_STATION_ID="$(snapshot_value stationId "$SNAPSHOT_FILE")"
ORIGINAL_ID_SPEED="$(snapshot_value idCodeSpeedWpm "$SNAPSHOT_FILE")"
ORIGINAL_PATTERN_SPEED="$(snapshot_value patternCodeSpeedWpm "$SNAPSHOT_FILE")"
ORIGINAL_EVENT_TYPE="$(snapshot_value eventType "$SNAPSHOT_FILE")"
ORIGINAL_FOX_ROLE="$(snapshot_value foxRole "$SNAPSHOT_FILE")"
ORIGINAL_START_TIME="$(snapshot_value startTime "$SNAPSHOT_FILE")"
ORIGINAL_FINISH_TIME="$(snapshot_value finishTime "$SNAPSHOT_FILE")"
ORIGINAL_DAYS_TO_RUN="$(snapshot_value daysToRun "$SNAPSHOT_FILE")"

for required_key in \
	ORIGINAL_STATION_ID ORIGINAL_ID_SPEED ORIGINAL_PATTERN_SPEED ORIGINAL_EVENT_TYPE \
	ORIGINAL_FOX_ROLE ORIGINAL_START_TIME ORIGINAL_FINISH_TIME ORIGINAL_DAYS_TO_RUN \
	ORIGINAL_EVENT_ENABLED; do
	if [[ -z "${!required_key}" || "${!required_key}" == "<unknown>" ]]; then
		echo "Could not read $required_key from $SNAPSHOT_FILE." >&2
		exit 1
	fi
done

RESTORE_ARMED=true
trap restore_on_exit EXIT
run_step "normal-load" load_with_retry "$OUTPUT_DIR/normal-load.txt"

REGRESSION_STATION_ID="REGTST1"
if [ "$ORIGINAL_STATION_ID" = "$REGRESSION_STATION_ID" ]; then
	REGRESSION_STATION_ID="REGTST2"
fi

REGRESSION_ID_SPEED=18
if [ "$ORIGINAL_ID_SPEED" = "18" ]; then
	REGRESSION_ID_SPEED=17
fi

REGRESSION_PATTERN_SPEED=9
if [ "$ORIGINAL_PATTERN_SPEED" = "9" ]; then
	REGRESSION_PATTERN_SPEED=8
fi

run_step "normal-set-station-id" run_debug_command set-station-id "$REGRESSION_STATION_ID"
run_step "normal-restore-station-id" run_debug_command set-station-id "$ORIGINAL_STATION_ID"
run_step "normal-set-id-speed" run_debug_command set-id-speed "$REGRESSION_ID_SPEED"
run_step "normal-restore-id-speed" run_debug_command set-id-speed "$ORIGINAL_ID_SPEED"
run_step "normal-set-pattern-speed" run_debug_command set-pattern-speed "$REGRESSION_PATTERN_SPEED"
run_step "normal-restore-pattern-speed" run_debug_command set-pattern-speed "$ORIGINAL_PATTERN_SPEED"
run_step "normal-set-event-type" run_debug_command set-event-type CLASSIC
run_step "normal-set-fox-role" run_debug_command set-fox-role BEACON

CURRENT_TIME="$(current_compact_time)"
run_step "normal-set-current-time" run_debug_command set-current-time "$CURRENT_TIME"
NON_BOUNDARY_START="$(future_compact_minutes 30)"
run_step "normal-set-non-boundary-start" run_debug_command set-start-time "$NON_BOUNDARY_START"
run_step "normal-set-days-to-run" run_debug_command set-days-to-run 1
run_step "normal-load-after-schedule" load_with_retry "$OUTPUT_DIR/normal-load-after-schedule.txt"

run_step "normal-raw-go-1" run_debug_command raw-command "GO 1"
run_step "normal-raw-go-0" run_debug_command raw-command "GO 0"
run_step "normal-raw-clk-t" run_debug_command raw-command "CLK T"

run_step "normal-log-export" run_debug_command get-log
run_clone_step
run_step "normal-final-load" load_with_retry "$OUTPUT_DIR/normal-final-load.txt"

RESTORE_RUNNING=true
if ! restore_original_settings; then
	echo "Regression completed, but restoring the original SignalSlinger settings failed." >&2
	echo "Summary: $SUMMARY_FILE" >&2
	exit 1
fi
RESTORE_RUNNING=false
RESTORE_ARMED=false
trap - EXIT

if rg -q "statusIsError=true|failed verification|did not provide timely replies|No reply received|Exception|FATAL" "$OUTPUT_DIR"; then
	record_fail "scan-output" "failure text found under $OUTPUT_DIR"
	echo "Regression output contains failure text. Summary: $SUMMARY_FILE" >&2
	exit 1
fi

record_pass "scan-output" "no failure text found"
echo "Android regression complete."
echo "Summary: $SUMMARY_FILE"
