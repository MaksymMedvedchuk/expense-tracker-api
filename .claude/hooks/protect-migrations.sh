#!/usr/bin/env bash
# Blocks changes to existing Flyway migrations; new migrations are allowed.
input=$(cat)
file=$(jq -r '.tool_input.file_path // empty' <<< "$input")

[[ "$file" == */db/migration/V*.sql ]] || exit 0
[[ -e "$file" ]] || exit 0

echo "Не можна змінювати наявну міграцію $(basename "$file"). Створи нову V<N+1>__*.sql." >&2
exit 2
