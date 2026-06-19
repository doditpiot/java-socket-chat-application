#!/usr/bin/env bash
set -euo pipefail

# Start the chat server. Optional first argument: port.
PORT="${1:-9806}"

if [ ! -d out/classes ]; then
  ./scripts/linux/build.sh
fi

java -cp out/classes com.hamaili.chat.ChatServer "$PORT"
