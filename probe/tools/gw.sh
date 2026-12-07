#!/bin/sh
# Run the Gradle wrapper with JDK 17 (JAVA_HOME, else the portable JDK on this PC).
JAVA_HOME=${PROBE_JAVA_HOME:?set PROBE_JAVA_HOME to a JDK 17}
export JAVA_HOME; PATH="$JAVA_HOME/bin:$PATH"; export PATH
cd "$(dirname "$0")/.." && exec ./gradlew --console=plain "$@"
