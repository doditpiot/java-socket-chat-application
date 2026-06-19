#!/usr/bin/env bash
set -euo pipefail

# Start the Swing graphical chat client.
if [ ! -d out/classes ]; then
  ./scripts/linux/build.sh
fi

java -cp out/classes com.hamaili.chat.SwingChatClient
