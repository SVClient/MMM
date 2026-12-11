package dev.artur.net;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Non-blocking game-loop-friendly TCP client for connecting to localhost/LAN servers.
 */
public final class NetworkClient {

    private final Queue<NetPacket> incomingQueue = new ConcurrentLinkedQueue<>();
    private final Object writeLock = new Object();

    private Socket socket;
    private DataInputStream in;
    private DataOutputStream out;
    private Thread readThread;

    private volatile boolean connected;
    private volatile int localPlayerId = -1;

    public void connect(String host, int port) throws IOException {
        disconnect();
        socket = new Socket(host, port);
        socket.setTcpNoDelay(true);
        in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
        out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
        connected = true;

        readThread = new Thread(this::readLoop, "ArturNet-ClientReader");
        readThread.setDaemon(true);
        readThread.start();
    }

    private void readLoop() {
        try {
            while (connected) {
                NetPacket packet = PacketCodec.read(in);
                if (packet instanceof NetPacket.Welcome welcome) {
                    localPlayerId = welcome.assignedPlayerId();
                }
                incomingQueue.offer(packet);
            }
        } catch (IOException ignored) {
            connected = false;
        }
    }

    public void send(NetPacket packet) {
        if (!connected || out == null) {
            return;
        }
        synchronized (writeLock) {
            try {
                PacketCodec.write(out, packet);
            } catch (IOException e) {
                disconnect();
            }
        }
    }

    public NetPacket pollPacket() {
        return incomingQueue.poll();
    }

    public boolean isConnected() {
        return connected;
    }

    public int getLocalPlayerId() {
        return localPlayerId;
    }

    public void disconnect() {
        connected = false;
        localPlayerId = -1;
        incomingQueue.clear();
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
            socket = null;
        }
    }
}
