#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
./mvnw -Paws clean test dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/lambda/lib
cp -R target/classes/. target/lambda/
