#!/usr/bin/env bash
# Builds libbatared.so for all four Android ABIs with NDK clang directly.
# Usage: bash tools/build-native.sh   (override ANDROID_NDK_HOME if needed)
set -euo pipefail
here="$(cd "$(dirname "$0")/.." && pwd)"
ndk="${ANDROID_NDK_HOME:-D:/BataredAndroid/android-sdk/ndk/28.2.13676358}"
bin="$ndk/toolchains/llvm/prebuilt/windows-x86_64/bin"
src="$here/app/src/main/cpp/vault.c"
for pair in \
  "arm64-v8a:aarch64-linux-android24-clang.cmd" \
  "armeabi-v7a:armv7a-linux-androideabi24-clang.cmd" \
  "x86:i686-linux-android24-clang.cmd" \
  "x86_64:x86_64-linux-android24-clang.cmd"; do
  abi="${pair%%:*}"
  cc="${pair#*:}"
  mkdir -p "$here/app/src/main/jniLibs/$abi"
  "$bin/$cc" -shared -fPIC -O2 -fvisibility=hidden -ffunction-sections -fdata-sections \
    -Wl,--gc-sections -Wl,-s -Wl,-z,max-page-size=16384 \
    -o "$here/app/src/main/jniLibs/$abi/libbatared.so" "$src"
done
echo "built libbatared.so for arm64-v8a, armeabi-v7a, x86, x86_64"
