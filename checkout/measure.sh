#!/usr/bin/env bash
set -euo pipefail

kube() { kubectl --context kind-cloudsense-lab "$@"; }
url=$(kube get ksvc checkout -n default -o jsonpath='{.status.url}')
host=${url#http://}
gateway=kourier
if [[ "$host" == *.svc.cluster.local ]]; then
    gateway=kourier-internal
fi
port=${PORT:-}
temp=$(mktemp -d)
kubectl --context kind-cloudsense-lab port-forward --address 127.0.0.1 \
    -n kourier-system "svc/$gateway" "$port:80" >"$temp/log" 2>&1 &
forward=$!
cleanup() {
    kill "$forward" 2>/dev/null || true
    wait "$forward" 2>/dev/null || true
    rm -rf "$temp"
}
trap cleanup EXIT

for attempt in {1..30}; do
    if grep -q 'Forwarding from' "$temp/log"; then break; fi
    if ! kill -0 "$forward" 2>/dev/null; then cat "$temp/log" >&2; exit 1; fi
    sleep 1
done
port=$(sed -n 's/^Forwarding from 127\.0\.0\.1:\([0-9]*\) .*/\1/p' "$temp/log")
[[ -n "$port" ]] || { cat "$temp/log" >&2; exit 1; }
deadline=$((SECONDS + 240))
while true; do
    # Terminating pods can outlive the serving capacity by several minutes.
    replicas=$(kube get deployments -n default -l serving.knative.dev/service=checkout \
        -o go-template='{{range .items}}{{.spec.replicas}} {{or .status.replicas 0}} {{or .status.readyReplicas 0}} {{end}}')
    if [[ -n "$replicas" && ! "$replicas" =~ [1-9] ]]; then break; fi
    if (( SECONDS >= deadline )); then echo "Scale to zero timed out" >&2; exit 1; fi
    sleep 2
done

invoke() {
    duration=$(curl -fsS --max-time 90 -H "Host: $host" -H 'Content-Type: application/json' \
        -d '{"quantity":2}' -D "$temp/headers" -o "$temp/body" -w '%{time_total}' \
        "http://127.0.0.1:$port/quote")
    instance=$(awk 'tolower($1)=="x-instance-id:" {print $2}' "$temp/headers" | tr -d '\r')
    [[ -n "$instance" ]] || exit 1
}

invoke
first="$instance"
cold="$duration"
# Knative may start multiple replicas during activation.
for attempt in {1..10}; do
    invoke
    if [[ "$instance" == "$first" ]]; then
        echo 'request,seconds,instance'
        echo "cold,$cold,$first"
        echo "warm,$duration,$instance"
        exit 0
    fi
done
echo "Could not reach the original replica for a warm request" >&2
exit 1
