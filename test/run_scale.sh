#!/usr/bin/env bash
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
APP="$HERE/../app"
WORK="${ROBO_WORK:-/tmp/robo}"
SDK="${ANDROID_HOME:-/tmp/sdk}"
export JAVA_HOME="${JAVA_HOME:-/tmp/jdk-17.0.21.1+2}"
export PATH="$JAVA_HOME/bin:$PATH"
SHOTS="${SHOTS_DIR:-/tmp/shots}"
mkdir -p "$WORK/classes" "$SHOTS"
cd "$WORK"
CP=$(ls jars/*.jar | tr '\n' ':')
javac -nowarn -encoding UTF-8 -source 8 -target 8 \
  -bootclasspath "$SDK/platforms/android-34/android.jar:$SDK/build-tools/34.0.0/core-lambda-stubs.jar" \
  -cp "$CP" -d classes \
  $(find "$APP/src/main/java" "$APP/build/gen" "$HERE/src" -name '*.java')
java -Xmx900m -cp "$HERE/config:classes:$SDK/platforms/android-34/android.jar:$CP" \
  -Dshots.dir="$SHOTS" ${JAVA_TOOL_OPTIONS:-} org.junit.runner.JUnitCore ${SHOT_CLASS:-shot.ScaleShots}
