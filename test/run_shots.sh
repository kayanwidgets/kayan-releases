#!/usr/bin/env bash
# Renders every screen to PNG using Robolectric on the JVM.
# Needs: JDK 17, the Android SDK (android.jar), network for the Maven jars on
# the first run, and a built app (app/build/base.apk). No emulator, no device.
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
APP="$HERE/../app"
WORK="${ROBO_WORK:-/tmp/robo}"
SDK="${ANDROID_HOME:-/tmp/sdk}"
export JAVA_HOME="${JAVA_HOME:-/tmp/jdk-17.0.21.1+2}"
export PATH="$JAVA_HOME/bin:$PATH"
SHOTS="${SHOTS_DIR:-/tmp/shots}"

mkdir -p "$WORK/jars" "$WORK/classes"
cd "$WORK"

if [ ! -f jars/robolectric-4.11.1.jar ]; then
  python3 "$HERE/resolve.py" \
    org.robolectric:robolectric:4.11.1 \
    org.robolectric:nativeruntime-dist-compat:1.0.5 \
    junit:junit:4.13.2 org.hamcrest:hamcrest-core:1.3 org.ow2.asm:asm-tree:9.6 >/dev/null
  G=https://dl.google.com/dl/android/maven2
  for p in androidx/test/monitor/1.6.1/monitor-1.6.1.aar \
           androidx/test/espresso/espresso-idling-resource/3.5.1/espresso-idling-resource-3.5.1.aar; do
    n=$(basename "$p"); curl -sL -o "jars/$n" "$G/$p"
    mkdir -p x && (cd x && unzip -o -q "../jars/$n" classes.jar) && mv x/classes.jar "jars/${n%.aar}-classes.jar" && rm -rf x
  done
  curl -sL -o jars/annotation-1.3.0.jar "$G/androidx/annotation/annotation/1.3.0/annotation-1.3.0.jar"
fi

CP=$(ls jars/*.jar | tr '\n' ':')
javac -nowarn -encoding UTF-8 -source 8 -target 8 \
  -bootclasspath "$SDK/platforms/android-34/android.jar:$SDK/build-tools/34.0.0/core-lambda-stubs.jar" \
  -cp "$CP" -d classes \
  $(find "$APP/src/main/java" "$APP/build/gen" "$HERE/src" -name '*.java')

java -Xmx900m -cp "$HERE/config:classes:$SDK/platforms/android-34/android.jar:$CP" \
  -Dshots.dir="$SHOTS" org.junit.runner.JUnitCore shot.Shots
echo "screens in $SHOTS"
