#!/usr/bin/env bash
# Локальная сборка SHARKO TECH // VPN: юнит-тесты и debug APK.
set -euo pipefail

root_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$root_dir"

usage() {
    echo "usage: $(basename "$0") [all|test|apk|clean]" >&2
    exit 2
}

case "${1:-all}" in
    all) tasks=(testDebugUnitTest assembleDebug) ;;
    test) tasks=(testDebugUnitTest) ;;
    apk) tasks=(assembleDebug) ;;
    clean) tasks=(clean testDebugUnitTest assembleDebug) ;;
    -h|--help|help) usage ;;
    *) usage ;;
esac

if [[ ! -f local.properties && -z "${ANDROID_HOME:-}" && -z "${ANDROID_SDK_ROOT:-}" ]]; then
    echo "Android SDK is not configured: set ANDROID_HOME or create local.properties with sdk.dir=" >&2
    exit 1
fi

echo "==> gradle ${tasks[*]}"
if [[ -x ./gradlew ]]; then GRADLE_BIN=./gradlew; else GRADLE_BIN=gradle; fi
"$GRADLE_BIN" --no-daemon "${tasks[@]}"

apk="app/build/outputs/apk/debug/app-debug.apk"
if [[ ! -f "$apk" ]]; then
    echo "debug APK was not produced at $apk" >&2
    exit 1
fi

echo
echo "==> APK"
echo "path   $root_dir/$apk"
echo "size   $(du -h "$apk" | cut -f1)"
if command -v sha256sum >/dev/null 2>&1; then
    echo "sha256 $(sha256sum "$apk" | cut -d' ' -f1)"
fi
