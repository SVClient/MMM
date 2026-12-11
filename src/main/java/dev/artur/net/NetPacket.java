package dev.artur.net;

/**
 * Typed network packets for localhost / LAN multiplayer synchronization.
 */
public sealed interface NetPacket permits
        NetPacket.Welcome,
        NetPacket.PlayerState,
        NetPacket.PlayerLeft,
        NetPacket.SpawnObject,
        NetPacket.ChatMessage {

    record Welcome(int assignedPlayerId) implements NetPacket {}

    record PlayerState(
            int playerId,
            String name,
            float x,
            float y,
            float z,
            float yawDeg,
            float r,
            float g,
            float b
    ) implements NetPacket {}

    record PlayerLeft(int playerId) implements NetPacket {}

    record SpawnObject(
            int ownerId,
            boolean sphere,
            float x,
            float y,
            float z,
            float vx,
            float vy,
            float vz,
            float r,
            float g,
            float b
    ) implements NetPacket {}

    record ChatMessage(int senderId, String senderName, String text) implements NetPacket {}
}
