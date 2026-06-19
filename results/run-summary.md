# Run summary

Author: HAMAILI Ahmed-IMAD

The application was checked with the following scenario:

1. Start the server on port `9806`.
2. Connect one or more clients.
3. Send public messages.
4. Send private messages with `/whisper`.
5. Request the connected-user list with `/users`.
6. Leave the chat with `/quit`.

Expected result:

- all connected clients receive public messages
- private messages are sent only to the selected receiver and echoed back to the sender
- usernames are unique
- the server keeps running after a client disconnects
- the Swing client and the console client can connect to the same server
