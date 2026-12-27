#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

modules=$(sed -n 's:.*<module>\(.*\)</module>.*:\1:p' pom.xml | tr -d '\r')
if [ -z "$modules" ]; then
  echo "no <module> found in pom.xml" >&2
  exit 2
fi

dockerfiles=$(ls services/*/Dockerfile 2>/dev/null || true)
if [ -z "$dockerfiles" ]; then
  echo "no services/*/Dockerfile found" >&2
  exit 2
fi

status=0
for dockerfile in $dockerfiles; do
  lines=$(tr -d '\r' < "$dockerfile")
  for module in $modules; do
    want="COPY $module/pom.xml $module/pom.xml"
    if ! grep -qxF -- "$want" <<<"$lines"; then
      echo "$dockerfile: missing line: $want"
      status=1
    fi
  done
done
exit $status
