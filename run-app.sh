#!/usr/bin/env bash
set -euo pipefail

VARIANT="${1:-}"
PACKAGE_NAME="com.riddhiramansarkar.systemresources.com"

resolve_adb() {
    if command -v adb >/dev/null 2>&1; then
        command -v adb
        return 0
    fi

    local candidates=()
    [[ -n "${ANDROID_HOME:-}" ]] && candidates+=("${ANDROID_HOME}/platform-tools/adb")
    [[ -n "${ANDROID_SDK_ROOT:-}" ]] && candidates+=("${ANDROID_SDK_ROOT}/platform-tools/adb")
    [[ -n "${HOME:-}" ]] && candidates+=("${HOME}/Android/Sdk/platform-tools/adb")
    [[ -n "${LOCALAPPDATA:-}" ]] && candidates+=("${LOCALAPPDATA}/Android/Sdk/platform-tools/adb.exe")

    if [[ -f "local.properties" ]]; then
        local sdk_line
        sdk_line=$(grep -E '^sdk\.dir\s*=' local.properties | head -n 1 || true)
        if [[ -n "$sdk_line" ]]; then
            local sdk_dir="${sdk_line#*=}"
            sdk_dir="${sdk_dir#"${sdk_dir%%[![:space:]]*}"}"
            sdk_dir="${sdk_dir%"${sdk_dir##*[![:space:]]}"}"
            sdk_dir="${sdk_dir//\\\\/\\}"
            sdk_dir="${sdk_dir//\\:/:}"
            candidates+=("${sdk_dir}/platform-tools/adb")
            candidates+=("${sdk_dir}/platform-tools/adb.exe")
        fi
    fi

    for path in "${candidates[@]}"; do
        if [[ -x "$path" || -f "$path" ]]; then
            echo "$path"
            return 0
        fi
    done
    return 1
}

ADB_EXE=$(resolve_adb || true)
if [[ -z "$ADB_EXE" ]]; then
    echo "Error: Could not find 'adb'. Add Android SDK platform-tools to PATH or set ANDROID_HOME." >&2
    exit 1
fi

# 1. Select build variant
if [[ -z "$VARIANT" ]]; then
    echo "Select build variant:"
    echo "  1) debug"
    echo "  2) release"
    read -rp "Enter choice [1/2] (default: 1): " choice
    if [[ "$choice" == "2" || "${choice,,}" == "release" ]]; then
        VARIANT="release"
    else
        VARIANT="debug"
    fi
elif [[ "$VARIANT" != "debug" && "$VARIANT" != "release" ]]; then
    echo "Error: Invalid variant '$VARIANT'. Must be 'debug' or 'release'." >&2
    exit 1
fi

# 2. Discover connected ADB devices
mapfile -t DEVICES < <("$ADB_EXE" devices | awk 'NR>1 && $2=="device" {print $1}')

if [[ ${#DEVICES[@]} -eq 0 ]]; then
    echo "Error: No connected ADB devices found. Connect a device or start an emulator." >&2
    exit 1
fi

if [[ ${#DEVICES[@]} -eq 1 ]]; then
    SELECTED_DEVICE="${DEVICES[0]}"
    echo "Using default ADB device: $SELECTED_DEVICE"
else
    echo "Select ADB device:"
    for i in "${!DEVICES[@]}"; do
        echo "  $((i + 1))) ${DEVICES[$i]}"
    done
    read -rp "Enter device number [1-${#DEVICES[@]}]: " dev_choice
    if ! [[ "$dev_choice" =~ ^[0-9]+$ ]] || (( dev_choice < 1 || dev_choice > ${#DEVICES[@]} )); then
        echo "Error: Invalid device selection." >&2
        exit 1
    fi
    SELECTED_DEVICE="${DEVICES[$((dev_choice - 1))]}"
fi

# 3. Build and install selected variant
if [[ "$VARIANT" == "release" ]]; then
    echo ""
    echo "Running './gradlew assembleRelease'..."
    ./gradlew assembleRelease
    APK_FILE=$(find app/build/outputs/apk/release -maxdepth 1 -name "*.apk" | head -n 1)
    if [[ -z "$APK_FILE" ]]; then
        echo "Error: No release APK found in app/build/outputs/apk/release." >&2
        exit 1
    fi
    echo "Installing $(basename "$APK_FILE") on '$SELECTED_DEVICE'..."
    "$ADB_EXE" -s "$SELECTED_DEVICE" install -r "$APK_FILE"
else
    echo ""
    echo "Running './gradlew installDebug' for device '$SELECTED_DEVICE'..."
    ANDROID_SERIAL="$SELECTED_DEVICE" ./gradlew installDebug
fi

# 4. Grant DUMP permission via ADB (for SurfaceFlinger/gfxinfo stats)
echo ""
echo "Granting DUMP permission via ADB..."
"$ADB_EXE" -s "$SELECTED_DEVICE" shell pm grant "$PACKAGE_NAME" android.permission.DUMP 2>/dev/null || true

# 5. Launch app
echo ""
echo "Launching $PACKAGE_NAME on $SELECTED_DEVICE..."
"$ADB_EXE" -s "$SELECTED_DEVICE" shell monkey -p "$PACKAGE_NAME" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1

# 5. Clear old logs and stream Warnings & Errors (*:W)
echo ""
echo "Streaming Warnings & Errors (*:W) from '$SELECTED_DEVICE' (Ctrl+C to stop)..."
echo ""
"$ADB_EXE" -s "$SELECTED_DEVICE" logcat -c
"$ADB_EXE" -s "$SELECTED_DEVICE" logcat "*:W"
