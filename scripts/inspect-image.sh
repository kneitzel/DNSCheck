#!/bin/sh
# Run from the checkout root. Use only committed reactor inputs, never local catalogs.
set -eu
context=$(mktemp -d)
tag="dnscheck-local-inspection:$(basename "$context" | tr '[:upper:]' '[:lower:]')"
trap 'docker image rm "$tag" >/dev/null 2>&1 || true; rm -rf "$context"' EXIT
git archive HEAD pom.xml Dockerfile docker-entrypoint.sh dnscheck-core dnscheck-cli dnscheck-service dnscheck-fx/pom.xml | tar -xf - -C "$context"
cd "$context"
mvn -B -ntp -pl dnscheck-core test -Dtest=DockerReactorTest
docker build --progress=plain -t "$tag" .
docker image inspect --format '{{.Id}}' "$tag"
docker run --rm --network none --entrypoint sh "$tag" -ec '
    id
    test "$(id -u)" -ne 0
    test -x /app/docker-entrypoint.sh
    for file in /app/service/quarkus-run.jar /app/cli/dnscheck-cli.jar /app/docker-entrypoint.sh; do
        test -r "$file" && test -s "$file" || exit 1
        wc -c "$file"
    done'
