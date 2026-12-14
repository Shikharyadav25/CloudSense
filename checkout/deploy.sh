#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

cluster=cloudsense-lab
kube() { kubectl --context "kind-$cluster" "$@"; }
if ! kind get clusters | grep -Fxq "$cluster"; then
    kind create cluster --name "$cluster" --wait 120s
fi

release=knative-v1.20.0
serving="https://github.com/knative/serving/releases/download/$release"
kube apply -f "$serving/serving-crds.yaml"
kube wait --for=condition=Established crd/services.serving.knative.dev --timeout=90s
kube apply -f "$serving/serving-core.yaml"
kube rollout status -n knative-serving deployment/webhook --timeout=180s
kube apply -f "https://github.com/knative/net-kourier/releases/download/$release/kourier.yaml"
kube patch configmap config-network -n knative-serving --type merge \
    -p '{"data":{"ingress-class":"kourier.ingress.networking.knative.dev"}}'
kube patch configmap config-deployment -n knative-serving --type merge \
    -p '{"data":{"registries-skipping-tag-resolving":"kind.local,ko.local,dev.local"}}'
kube wait -n kourier-system --for=condition=Available deployment --all --timeout=180s

image="kind.local/cloudsense/checkout:$(cat Dockerfile app.py | shasum -a 256 | cut -c1-16)"
docker build -t "$image" .
kind load docker-image "$image" --name "$cluster"
sed "s|kind.local/cloudsense/checkout:dev|$image|" service.yaml | kube apply -n default -f -
kube wait -n default --for=condition=Ready ksvc/checkout --timeout=180s
kube get ksvc checkout -n default
