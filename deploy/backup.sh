#!/bin/sh
# 매일 DB를 안전하게 백업하고 30일 지난 파일을 지운다. cron: 0 3 * * * /opt/goldbarcode/deploy/backup.sh
set -e
DB=/var/lib/goldbarcode/goldbarcode.db
DEST=/var/backups/goldbarcode
mkdir -p "$DEST"
sqlite3 "$DB" ".backup '$DEST/goldbarcode-$(date +%F).db'"
find "$DEST" -name 'goldbarcode-*.db' -mtime +30 -delete
# 서버 밖에도 사본을 두려면: oci os object put -bn <버킷> --file "$DEST/goldbarcode-$(date +%F).db"
