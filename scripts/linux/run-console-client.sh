#!/usr/bin/env bash
set -euo pipefail

# Start the console chat client. Arguments: host port username.
HOST="${1:-127.0.0.1}"
PORT="${2:-9806}"
USERNAME="${3:-guest}"

if [ ! -d out/classes ]; then
  ./scripts/linux/build.sh
fi

java -cp out/classes com.hamaili.chat.ConsoleChatClient "$HOST" "$PORT" "$USERNAME"
