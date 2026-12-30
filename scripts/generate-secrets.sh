#!/usr/bin/env bash
# Creates random database passwords in ./secrets. Existing ones are kept.
set -euo pipefail
cd "$(dirname "$0")/.."

mkdir -p secrets
# Only you can enter the folder. The files stay readable so the non-root container user can use them.
chmod 700 secrets

for name in db_password db_file_password; do
    if [[ -s "secrets/$name" ]]; then
        echo "Keeping existing secrets/$name"
        continue
    fi
    head -c 32 /dev/urandom | od -An -tx1 | tr -d ' \n' > "secrets/$name"
    chmod 644 "secrets/$name"
    echo "Created secrets/$name"
done
