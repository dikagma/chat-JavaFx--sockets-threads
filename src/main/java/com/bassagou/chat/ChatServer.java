package com.bassagou.chat;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ChatServer {
    private static final int PORT = 5000;
    private final ExecutorService pool = Executors.newCachedThreadPool();
    private final Set<ClientHandler> clients = ConcurrentHashMap.newKeySet();

    public void start() throws IOException {
        try (ServerSocket server = new ServerSocket(PORT)) {
            System.out.println("Serveur démarré sur le port " + PORT);
            while (true) {
                Socket socket = server.accept();
                ClientHandler handler = new ClientHandler(socket, this);
                clients.add(handler);
                pool.submit(handler);
            }
        }
    }

    void broadcast(String message, ClientHandler from) {
        for (ClientHandler c : clients) {
            if (c != from) {
                c.send(message);
            }
        }
        System.out.println(message);
    }

    void remove(ClientHandler handler) {
        clients.remove(handler);
    }

    public static void main(String[] args) throws IOException {
        new ChatServer().start();
    }

    static class ClientHandler implements Runnable {
        private final Socket socket;
        private final ChatServer server;
        private String name = "Anonyme";
        private BufferedWriter out;

        ClientHandler(Socket socket, ChatServer server) {
            this.socket = socket;
            this.server = server;
        }

        @Override
        public void run() {
            try (BufferedReader in = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                 BufferedWriter outWriter = new BufferedWriter(
                         new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))) {

                this.out = outWriter;
                name = in.readLine();
                server.broadcast(  name + " a rejoint le chat.", this);

                String line;
                while ((line = in.readLine()) != null) {
                    if (line.equalsIgnoreCase("/quit")) break;
                    server.broadcast("[" + name + "] " + line, this);
                }
            } catch (IOException ignored) {
            } finally {
                server.remove(this);
                server.broadcast(name + " est parti.", this);
                try { socket.close(); } catch (IOException ignored) {}
            }
        }
        void send(String msg) {
            try {
                out.write(msg + "\n");
                out.flush();
            } catch (IOException ignored) {}
        }
    }


}
