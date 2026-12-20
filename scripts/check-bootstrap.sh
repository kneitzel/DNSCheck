#!/bin/sh
# Use a clean, local production build. Keep credentials and all logs inside tmpfs.
set -eu
context=$(mktemp -d)
tag="dnscheck-bootstrap:$(basename "$context" | tr '[:upper:]' '[:lower:]')"
trap 'docker image rm "$tag" >/dev/null 2>&1 || true; rm -rf "$context"' EXIT
git archive HEAD pom.xml Dockerfile docker-entrypoint.sh dnscheck-core dnscheck-cli dnscheck-service dnscheck-fx/pom.xml | tar -xf - -C "$context"
docker build -q -t "$tag" "$context"
for mode in username password both; do
    docker run --rm -i --network none --tmpfs /tmp --entrypoint sh "$tag" -es "$mode" <<'PROBE'
cd /tmp
export QUARKUS_SCHEDULER_ENABLED=false DNSCHECK_DRY_RUN=true
export QUARKUS_DATASOURCE_JDBC_URL=jdbc:h2:file:/tmp/bootstrap
if [ "$1" != password ]; then export DNSCHECK_BOOTSTRAP_ADMIN_USERNAME=fixture; fi
if [ "$1" != username ]; then
    DNSCHECK_BOOTSTRAP_ADMIN_PASSWORD=$(head -c 18 /dev/urandom | base64)
    export DNSCHECK_BOOTSTRAP_ADMIN_PASSWORD
fi
java -Dquarkus.profile=prod -jar /app/service/quarkus-run.jar >startup 2>&1 &
pid=$!
limit=150
until grep -q 'Profile prod activated' startup; do
    kill -0 "$pid"
    limit=$((limit-1))
    test "$limit" -gt 0
    sleep 0.2
done
kill -TERM "$pid"
wait "$pid" || test "$?" -eq 143
if grep -qi 'generated password' startup; then exit 1; fi
warnings=$(grep -c 'WARN.*bootstrap credentials are incomplete' startup || true)
expected=0
if [ "$1" = both ]; then
    test "$warnings" -eq 0
    expected=1
else
    test "$warnings" -eq 1
fi
# IFEXISTS prevents an accidental connection to a different, empty database.
java -cp '/app/service/lib/main/*' org.h2.tools.Shell \
    -url 'jdbc:h2:file:/tmp/bootstrap;IFEXISTS=TRUE' -user dnscheck -password dnscheck \
    -sql "select count(*), count(case when username='fixture' then 1 end) from operators" >counts
grep -Eq "^$expected +[|] +$expected *$" counts
echo "prod $1 incomplete-warnings=$warnings operators=$expected generated=0"
PROBE
done
