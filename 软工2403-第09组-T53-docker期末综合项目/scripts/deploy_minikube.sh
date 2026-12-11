#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
profile="${MINIKUBE_PROFILE:-t53-g09}"
ns=enterprise-g09
k() { minikube -p "$profile" kubectl -- "$@"; }

set -a
source .env
set +a
: "${MYSQL_PASSWORD:?}" "${MYSQL_ROOT_PASSWORD:?}" "${JWT_KEY:?}"

for image in g09-web:v1 g09-api:v1 mysql:8.0; do
  minikube -p "$profile" image load "$image"
done

k apply -f k8s/00-namespace.yaml
k -n "$ns" create configmap g09-mysql-init --from-file=01-schema.sql=database/schema.sql \
  --from-file=02-seed.sql=database/seed.sql --dry-run=client -o yaml | k apply -f -

create_secret() {
  local name="$1" input="$2"
  k -n "$ns" create secret generic "$name" --from-env-file="$input" --dry-run=client -o yaml | k apply -f -
}
secret_dir="$(mktemp -d /tmp/t53-g09-secret.XXXXXX)"
trap 'rm -f -- "$secret_dir/mysql.env" "$secret_dir/backend.env"; rmdir -- "$secret_dir"' EXIT
(
  umask 077
  printf 'MYSQL_PASSWORD=%s\nMYSQL_ROOT_PASSWORD=%s\n' "$MYSQL_PASSWORD" "$MYSQL_ROOT_PASSWORD" > "$secret_dir/mysql.env"
  printf 'DB_PASSWORD=%s\nJWT_KEY=%s\nDEMO_PASSWORD=%s\n' "$MYSQL_PASSWORD" "$JWT_KEY" "${DEMO_PASSWORD:-}" > "$secret_dir/backend.env"
)
create_secret g09-mysql-secret "$secret_dir/mysql.env"
create_secret g09-backend-secret "$secret_dir/backend.env"
k apply --dry-run=client -f k8s/
if [[ "${DEFER_HPA:-0}" == 1 ]]; then
  for path in k8s/0[0-6]-*.yaml; do k apply -f "$path"; done
else
  k apply -f k8s/
fi
for deployment in mysql backend frontend; do
  k -n "$ns" rollout status "deploy/g09-$deployment" --timeout=150s
done
k -n "$ns" get pods,service,endpoints,pvc
