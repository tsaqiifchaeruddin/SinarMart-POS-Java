#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
exec java -jar pos-server/target/sinarmart-server.jar
