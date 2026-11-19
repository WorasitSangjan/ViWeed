#!/usr/bin/env bash
# Runs every check of the app in one go (from anywhere):
#   android/scripts/check-all.sh           desktop checks: code style, Android lint, desktop tests,
#                                          reference-file tests, app build
#   android/scripts/check-all.sh --phone   the same, then the phone app tests on the connected phone
#                                          (model/video tests in ml/ are run separately, they need videos)
# Phone tests never uninstall the app (no connectedAndroidTest), keep the screen on while they run and
# clean up their own files (ViWeedTestRunner). Unlock the phone first.
# With an emulator also running, choose the device: ANDROID_SERIAL=emulator-5554 android/scripts/check-all.sh --phone
# (emulators viweed_api26/29/34; see docs/PROJECT_FOLLOW_UPS.md "Older-Android check" for their known limits).
set -euo pipefail

ANDROID_DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ANDROID_DIR"
if [[ -z "${JAVA_HOME:-}" && -d "/Applications/Android Studio.app/Contents/jbr/Contents/Home" ]]; then
  export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
fi

step() { printf '\n== %s\n' "$1"; }

step "Code style, Android lint, desktop tests, app build"
./gradlew --quiet ktlintCheck :app:lintDebug :app:testDebugUnitTest :app:assembleDebug

step "Reference-file tests"
node --test scripts/product-reference-catalog.test.mjs

if [[ "${1:-}" == "--phone" ]]; then
  ADB="${ADB:-$(command -v adb || echo "$HOME/Library/Android/sdk/platform-tools/adb")}"
  PKG=com.paperweed.weedscanner
  step "Phone app tests"
  if "$ADB" shell dumpsys window | grep -q 'isKeyguardShowing=true'; then
    echo "The phone is locked. Unlock it and run again." >&2
    exit 1
  fi
  ./gradlew --quiet :app:installDebug :app:installDebugAndroidTest
  "$ADB" shell svc power stayon usb
  # Layout tests expect portrait: hold it during the run (a phone lying flat may turn to landscape), then restore.
  AUTO_ROTATE="$("$ADB" shell settings get system accelerometer_rotation | tr -d '\r')"
  USER_ROTATION="$("$ADB" shell settings get system user_rotation | tr -d '\r')"
  "$ADB" shell settings put system accelerometer_rotation 0
  "$ADB" shell settings put system user_rotation 0
  trap '"$ADB" shell svc power stayon false; "$ADB" shell settings put system user_rotation "$USER_ROTATION"; "$ADB" shell settings put system accelerometer_rotation "$AUTO_ROTATE"' EXIT
  OUT="$("$ADB" shell am instrument -w -e package "$PKG" -e notPackage "$PKG.ml" "$PKG.test/$PKG.ViWeedTestRunner")"
  echo "$OUT" | grep -E '^(OK|Tests run|FAILURES)' || true
  echo "$OUT" | grep -q '^OK (' || { echo "$OUT" | grep -E '^[0-9]+\) ' >&2; exit 1; }
fi

step "All checks passed"
