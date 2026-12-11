package dev.artur.net;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Binary packet serializer/deserializer over TCP streams.
 */
public final class PacketCodec {

    private static final byte TYPE_WELCOME = 1;
    private static final byte TYPE_PLAYER_STATE = 2;
    private static final byte TYPE_PLAYER_LEFT = 3;
    private static final byte TYPE_SPAWN_OBJECT = 4;
    private static final byte TYPE_CHAT = 5;

    private PacketCodec() {
    }

    public static void write(DataOutputStream out, NetPacket packet) throws IOException {
        switch (packet) {
            case NetPacket.Welcome w -> {
                out.writeByte(TYPE_WELCOME);
                out.writeInt(w.assignedPlayerId());
            }
            case NetPacket.PlayerState p -> {
                out.writeByte(TYPE_PLAYER_STATE);
                out.writeInt(p.playerId());
                out.writeUTF(p.name());
                out.writeFloat(p.x());
                out.writeFloat(p.y());
                out.writeFloat(p.z());
                out.writeFloat(p.yawDeg());
                out.writeFloat(p.r());
                out.writeFloat(p.g());
                out.writeFloat(p.b());
            }
            case NetPacket.PlayerLeft l -> {
                out.writeByte(TYPE_PLAYER_LEFT);
                out.writeInt(l.playerId());
            }
            case NetPacket.SpawnObject s -> {
                out.writeByte(TYPE_SPAWN_OBJECT);
                out.writeInt(s.ownerId());
                out.writeBoolean(s.sphere());
                out.writeFloat(s.x());
                out.writeFloat(s.y());
                out.writeFloat(s.z());
                out.writeFloat(s.vx());
                out.writeFloat(s.vy());
                out.writeFloat(s.vz());
                out.writeFloat(s.r());
                out.writeFloat(s.g());
                out.writeFloat(s.b());
            }
            case NetPacket.ChatMessage c -> {
                out.writeByte(TYPE_CHAT);
                out.writeInt(c.senderId());
                out.writeUTF(c.senderName());
                out.writeUTF(c.text());
            }
        }
        out.flush();
    }

    public static NetPacket read(DataInputStream in) throws IOException {
        byte type = in.readByte();
        return switch (type) {
            case TYPE_WELCOME -> new NetPacket.Welcome(in.readInt());
            case TYPE_PLAYER_STATE -> new NetPacket.PlayerState(
                    in.readInt(),
                    in.readUTF(),
                    in.readFloat(),
                    in.readFloat(),
                    in.readFloat(),
                    in.readFloat(),
                    in.readFloat(),
                    in.readFloat(),
                    in.readFloat()
            );
            case TYPE_PLAYER_LEFT -> new NetPacket.PlayerLeft(in.readInt());
            case TYPE_SPAWN_OBJECT -> new NetPacket.SpawnObject(
                    in.readInt(),
                    in.readBoolean(),
                    in.readFloat(),
                    in.readFloat(),
                    in.readFloat(),
                    in.readFloat(),
                    in.readFloat(),
                    in.readFloat(),
                    in.readFloat(),
                    in.readFloat(),
                    in.readFloat()
            );
            case TYPE_CHAT -> new NetPacket.ChatMessage(
                    in.readInt(),
                    in.readUTF(),
                    in.readUTF()
            );
            default -> throw new IOException("Unknown packet type: " + type);
        };
    }
}
