#!/bin/bash
APP_HOME="$(cd "$(dirname "$0")/gradle-8.10.2" && pwd)"
CLASSPATH="$APP_HOME/lib/gradle-gradle-cli-main-8.10.2.jar"
exec java -Xmx2G -classpath "$CLASSPATH" org.gradle.launcher.GradleMain "$@"
