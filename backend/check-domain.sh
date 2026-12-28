#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")"
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT HUP INT TERM
javac --release 17 -d "$out" src/main/java/com/helphub/validation/*.java \
  src/main/java/com/helphub/security/SigningKeys.java \
  src/test/java/com/helphub/validation/DomainChecks.java
java -cp "$out" com.helphub.validation.DomainChecks
