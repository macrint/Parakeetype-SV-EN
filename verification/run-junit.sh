#!/usr/bin/env bash
# Run from the project root after compileDebugUnitTestKotlin.
# All classpath inputs must already be on disk. No network or Gradle invocation.
set -euo pipefail
export BILINGUAL_TEST_ROOT="${BILINGUAL_TEST_ROOT:-$PWD}"
cache="${GRADLE_USER_HOME:-$HOME/.gradle}/caches/modules-2/files-2.1"
scratch=$(mktemp -d)
trap 'rm -rf -- "$scratch"' EXIT
javac -d "$scratch" verification/Debug.java verification/Log.java
cp="$scratch:app/build/intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes:app/build/intermediates/built_in_kotlinc/debugUnitTest/compileDebugUnitTestKotlin/classes"
for jar in onnxruntime-1.32.0.jar kotlin-stdlib-2.4.21.jar kotlinx-coroutines-core-jvm-1.11.0.jar junit-4.13.2.jar hamcrest-core-1.3.jar
do
  file=$(find "$cache" -name "$jar" -print -quit)
  if [[ -z "$file" ]]; then echo "Missing cached dependency $jar" >&2; exit 1; fi
  cp="$cp:$file"
done
cp="$cp:${ANDROID_HOME:?}/platforms/android-37.1/android.jar"
javac -cp "$cp" -d "$scratch" verification/OfflineTests.java
python3 verification/no-network.py java -Xmx1g -cp "$cp" OfflineTests
