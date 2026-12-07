#!/bin/sh
# Run the Gradle wrapper with JDK 17 and the HMG-API SDK (settings: tools/env.sh).
. "$(dirname "$0")/env.sh"
use_jdk
need HMGAPI_SDK; export HMGAPI_SDK
cd "$(dirname "$0")/.." && exec ./gradlew --console=plain "$@"
