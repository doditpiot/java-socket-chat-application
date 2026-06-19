package com.hamaili.chat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Multi-client chat server.
 *
 * <p>The first version of the project was a one-message echo server. This
 * version turns it into a real chat server: several clients can connect at the
 * same time, choose a username, broadcast messages, list connected users and
 * send private messages.</p>
 *
 * <p>The protocol is intentionally simple because the goal of the project is to
 * show the network programming logic clearly. Every message is exchanged as one
 * UTF-8 text line.</p>
 *
 * @author HAMAILI Ahmed-IMAD
 */
public final class ChatServer {
    public static final int DEFAULT_PORT = 9806;

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final int port;
    private final AtomicBoolean running = new AtomicBoolean(true);
    private final ExecutorService clientPool = Executors.newCachedThreadPool();
    private final Set<ClientSession> sessions = new CopyOnWriteArraySet<>();
    private final Map<String, ClientSession> sessionsByUsername = new ConcurrentHashMap<>();

    public ChatServer(int port) {
        this.port = port;
    }

    public static void main(String[] args) {
        int port = parsePort(args);
        new ChatServer(port).start();
    }

    /**
     * Starts the blocking server loop.
     */
    public void start() {
        System.out.printf("Chat server starting on port %d%n", port);

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            Runtime.getRuntime().addShutdownHook(new Thread(this::shutdown));

            while (running.get()) {
                Socket socket = serverSocket.accept();
                clientPool.submit(new ClientSession(socket));
            }
        } catch (IOException error) {
            if (running.get()) {
                System.err.println("Server error: " + error.getMessage());
            }
        } finally {
            shutdown();
        }
    }

    /**
     * Stops all client sessions and releases the thread pool.
     */
    public void shutdown() {
        if (!running.compareAndSet(true, false)) {
            return;
        }

        broadcastServerMessage("Server is shutting down.");
        for (ClientSession session : sessions) {
            session.close();
        }
        clientPool.shutdownNow();
        System.out.println("Chat server stopped.");
    }

    private static int parsePort(String[] args) {
        if (args.length == 0) {
            return DEFAULT_PORT;
        }

        try {
            return Integer.parseInt(args[0]);
        } catch (NumberFormatException error) {
            System.err.printf("Invalid port '%s'. Falling back to %d.%n", args[0], DEFAULT_PORT);
            return DEFAULT_PORT;
        }
    }

    private void register(ClientSession session) {
        sessions.add(session);
        sessionsByUsername.put(session.getUsername(), session);
        broadcastServerMessage(session.getUsername() + " joined the chat.");
        sendUserListToAll();
    }

    private void unregister(ClientSession session) {
        sessions.remove(session);
        if (session.getUsername() != null) {
            sessionsByUsername.remove(session.getUsername());
            broadcastServerMessage(session.getUsername() + " left the chat.");
            sendUserListToAll();
        }
    }

    private boolean isUsernameAvailable(String username) {
        return username != null
                && !username.isBlank()
                && username.matches("[A-Za-z0-9_-]{2,20}")
                && !sessionsByUsername.containsKey(username);
    }

    private void broadcastChatMessage(String sender, String message) {
        String line = String.format("[%s] %s: %s", currentTime(), sender, message);
        for (ClientSession session : sessions) {
            session.send(line);
        }
    }

    private void broadcastServerMessage(String message) {
        String line = String.format("[%s] SERVER: %s", currentTime(), message);
        for (ClientSession session : sessions) {
            session.send(line);
        }
        System.out.println(line);
    }

    private void sendPrivateMessage(ClientSession sender, String receiverName, String message) {
        ClientSession receiver = sessionsByUsername.get(receiverName);

        if (receiver == null) {
            sender.send("SERVER: user '" + receiverName + "' is not connected.");
            return;
        }

        String outgoing = String.format("[%s] PRIVATE from %s: %s", currentTime(), sender.getUsername(), message);
        String confirmation = String.format("[%s] PRIVATE to %s: %s", currentTime(), receiverName, message);
        receiver.send(outgoing);
        sender.send(confirmation);
    }

    private void sendUserListToAll() {
        List<String> users = new ArrayList<>(sessionsByUsername.keySet());
        users.sort(String::compareToIgnoreCase);
        String line = "SERVER: connected users: " + String.join(", ", users);

        for (ClientSession session : sessions) {
            session.send(line);
        }
    }

    private static String currentTime() {
        return LocalDateTime.now().format(TIME_FORMAT);
    }

    /**
     * Handles one connected client.
     */
    private final class ClientSession implements Runnable {
        private final Socket socket;
        private PrintWriter writer;
        private String username;
        private final AtomicBoolean open = new AtomicBoolean(true);

        private ClientSession(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try (Socket clientSocket = socket;
                 BufferedReader reader = new BufferedReader(new InputStreamReader(clientSocket.getInputStream(), StandardCharsets.UTF_8));
                 PrintWriter output = new PrintWriter(clientSocket.getOutputStream(), true, StandardCharsets.UTF_8)) {

                this.writer = output;
                output.println("SERVER: welcome to the chat server.");
                output.println("SERVER: choose a username with 2 to 20 characters: letters, numbers, '_' or '-'.");

                if (!initializeUsername(reader, output)) {
                    return;
                }

                register(this);
                output.println("SERVER: commands: /users, /whisper <username> <message>, /quit");

                String line;
                while ((line = reader.readLine()) != null && open.get()) {
                    handleClientLine(line.trim());
                }
            } catch (IOException error) {
                if (open.get()) {
                    System.err.println("Client error: " + error.getMessage());
                }
            } finally {
                close();
                unregister(this);
            }
        }

        private boolean initializeUsername(BufferedReader reader, PrintWriter output) throws IOException {
            for (int attempt = 0; attempt < 3; attempt++) {
                output.println("USERNAME?");
                String proposedUsername = reader.readLine();

                if (proposedUsername == null) {
                    return false;
                }

                proposedUsername = proposedUsername.trim();
                if (isUsernameAvailable(proposedUsername)) {
                    this.username = proposedUsername;
                    output.println("SERVER: username accepted as " + username + ".");
                    return true;
                }

                output.println("SERVER: username is invalid or already used.");
            }

            output.println("SERVER: too many invalid username attempts. Connection closed.");
            return false;
        }

        private void handleClientLine(String line) {
            if (line.isBlank()) {
                return;
            }

            if (line.equalsIgnoreCase("/quit")) {
                send("SERVER: goodbye.");
                close();
                return;
            }

            if (line.equalsIgnoreCase("/users")) {
                sendUserListToAll();
                return;
            }

            if (line.startsWith("/whisper ")) {
                handleWhisper(line);
                return;
            }

            broadcastChatMessage(username, line);
        }

        private void handleWhisper(String line) {
            String[] parts = line.split(" ", 3);
            if (parts.length < 3 || parts[1].isBlank() || parts[2].isBlank()) {
                send("SERVER: usage: /whisper <username> <message>");
                return;
            }
            sendPrivateMessage(this, parts[1], parts[2]);
        }

        private String getUsername() {
            return username;
        }

        private void send(String message) {
            if (writer != null) {
                writer.println(message);
            }
        }

        private void close() {
            if (!open.compareAndSet(true, false)) {
                return;
            }

            try {
                socket.close();
            } catch (IOException ignored) {
                // The socket is already closing. No action is required here.
            }
        }
    }
}
