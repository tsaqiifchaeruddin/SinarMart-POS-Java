#!/usr/bin/env bash
# Mode demo tanpa MySQL: database server memakai SQLite di data/server.db.
set -euo pipefail
cd "$(dirname "$0")"
exec java -Dsinarmart.db.server.mode=sqlite -jar pos-server/target/sinarmart-server.jar
