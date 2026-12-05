#!/bin/sh
#
# Gradle startup script for POSIX shells (Android Studio & CLI)
# If gradle/wrapper/gradle-wrapper.jar is absent, Android Studio automatically
# downloads Gradle 8.9 from gradle/wrapper/gradle-wrapper.properties, or run:
#   gradle wrapper --gradle-version 8.9
#
set -eu

APP_HOME="$(cd "$(dirname "$0")" && pwd -P)"
CLASSPATH="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"

if [ ! -f "$CLASSPATH" ]; then
    if command -v gradle >/dev/null 2>&1; then
        exec gradle "$@"
    else
        echo "gradle-wrapper.jar not found. Open this project in Android Studio (which syncs Gradle 8.9 automatically) or run 'gradle wrapper --gradle-version 8.9'." >&2
        exit 1
    fi
fi

JAVACMD="${JAVA_HOME:+$JAVA_HOME/bin/}java"
exec "$JAVACMD" -Xmx64m -Xms64m "-Dorg.gradle.appname=gradlew" -classpath "$CLASSPATH" org.gradle.wrapper.GradleWrapperMain "$@"
