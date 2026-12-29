#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
case "${1:-info}" in
  info|migrate) action=${1:-info} ;;
  *) echo 'Usage: staging.sh [info|migrate]' >&2; exit 2 ;;
esac

# Send only the current migration set. Never reuse stale remote SQL.
tar -cf - migrations/*.sql | ssh -o BatchMode=yes lightsail-deploy "bash -c '
  set -euo pipefail
  umask 077
  cd ~/pjrv-db
  set -a
  source ./owner.env
  set +a
  [[ \$FLYWAY_USER == pjrv_staging_owner && \$FLYWAY_URL == jdbc:postgresql://*/pjrv_staging\?sslmode=verify-full* ]]
  work=\$(mktemp -d)
  trap \"rm -rf -- \\\$work\" EXIT
  tar -xf - -C \$work
  fw() {
    ./flyway-11.8.2/flyway -locations=filesystem:\$work/migrations -cleanDisabled=true -baselineOnMigrate=false -validateOnMigrate=true -outOfOrder=false \"\$@\"
  }
  fw info
  if [[ $action == migrate ]]; then
    fw migrate
    fw validate
    fw info
  fi
'"
