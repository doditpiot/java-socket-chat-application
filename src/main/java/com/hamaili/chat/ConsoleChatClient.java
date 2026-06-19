package com.hamaili.chat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Command-line chat client.
 *
 * <p>This client is useful for testing the server quickly without opening the
 * graphical interface. It connects to the server, sends a username and then
 * keeps one thread for user input and one thread for incoming server messages.</p>
 *
 * @author HAMAILI Ahmed-IMAD
 */
public final class ConsoleChatClient {
    private static final String DEFAULT_HOST = "127.0.0.1";
    private static final int DEFAULT_PORT = 9806;
    private static final String DEFAULT_USERNAME = "guest";

    private ConsoleChatClient() {
        // Utility class: no instance is needed.
    }

    public static void main(String[] args) {
        String host = args.length >= 1 ? args[0] : DEFAULT_HOST;
        int port = args.length >= 2 ? parsePort(args[1]) : DEFAULT_PORT;
        String username = args.length >= 3 ? args[2] : DEFAULT_USERNAME;

        new ConsoleChatClientRunner(host, port, username).start();
    }

    private static int parsePort(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException error) {
            System.err.printf("Invalid port '%s'. Falling back to %d.%n", value, DEFAULT_PORT);
            return DEFAULT_PORT;
        }
    }

    private static final class ConsoleChatClientRunner {
        private final String host;
        private final int port;
        private final String username;
        private final AtomicBoolean running = new AtomicBoolean(true);

        private ConsoleChatClientRunner(String host, int port, String username) {
            this.host = host;
            this.port = port;
            this.username = username;
        }

        private void start() {
            System.out.printf("Connecting to %s:%d as %s%n", host, port, username);

            try (Socket socket = new Socket(host, port);
                 BufferedReader serverReader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                 PrintWriter serverWriter = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader keyboardReader = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))) {

                Thread incomingThread = new Thread(() -> readIncomingMessages(serverReader), "chat-client-reader");
                incomingThread.setDaemon(true);
                incomingThread.start();

                serverWriter.println(username);
                printHelp();

                String line;
                while (running.get() && (line = keyboardReader.readLine()) != null) {
                    serverWriter.println(line);
                    if (line.equalsIgnoreCase("/quit")) {
                        running.set(false);
                        break;
                    }
                }
            } catch (IOException error) {
                System.err.println("Client error: " + error.getMessage());
            }
        }

        private void readIncomingMessages(BufferedReader serverReader) {
            try {
                String line;
                while (running.get() && (line = serverReader.readLine()) != null) {
                    System.out.println(line);
                }
            } catch (IOException error) {
                if (running.get()) {
                    System.err.println("Connection closed: " + error.getMessage());
                }
            } finally {
                running.set(false);
            }
        }

        private static void printHelp() {
            System.out.println("Type a message and press Enter to broadcast it.");
            System.out.println("Commands: /users, /whisper <username> <message>, /quit");
        }
    }
}
