package com.hamaili.chat;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Swing graphical client for the chat application.
 *
 * <p>The graphical client keeps the networking code separated from the user
 * interface code. Incoming server messages are read in a background thread, and
 * the Swing UI is always updated on the Event Dispatch Thread.</p>
 *
 * @author HAMAILI Ahmed-IMAD
 */
public final class SwingChatClient extends JFrame {
    private static final String DEFAULT_HOST = "127.0.0.1";
    private static final String DEFAULT_PORT = "9806";
    private static final String DEFAULT_USERNAME = "guest";

    private final JTextField hostField = new JTextField(DEFAULT_HOST, 12);
    private final JTextField portField = new JTextField(DEFAULT_PORT, 6);
    private final JTextField usernameField = new JTextField(DEFAULT_USERNAME, 10);
    private final JTextArea chatArea = new JTextArea();
    private final JTextField messageField = new JTextField();
    private final JButton connectButton = new JButton("Connect");
    private final JButton disconnectButton = new JButton("Disconnect");
    private final JButton sendButton = new JButton("Send");

    private ChatConnection connection;

    public SwingChatClient() {
        super("Java Socket Chat");
        configureWindow();
        configureActions();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SwingChatClient().setVisible(true));
    }

    private void configureWindow() {
        setSize(850, 560);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));

        chatArea.setEditable(false);
        chatArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);

        JPanel connectionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        connectionPanel.setBorder(BorderFactory.createTitledBorder("Connection"));
        connectionPanel.add(new JLabel("Host"));
        connectionPanel.add(hostField);
        connectionPanel.add(new JLabel("Port"));
        connectionPanel.add(portField);
        connectionPanel.add(new JLabel("Username"));
        connectionPanel.add(usernameField);
        connectionPanel.add(connectButton);
        connectionPanel.add(disconnectButton);

        JPanel inputPanel = new JPanel(new BorderLayout(6, 6));
        inputPanel.setBorder(BorderFactory.createEmptyBorder(0, 8, 8, 8));
        inputPanel.add(messageField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);

        JPanel helpPanel = new JPanel(new GridLayout(3, 1));
        helpPanel.setBorder(BorderFactory.createTitledBorder("Commands"));
        helpPanel.add(new JLabel("Broadcast: type a message and press Send"));
        helpPanel.add(new JLabel("List users: /users"));
        helpPanel.add(new JLabel("Private message: /whisper <username> <message>"));

        add(connectionPanel, BorderLayout.NORTH);
        add(new JScrollPane(chatArea), BorderLayout.CENTER);
        add(helpPanel, BorderLayout.WEST);
        add(inputPanel, BorderLayout.SOUTH);

        setConnectedState(false);
    }

    private void configureActions() {
        connectButton.addActionListener(event -> connect());
        disconnectButton.addActionListener(event -> disconnect());
        sendButton.addActionListener(event -> sendCurrentMessage());
        messageField.addActionListener(event -> sendCurrentMessage());

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                disconnect();
                dispose();
                System.exit(0);
            }
        });
    }

    private void connect() {
        String host = hostField.getText().trim();
        String username = usernameField.getText().trim();
        int port;

        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException error) {
            showError("The port must be a number.");
            return;
        }

        if (host.isBlank() || username.isBlank()) {
            showError("Host and username are required.");
            return;
        }

        appendLine("Connecting to " + host + ":" + port + "...");
        connectButton.setEnabled(false);

        new Thread(() -> {
            try {
                ChatConnection newConnection = new ChatConnection(host, port, username);
                newConnection.connect();
                connection = newConnection;
                SwingUtilities.invokeLater(() -> setConnectedState(true));
            } catch (IOException error) {
                SwingUtilities.invokeLater(() -> {
                    appendLine("Connection failed: " + error.getMessage());
                    setConnectedState(false);
                });
            }
        }, "chat-connect-thread").start();
    }

    private void disconnect() {
        if (connection != null) {
            connection.close();
            connection = null;
        }
        setConnectedState(false);
    }

    private void sendCurrentMessage() {
        String message = messageField.getText().trim();
        if (message.isBlank()) {
            return;
        }

        if (connection == null || !connection.isOpen()) {
            showError("The client is not connected.");
            return;
        }

        connection.send(message);
        messageField.setText("");

        if (message.equalsIgnoreCase("/quit")) {
            disconnect();
        }
    }

    private void setConnectedState(boolean connected) {
        connectButton.setEnabled(!connected);
        disconnectButton.setEnabled(connected);
        sendButton.setEnabled(connected);
        messageField.setEnabled(connected);
        hostField.setEnabled(!connected);
        portField.setEnabled(!connected);
        usernameField.setEnabled(!connected);
    }

    private void appendLine(String line) {
        SwingUtilities.invokeLater(() -> {
            chatArea.append(line + System.lineSeparator());
            chatArea.setCaretPosition(chatArea.getDocument().getLength());
        });
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Chat client", JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Holds the socket and the reader thread for one GUI connection.
     */
    private final class ChatConnection {
        private final String host;
        private final int port;
        private final String username;
        private final AtomicBoolean open = new AtomicBoolean(false);

        private Socket socket;
        private BufferedReader reader;
        private PrintWriter writer;

        private ChatConnection(String host, int port, String username) {
            this.host = host;
            this.port = port;
            this.username = username;
        }

        private void connect() throws IOException {
            socket = new Socket(host, port);
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            writer = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
            open.set(true);

            writer.println(username);

            Thread readerThread = new Thread(this::readLoop, "chat-gui-reader");
            readerThread.setDaemon(true);
            readerThread.start();
        }

        private void readLoop() {
            try {
                String line;
                while (open.get() && (line = reader.readLine()) != null) {
                    appendLine(line);
                }
            } catch (IOException error) {
                if (open.get()) {
                    appendLine("Connection closed: " + error.getMessage());
                }
            } finally {
                SwingUtilities.invokeLater(() -> setConnectedState(false));
                close();
            }
        }

        private void send(String message) {
            if (writer != null) {
                writer.println(message);
            }
        }

        private boolean isOpen() {
            return open.get();
        }

        private void close() {
            if (!open.compareAndSet(true, false)) {
                return;
            }

            try {
                if (writer != null) {
                    writer.println("/quit");
                }
                if (socket != null) {
                    socket.close();
                }
            } catch (IOException ignored) {
                // The socket is already closing. No action is required here.
            }
        }
    }
}
