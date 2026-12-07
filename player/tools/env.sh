# Build settings for the tools in this folder (sourced, not run). Values come from the environment, or from
# local.env next to this file (not in the repository; start from local.env.example):
#   PARKPLAYS_JDK  a JDK 17 (else JAVA_HOME, when that is a JDK 17)
#   ANDROID_HOME   the Android SDK, with build-tools 36.0.0
#   HMGAPI_SDK     the unpacked HMG-API mod SDK 1.1.0 (holds lib/hmgapi-client.jar)
ENV_DIR=$(cd "$(dirname "$0")" && pwd)
[ -f "$ENV_DIR/local.env" ] && . "$ENV_DIR/local.env"

# need VAR: stop with a message when VAR is empty
need() {
    eval "_v=\${$1:-}"
    [ -n "$_v" ] || { echo "$(basename "$0"): set $1 (see tools/local.env.example)" >&2; exit 1; }
}

# use_jdk: JAVA_HOME = a JDK 17, first on PATH
use_jdk() {
    JAVA_HOME=${PARKPLAYS_JDK:-${JAVA_HOME:-}}
    [ -n "$JAVA_HOME" ] || { echo "$(basename "$0"): set PARKPLAYS_JDK to a JDK 17 (see tools/local.env.example)" >&2; exit 1; }
    "$JAVA_HOME/bin/java" -version 2>&1 | grep -q 'version "17' ||
        { echo "$(basename "$0"): $JAVA_HOME is not a JDK 17 (set PARKPLAYS_JDK)" >&2; exit 1; }
    export JAVA_HOME
    PATH="$JAVA_HOME/bin:$PATH"; export PATH
}
