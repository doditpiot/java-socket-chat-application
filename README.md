# Java TCP Chat

**Author:** HAMAILI Ahmed-IMAD

Small Java chat program built on TCP sockets. It contains a multi-client server, a terminal client and a Swing desktop client. Users can join with a username, send public messages, send private messages and list connected users.

The project is kept simple on purpose: no framework, no database and no external dependency. The goal is to show the client/server logic, socket handling and basic multi-threading in plain Java.

## Main features

- TCP server based on `ServerSocket`
- Multiple clients connected at the same time
- One session thread per connected client
- Public broadcast messages
- Private messages with `/whisper`
- Connected-user list with `/users`
- Clean disconnect with `/quit`
- Console client for quick tests
- Swing client for a small desktop interface
- Build and run scripts for Windows and Linux

## Architecture

![Chat architecture](docs/figures/chat-architecture.png)

The server is the only central component. Each client opens a TCP connection to the server. The server keeps the active sessions in memory and forwards messages to the right clients.

## Message flow

![Message flow](docs/figures/message-flow.png)

Messages are exchanged as UTF-8 text lines. This makes the protocol easy to read and easy to test from a terminal.

Supported commands:

```txt
/users
/whisper <username> <message>
/quit
```

## Feature summary

![Feature summary](docs/figures/feature-summary.png)

## Project structure

```txt
.
├── README.md
├── src/
│   └── main/java/com/hamaili/chat/
│       ├── ChatServer.java
│       ├── ConsoleChatClient.java
│       └── SwingChatClient.java
├── scripts/
│   ├── windows/
│   │   ├── build.bat
│   │   ├── run-server.bat
│   │   ├── run-console-client.bat
│   │   └── run-gui-client.bat
│   └── linux/
│       ├── build.sh
│       ├── run-server.sh
│       ├── run-console-client.sh
│       └── run-gui-client.sh
├── docs/figures/
└── results/
```

## Requirements

- JDK 17 or newer
- No external dependency
- Windows, Linux or macOS

The code only uses the Java standard library:

- `java.net.ServerSocket`
- `java.net.Socket`
- Java I/O classes
- Java concurrency utilities
- Swing

## Run on Windows

Open a terminal at the project root.

Build:

```bat
scripts\windows\build.bat
```

Start the server:

```bat
scripts\windows\run-server.bat
```

Start a console client:

```bat
scripts\windows\run-console-client.bat 127.0.0.1 9806 Alice
```

Start the Swing client:

```bat
scripts\windows\run-gui-client.bat
```

## Run on Linux or macOS

Open a terminal at the project root.

Build:

```bash
./scripts/linux/build.sh
```

Start the server:

```bash
./scripts/linux/run-server.sh
```

Start a console client:

```bash
./scripts/linux/run-console-client.sh 127.0.0.1 9806 Alice
```

Start the Swing client:

```bash
./scripts/linux/run-gui-client.sh
```

## Test scenario

1. Start the server.
2. Start a first client named `Alice`.
3. Start a second client named `Bob`.
4. From Alice, send a normal message:

```txt
Hello Bob
```

5. From Bob, ask for the connected users:

```txt
/users
```

6. From Bob, send a private message:

```txt
/whisper Alice Hi Alice, this is private.
```

7. Leave the chat:

```txt
/quit
```

Expected behavior:

- public messages are sent to all connected users
- private messages are sent only to the selected user and echoed back to the sender
- the user list changes when someone joins or leaves
- the server keeps running after a client disconnects

## Server behavior

The server stores connected users in a thread-safe map. A username must be unique and must match this format:

```txt
2 to 20 characters: letters, numbers, underscore or dash
```

Valid examples:

```txt
Alice
Bob_2
user-01
```

Invalid examples:

```txt
a
name with spaces
very-long-username-over-limit
```

## Network usage

When the server and the client run on the same machine, use:

```txt
127.0.0.1
```

When the client runs on another machine in the same network, use the IP address of the machine running the server.

Example:

```txt
192.168.1.25
```

Default port:

```txt
9806
```

The server script accepts a custom port if needed.

## Changes from the first version

The first version was a basic echo client/server. This version adds:

- multi-client support
- continuous message exchange
- usernames
- join and leave messages
- private messages
- connected-user listing
- terminal client
- Swing client
- safer resource closing
- thread-safe server state
- build and run scripts
- comments in the source code

## Notes

This project does not include authentication, encryption or persistent storage. It focuses on Java socket programming, client/server communication and basic concurrent programming.
