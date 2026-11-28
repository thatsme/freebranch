#!/bin/sh
# Smoke test of the macOS disk image built by tools/build-macos.sh.
#
#   tools/smoke-macos.sh [path/to/FreeBranch-<version>-macos-<arch>.dmg]
#
# Mounts the disk image, copies FreeBranch.app out of it, and starts it with
# a throw-away home folder. Checks that:
#   - the app bundle is complete and its signature verifies,
#   - the main window appears,
#   - the macOS integration (MacChanges) is active,
#   - a map passed at launch is opened (Finder "open" during startup),
#   - a map opened while running is loaded (Finder "open" while running),
#   - the application menu's Quit ends the program,
#   - a second start restores the session and opens a map from the Finder
#     at the same time (the map is shown once, not loaded twice),
#   - the logs contain no SEVERE entries.
# Needs a logged-in GUI session (a desktop Mac or a GitHub macOS runner).
set -eu
cd "$(dirname "$0")/.."

DMG=${1:-$(ls -t bin/package/FreeBranch-*-macos-*.dmg 2>/dev/null | head -n 1)}
[ -n "$DMG" ] && [ -f "$DMG" ] || { echo "No disk image found; run tools/build-macos.sh first." >&2; exit 1; }
BUNDLE_ID=freebranch.main.FreeBranch
TIMEOUT=${SMOKE_TIMEOUT:-90}

WORK=$(mktemp -d "${TMPDIR:-/tmp}/freebranch-smoke.XXXXXX")
# real path: processes are listed under /private/var, not /var
WORK=$(cd "$WORK" && pwd -P)
MNT="$WORK/mnt"
FMHOME="$WORK/home"
LOG="$FMHOME/.freebranch/log.0"
mkdir -p "$MNT" "$FMHOME/.freebranch"

PID=
cleanup() {
	[ -n "$PID" ] && kill "$PID" 2>/dev/null || true
	pkill -f "$WORK/FreeBranch.app/" 2>/dev/null || true
	hdiutil detach -quiet "$MNT" 2>/dev/null || true
	if [ "${SMOKE_KEEP:-}" = "" ]; then rm -rf "$WORK"; else echo "Kept $WORK"; fi
}
trap cleanup EXIT

fail() {
	echo "FAIL: $1" >&2
	if [ -f "$LOG" ]; then
		echo "---- last lines of $LOG ----" >&2
		tail -n 60 "$LOG" >&2
	fi
	[ -n "${SMOKE_ARTIFACTS:-}" ] && mkdir -p "$SMOKE_ARTIFACTS" && cp -R "$FMHOME/.freebranch" "$SMOKE_ARTIFACTS/" 2>/dev/null || true
	exit 1
}
ok() { echo "ok:   $1"; }

# wait_for <description> <shell condition>
wait_for() {
	i=0
	while ! eval "$2"; do
		i=$((i + 1))
		[ "$i" -ge "$TIMEOUT" ] && fail "timed out after ${TIMEOUT}s waiting for $1"
		sleep 1
	done
	ok "$1"
}

log_has() { [ -f "$LOG" ] && grep -qF "$1" "$LOG"; }

# Number of on-screen windows of process $1 at least 400x300 pixels.
# Uses the CoreGraphics window list, which needs no accessibility or
# screen recording permission.
main_windows() {
	osascript -l JavaScript - "$1" <<'EOF'
ObjC.import("CoreGraphics");
function run(argv) {
	const pid = parseInt(argv[0]);
	const list = ObjC.castRefToObject($.CGWindowListCopyWindowInfo($.kCGWindowListOptionOnScreenOnly, 0));
	let n = 0;
	for (let i = 0; i < list.count; i++) {
		const w = list.objectAtIndex(i);
		if (w.objectForKey("kCGWindowOwnerPID").intValue !== pid) continue;
		const b = w.objectForKey("kCGWindowBounds");
		if (ObjC.unwrap(b.objectForKey("Width")) >= 400 && ObjC.unwrap(b.objectForKey("Height")) >= 300) n++;
	}
	return String(n);
}
EOF
}

# Quit is sent to FreeBranch's bundle ID: another running FreeBranch would
# get it (and the test instance would not quit).
if pgrep -f "FreeBranch.app/Contents/MacOS/FreeBranch" >/dev/null; then
	echo "Another FreeBranch is running; quit it before the smoke test." >&2
	exit 1
fi

