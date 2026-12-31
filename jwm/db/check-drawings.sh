#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
tar -cf - migrations/V00{1,3,6,7,8,9}__*.sql migrations/V01{0,1,2,3,4,5,6,7,8}__*.sql tests/DrawingCheck.java -C ../webapps/ROOT/src/main/java/rv DrawingStore.java |
ssh -o BatchMode=yes lightsail-deploy 'bash -c "
set -euo pipefail
work=\$(mktemp -d)
trap \"rm -rf -- \\\$work\" EXIT
cd \"\$work\"
tar -xf -
sed -i -e s/id_manager/check_id/g -e s/giveaway/check_draw/g -e s/2026-12-28/2026-09-07/g -e s/2026-10-01/2026-07-01/g migrations/*.sql DrawingStore.java
javac -proc:none -d . DrawingStore.java tests/DrawingCheck.java
set -a
source ~/pjrv-db/owner.env
set +a
java -cp .:\$HOME/pjrv-db/flyway-11.8.2/drivers/postgresql-42.7.2.jar rv.DrawingCheck migrations/*.sql
"'
