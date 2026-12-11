package dev.artur.net;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Multi-client localhost/LAN relay server for synchronizing players and physics spawns.
 */
public final class NetworkServer {

    private final int port;
    private final List<ClientHandler> clients = new CopyOnWriteArrayList<>();
    private final AtomicInteger nextPlayerId = new AtomicInteger(1);

    private ServerSocket serverSocket;
    private Thread acceptThread;
    private volatile boolean running;

    public NetworkServer(int port) {
        this.port = port;
    }

    public void start() throws IOException {
        if (running) {
            return;
        }
        serverSocket = new ServerSocket(port);
        running = true;
        acceptThread = new Thread(this::acceptLoop, "ArturNet-Server");
        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    private void acceptLoop() {
        while (running) {
            try {
                Socket socket = serverSocket.accept();
                socket.setTcpNoDelay(true);
                int playerId = nextPlayerId.getAndIncrement();
                ClientHandler handler = new ClientHandler(playerId, socket);
                clients.add(handler);
                handler.start();
            } catch (IOException e) {
                if (running) {
                    System.err.println("NetworkServer accept error: " + e.getMessage());
                }
            }
        }
    }

    private void broadcastExcept(int excludedPlayerId, NetPacket packet) {
        for (ClientHandler client : clients) {
            if (client.playerId != excludedPlayerId) {
                client.send(packet);
            }
        }
    }

    public int getPort() {
        return port;
    }

    public int getConnectedCount() {
        return clients.size();
    }

    public boolean isRunning() {
        return running;
    }

    public void stop() {
        running = false;
        for (ClientHandler client : clients) {
            client.close();
        }
        clients.clear();
        if (serverSocket != null) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {
            }
            serverSocket = null;
        }
    }

    private final class ClientHandler {
        private final int playerId;
        private final Socket socket;
        private final DataInputStream in;
        private final DataOutputStream out;
        private final Object writeLock = new Object();
        private volatile boolean alive = true;

        ClientHandler(int playerId, Socket socket) throws IOException {
            this.playerId = playerId;
            this.socket = socket;
            this.in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            this.out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
        }

        void start() {
            Thread thread = new Thread(this::readLoop, "ArturNet-Client-" + playerId);
            thread.setDaemon(true);
            thread.start();
        }

        private void readLoop() {
            try {
                send(new NetPacket.Welcome(playerId));
                while (running && alive) {
                    NetPacket packet = PacketCodec.read(in);
                    broadcastExcept(playerId, packet);
                }
            } catch (IOException ignored) {
            } finally {
                close();
                clients.remove(this);
                broadcastExcept(playerId, new NetPacket.PlayerLeft(playerId));
            }
        }

        void send(NetPacket packet) {
            if (!alive) {
                return;
            }
            synchronized (writeLock) {
                try {
                    PacketCodec.write(out, packet);
                } catch (IOException e) {
                    close();
                }
            }
        }

        void close() {
            alive = false;
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }
}