echo "Disk image: $DMG"
hdiutil attach -quiet -nobrowse -readonly -mountpoint "$MNT" "$DMG" || fail "cannot mount $DMG"
[ -d "$MNT/FreeBranch.app" ] || fail "FreeBranch.app missing in the disk image"
ditto "$MNT/FreeBranch.app" "$WORK/FreeBranch.app"
hdiutil detach -quiet "$MNT"
ok "disk image contains FreeBranch.app"

APP="$WORK/FreeBranch.app"
EXE="$APP/Contents/MacOS/FreeBranch"
[ -x "$EXE" ] || fail "launcher $EXE missing"
[ -x "$APP/Contents/runtime/Contents/Home/bin/java" ] || fail "bundled Java runtime missing"
[ -f "$APP/Contents/app/lib/freebranch.jar" ] || fail "freebranch.jar missing"
grep -q '/plugins/\|/browser/' "$APP/Contents/app/FreeBranch.cfg" && fail "FreeBranch.cfg still puts plugins/ or browser/ on the class path"
codesign --verify --deep "$APP" 2>&1 || fail "code signature of FreeBranch.app does not verify"
ok "app bundle complete ($(lipo -archs "$EXE"))"

cat > "$WORK/smoke-a.mm" <<'EOF'
<map version="1.0.1"><node TEXT="Smoke A"><node TEXT="opened at launch"/></node></map>
EOF
cat > "$WORK/smoke-b.mm" <<'EOF'
<map version="1.0.1"><node TEXT="Smoke B"><node TEXT="opened while running"/></node></map>
EOF

# The launcher is started through Launch Services, as the Finder does; the
# JVM picks up the throw-away home folder from JAVA_TOOL_OPTIONS.
open -n --env "JAVA_TOOL_OPTIONS=-Duser.home=$FMHOME" -a "$APP" "$WORK/smoke-a.mm" || fail "open -a FreeBranch.app failed"
wait_for "FreeBranch process started" 'PID=$(pgrep -f "$EXE" | head -n 1); [ -n "$PID" ]'
wait_for "macOS integration active" 'log_has "Performed Mac Changes."'
wait_for "map passed at launch opened" 'log_has "smoke-a.mm"'
wait_for "main window on screen" '[ "$(main_windows "$PID")" -ge 1 ]'

# Opening a second map with the running app goes through the open-file handler.
open -a "$APP" "$WORK/smoke-b.mm" || fail "opening smoke-b.mm failed"
wait_for "map opened while running loaded" 'log_has "Opening $WORK/smoke-b.mm"'
sleep 2
kill -0 "$PID" 2>/dev/null || fail "FreeBranch exited unexpectedly"

# Quit from the application menu (the same Apple Event as Cmd+Q). The quit
# handler hands over to FreeBranch's own quit, so AppleScript reports the
# system quit as cancelled; that is expected.
osascript -e 'with timeout of 20 seconds' -e "tell application id \"$BUNDLE_ID\" to quit" -e 'end timeout' >/dev/null 2>&1 || true
wait_for "FreeBranch quit" '! kill -0 "$PID" 2>/dev/null'
PID=

grep -q '^SEVERE' "$LOG" && fail "log of the first start contains SEVERE entries"
ok "no SEVERE log entries"

# Second start: the maps of the last session are restored while the Finder
# opens smoke-a.mm, one of them.
mv "$LOG" "$LOG.first"
open -n --env "JAVA_TOOL_OPTIONS=-Duser.home=$FMHOME" -a "$APP" "$WORK/smoke-a.mm" || fail "second start failed"
wait_for "second start" 'PID=$(pgrep -f "$EXE" | head -n 1); [ -n "$PID" ]'
wait_for "map from the Finder handled after startup" 'log_has "Showing $WORK/smoke-a.mm" || log_has "Opening $WORK/smoke-a.mm"'
wait_for "main window on screen again" '[ "$(main_windows "$PID")" -ge 1 ]'
[ "$(grep -c "Loading file.*smoke-a.mm" "$LOG")" -le 1 ] || fail "smoke-a.mm loaded twice"
ok "smoke-a.mm loaded once"
osascript -e 'with timeout of 20 seconds' -e "tell application id \"$BUNDLE_ID\" to quit" -e 'end timeout' >/dev/null 2>&1 || true
wait_for "FreeBranch quit again" '! kill -0 "$PID" 2>/dev/null'
PID=
grep -q '^SEVERE' "$LOG" && fail "log of the second start contains SEVERE entries"
ok "no SEVERE log entries in the second start"
echo "Smoke test passed."
