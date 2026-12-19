#!/bin/bash
set -e
export JAVA_HOME="F:\\New Folder"
SDK_ROOT="/f/my/idc.mian/android-sdk"
SDKM="$SDK_ROOT/cmdline-tools/latest/bin/sdkmanager.bat"
MIRROR="https://mirrors.cloud.tencent.com/AndroidSDK"

mkdir -p "$SDK_ROOT/cmdline-tools"

if [ ! -f "$SDKM" ]; then
  echo "== downloading cmdline-tools from Tencent mirror =="
  curl -L --retry 3 --connect-timeout 30 -o /tmp/cmdtools.zip \
    "$MIRROR/commandlinetools-win-11076708_latest.zip"
  rm -rf /tmp/cmdtools && mkdir -p /tmp/cmdtools
  unzip -q /tmp/cmdtools.zip -d /tmp/cmdtools
  rm -rf "$SDK_ROOT/cmdline-tools/latest"
  mv /tmp/cmdtools/cmdline-tools "$SDK_ROOT/cmdline-tools/latest"
fi

export SDK_TEST_BASE_URL="$MIRROR/"
echo "== accepting licenses =="
yes 2>/dev/null | "$SDKM" --sdk_root="F:\\my\\idc.mian\\android-sdk" --licenses > /tmp/sdk-licenses.log 2>&1 || true
tail -3 /tmp/sdk-licenses.log

echo "== installing packages =="
"$SDKM" --sdk_root="F:\\my\\idc.mian\\android-sdk" \
  "platform-tools" "platforms;android-35" "build-tools;35.0.0" 2>&1 | tail -15

echo "== verify =="
"$SDK_ROOT/platform-tools/adb.exe" --version || true
ls "$SDK_ROOT/platforms" "$SDK_ROOT/build-tools" 2>/dev/null
echo "SDK_INSTALL_DONE"