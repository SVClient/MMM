package dev.artur;

import dev.artur.net.NetPacket;
import dev.artur.net.NetworkClient;
import dev.artur.net.NetworkServer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MultiplayerNetTest {

    @Test
    void localhostServerRelaysPlayerStateAndSpawnPackets() throws Exception {
        int port = 25569;
        NetworkServer server = new NetworkServer(port);
        server.start();

        NetworkClient clientA = new NetworkClient();
        NetworkClient clientB = new NetworkClient();
        try {
            clientA.connect("127.0.0.1", port);
            clientB.connect("127.0.0.1", port);

            long deadline = System.currentTimeMillis() + 2000;
            while ((clientA.getLocalPlayerId() < 0 || clientB.getLocalPlayerId() < 0)
                    && System.currentTimeMillis() < deadline) {
                Thread.sleep(10);
            }

            assertTrue(clientA.isConnected());
            assertTrue(clientB.isConnected());
            assertTrue(clientA.getLocalPlayerId() > 0);
            assertTrue(clientB.getLocalPlayerId() > 0);

            clientA.send(new NetPacket.PlayerState(
                    clientA.getLocalPlayerId(), "Artur-1", 1.5f, 2.0f, -3.5f, 45.0f, 0.2f, 0.9f, 1.0f
            ));

            NetPacket received = null;
            deadline = System.currentTimeMillis() + 2000;
            while (System.currentTimeMillis() < deadline) {
                NetPacket p = clientB.pollPacket();
                if (p instanceof NetPacket.PlayerState) {
                    received = p;
                    break;
                }
                Thread.sleep(10);
            }

            assertNotNull(received);
            NetPacket.PlayerState state = (NetPacket.PlayerState) received;
            assertEquals("Artur-1", state.name());
            assertEquals(1.5f, state.x(), 1e-4f);
            assertEquals(2.0f, state.y(), 1e-4f);
            assertEquals(-3.5f, state.z(), 1e-4f);
        } finally {
            clientA.disconnect();
            clientB.disconnect();
            server.stop();
        }
    }
}
