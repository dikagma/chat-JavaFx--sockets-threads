package com.bassagou.chat;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.stage.Stage;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;


public class ChatClientApp extends Application {
    private TextField hostField = new TextField("127.0.0.1");
    private TextField portField = new TextField("5000");
    private TextField nameField = new TextField("Utilisateur");
    private Button connectBtn = new Button("Se connecter");

    private ListView<String> messages = new ListView<>();
    private TextField input = new TextField();
    private Button sendBtn = new Button("Envoyer");

    private ChatClient client;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        // Barre de connexion
        HBox top = new HBox(8,
                new Label("Hôte:"), hostField,
                new Label("Port:"), portField,
                new Label("Pseudo:"), nameField,
                connectBtn);
        top.setPadding(new Insets(10));

        // Zone d'envoi
        HBox bottom = new HBox(8, input, sendBtn);
        bottom.setPadding(new Insets(10));
        HBox.setHgrow(input, Priority.ALWAYS);

        BorderPane root = new BorderPane();
        root.setTop(top);
        root.setCenter(messages);
        root.setBottom(bottom);

        // Actions
        connectBtn.setOnAction(e -> toggleConnection());
        sendBtn.setOnAction(e -> sendMessage());
        input.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) sendMessage();
        });

        setConnected(false);

        stage.setTitle("Chat JavaFX");
        stage.setScene(new Scene(root, 700, 500));
        stage.show();
    }

    private void toggleConnection() {
        if (client == null || !client.isConnected()) {
            try {
                client = new ChatClient(
                        hostField.getText(),
                        Integer.parseInt(portField.getText()),
                        nameField.getText(),
                        this::onMessage);
                client.connect();
                setConnected(true);
                messages.getItems().add("Connecté au serveur");
            } catch (IOException ex) {
                showError("Erreur : " + ex.getMessage());
            }
        } else {
            client.close();
            setConnected(false);
            messages.getItems().add("Déconnecté");
        }
    }

    private void sendMessage() {
        if (client != null && client.isConnected()) {
            String text = input.getText().trim();
            if (!text.isEmpty()) {
                client.send(text);
                messages.getItems().add("[Moi] " + text);
                input.clear();
            }
        }
    }

    private void onMessage(String msg) {
        Platform.runLater(() -> messages.getItems().add(msg));
    }

    private void setConnected(boolean connected) {
        hostField.setDisable(connected);
        portField.setDisable(connected);
        nameField.setDisable(connected);
        sendBtn.setDisable(!connected);
        input.setDisable(!connected);
        connectBtn.setText(connected ? "Déconnexion" : "Connexion");
    }

    private void showError(String msg) {
        new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK).showAndWait();
    }

    @Override
    public void stop() {
        if (client != null) client.close();
    }

    // ----- Classe interne pour gérer la connexion -----
    static class ChatClient {
        private final String host;
        private final int port;
        private final String name;
        private final java.util.function.Consumer<String> onMessage;
        private Socket socket;
        private BufferedWriter out;

        ChatClient(String host, int port, String name, java.util.function.Consumer<String> onMessage) {
            this.host = host;
            this.port = port;
            this.name = name;
            this.onMessage = onMessage;
        }

        void connect() throws IOException {
            socket = new Socket(host, port);
            out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
            out.write(name + "\n");
            out.flush();

            Thread reader = new Thread(this::readLoop);
            reader.setDaemon(true);
            reader.start();
        }

        boolean isConnected() {
            return socket != null && socket.isConnected() && !socket.isClosed();
        }

        void send(String msg) {
            try {
                out.write(msg + "\n");
                out.flush();
            } catch (IOException e) {
                onMessage.accept("Erreur d'envoi");
            }
        }

        private void readLoop() {
            try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = in.readLine()) != null) {
                    onMessage.accept(line);
                }
            } catch (IOException e) {
                onMessage.accept("Connexion fermée");
            }
        }

        void close() {
            try { socket.close(); } catch (IOException ignored) {}
        }
    }
}
