package com.example.shared;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Shared client-server binary protocol for Eldergen-Shattered-Realms.
 * Pure Java (Java 11 standard library only) for seamless compatibility
 * across Android mobile clients and desktop Java servers/clients.
 */
public final class Protocol {

    /** Magic header bytes ('E', 'L', 'D', 'R') identifying valid Eldergen frames. */
    public static final int MAGIC_HEADER = 0x454C4452;

    /** Wire protocol revision. */
    public static final int PROTOCOL_VERSION = 1;

    /** Upper bound for serialized UTF-8 string fields and framed payloads. */
    public static final int MAX_STRING_BYTES = 2048;
    public static final int MAX_PACKET_BYTES = 65536;

    private Protocol() {
        // Utility class
    }

    /**
     * Supported client/server packet opcodes.
     */
    public enum PacketType {
        HANDSHAKE(0x01),
        LOGIN_REQUEST(0x02),
        LOGIN_RESPONSE(0x03),
        PLAYER_MOVE(0x04),
        CHAT_MESSAGE(0x05),
        ACTION_COMMAND(0x06),
        STATE_SNAPSHOT(0x07),
        HEARTBEAT(0x08),
        DISCONNECT(0x09);

        private final int opcode;

        PacketType(int opcode) {
            this.opcode = opcode;
        }

        public int getOpcode() {
            return opcode;
        }

        public static PacketType fromOpcode(int opcode) throws IOException {
            for (PacketType type : values()) {
                if (type.opcode == opcode) {
                    return type;
                }
            }
            throw new IOException("Unknown packet opcode: 0x" + Integer.toHexString(opcode));
        }
    }

    /**
     * Base contract implemented by all shared protocol packets.
     */
    public interface Packet {
        PacketType getType();
        void writePayload(DataOutputStream out) throws IOException;
    }

    public static final class HandshakePacket implements Packet {
        public final int clientVersion;
        public final String platformTag;

        public HandshakePacket(int clientVersion, String platformTag) {
            this.clientVersion = clientVersion;
            this.platformTag = safeString(platformTag);
        }

        @Override
        public PacketType getType() {
            return PacketType.HANDSHAKE;
        }

        @Override
        public void writePayload(DataOutputStream out) throws IOException {
            out.writeInt(clientVersion);
            writeUtf8(out, platformTag);
        }

        public static HandshakePacket readPayload(DataInputStream in) throws IOException {
            int version = in.readInt();
            String platform = readUtf8(in);
            return new HandshakePacket(version, platform);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof HandshakePacket)) return false;
            HandshakePacket that = (HandshakePacket) o;
            return clientVersion == that.clientVersion && Objects.equals(platformTag, that.platformTag);
        }

        @Override
        public int hashCode() {
            return Objects.hash(clientVersion, platformTag);
        }
    }

    public static final class LoginRequestPacket implements Packet {
        public final String username;
        public final String password;
        public final boolean createAccount;
        public final int gameModeCode;

        public LoginRequestPacket(String username, String password, boolean createAccount, int gameModeCode) {
            this.username = safeString(username);
            this.password = safeString(password);
            this.createAccount = createAccount;
            this.gameModeCode = gameModeCode;
        }

        @Override
        public PacketType getType() {
            return PacketType.LOGIN_REQUEST;
        }

        @Override
        public void writePayload(DataOutputStream out) throws IOException {
            writeUtf8(out, username);
            writeUtf8(out, password);
            out.writeBoolean(createAccount);
            out.writeInt(gameModeCode);
        }

        public static LoginRequestPacket readPayload(DataInputStream in) throws IOException {
            String user = readUtf8(in);
            String pass = readUtf8(in);
            boolean create = in.readBoolean();
            int mode = in.readInt();
            return new LoginRequestPacket(user, pass, create, mode);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof LoginRequestPacket)) return false;
            LoginRequestPacket that = (LoginRequestPacket) o;
            return createAccount == that.createAccount
                && gameModeCode == that.gameModeCode
                && Objects.equals(username, that.username)
                && Objects.equals(password, that.password);
        }

        @Override
        public int hashCode() {
            return Objects.hash(username, password, createAccount, gameModeCode);
        }
    }

    public static final class LoginResponsePacket implements Packet {
        public final boolean accepted;
        public final String message;
        public final String playerId;
        public final int privilegeLevel;

        public LoginResponsePacket(boolean accepted, String message, String playerId, int privilegeLevel) {
            this.accepted = accepted;
            this.message = safeString(message);
            this.playerId = safeString(playerId);
            this.privilegeLevel = privilegeLevel;
        }

        @Override
        public PacketType getType() {
            return PacketType.LOGIN_RESPONSE;
        }

        @Override
        public void writePayload(DataOutputStream out) throws IOException {
            out.writeBoolean(accepted);
            writeUtf8(out, message);
            writeUtf8(out, playerId);
            out.writeInt(privilegeLevel);
        }

        public static LoginResponsePacket readPayload(DataInputStream in) throws IOException {
            boolean ok = in.readBoolean();
            String msg = readUtf8(in);
            String id = readUtf8(in);
            int priv = in.readInt();
            return new LoginResponsePacket(ok, msg, id, priv);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof LoginResponsePacket)) return false;
            LoginResponsePacket that = (LoginResponsePacket) o;
            return accepted == that.accepted
                && privilegeLevel == that.privilegeLevel
                && Objects.equals(message, that.message)
                && Objects.equals(playerId, that.playerId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(accepted, message, playerId, privilegeLevel);
        }
    }

    public static final class PlayerMovePacket implements Packet {
        public final float x;
        public final float y;
        public final float z;
        public final float yaw;
        public final boolean running;

        public PlayerMovePacket(float x, float y, float z, float yaw, boolean running) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.running = running;
        }

        @Override
        public PacketType getType() {
            return PacketType.PLAYER_MOVE;
        }

        @Override
        public void writePayload(DataOutputStream out) throws IOException {
            out.writeFloat(x);
            out.writeFloat(y);
            out.writeFloat(z);
            out.writeFloat(yaw);
            out.writeBoolean(running);
        }

        public static PlayerMovePacket readPayload(DataInputStream in) throws IOException {
            float x = in.readFloat();
            float y = in.readFloat();
            float z = in.readFloat();
            float yaw = in.readFloat();
            boolean running = in.readBoolean();
            return new PlayerMovePacket(x, y, z, yaw, running);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof PlayerMovePacket)) return false;
            PlayerMovePacket that = (PlayerMovePacket) o;
            return Float.compare(that.x, x) == 0
                && Float.compare(that.y, y) == 0
                && Float.compare(that.z, z) == 0
                && Float.compare(that.yaw, yaw) == 0
                && running == that.running;
        }

        @Override
        public int hashCode() {
            return Objects.hash(x, y, z, yaw, running);
        }
    }

    public static final class ChatMessagePacket implements Packet {
        public final int channelId;
        public final String sender;
        public final String message;
        public final long timestampMs;

        public ChatMessagePacket(int channelId, String sender, String message, long timestampMs) {
            this.channelId = channelId;
            this.sender = safeString(sender);
            this.message = safeString(message);
            this.timestampMs = timestampMs;
        }

        @Override
        public PacketType getType() {
            return PacketType.CHAT_MESSAGE;
        }

        @Override
        public void writePayload(DataOutputStream out) throws IOException {
            out.writeInt(channelId);
            writeUtf8(out, sender);
            writeUtf8(out, message);
            out.writeLong(timestampMs);
        }

        public static ChatMessagePacket readPayload(DataInputStream in) throws IOException {
            int channel = in.readInt();
            String sender = readUtf8(in);
            String msg = readUtf8(in);
            long ts = in.readLong();
            return new ChatMessagePacket(channel, sender, msg, ts);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof ChatMessagePacket)) return false;
            ChatMessagePacket that = (ChatMessagePacket) o;
            return channelId == that.channelId
                && timestampMs == that.timestampMs
                && Objects.equals(sender, that.sender)
                && Objects.equals(message, that.message);
        }

        @Override
        public int hashCode() {
            return Objects.hash(channelId, sender, message, timestampMs);
        }
    }

    public static final class ActionCommandPacket implements Packet {
        public final int actionCode;
        public final String targetId;
        public final float targetX;
        public final float targetZ;
        public final int auxiliaryArg;

        public ActionCommandPacket(int actionCode, String targetId, float targetX, float targetZ, int auxiliaryArg) {
            this.actionCode = actionCode;
            this.targetId = safeString(targetId);
            this.targetX = targetX;
            this.targetZ = targetZ;
            this.auxiliaryArg = auxiliaryArg;
        }

        @Override
        public PacketType getType() {
            return PacketType.ACTION_COMMAND;
        }

        @Override
        public void writePayload(DataOutputStream out) throws IOException {
            out.writeInt(actionCode);
            writeUtf8(out, targetId);
            out.writeFloat(targetX);
            out.writeFloat(targetZ);
            out.writeInt(auxiliaryArg);
        }

        public static ActionCommandPacket readPayload(DataInputStream in) throws IOException {
            int code = in.readInt();
            String target = readUtf8(in);
            float tx = in.readFloat();
            float tz = in.readFloat();
            int aux = in.readInt();
            return new ActionCommandPacket(code, target, tx, tz, aux);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof ActionCommandPacket)) return false;
            ActionCommandPacket that = (ActionCommandPacket) o;
            return actionCode == that.actionCode
                && Float.compare(that.targetX, targetX) == 0
                && Float.compare(that.targetZ, targetZ) == 0
                && auxiliaryArg == that.auxiliaryArg
                && Objects.equals(targetId, that.targetId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(actionCode, targetId, targetX, targetZ, auxiliaryArg);
        }
    }

    public static final class StateSnapshotPacket implements Packet {
        public final long serverTick;
        public final String playerId;
        public final float x;
        public final float y;
        public final float z;
        public final int hp;
        public final int maxHp;
        public final long gold;

        public StateSnapshotPacket(
            long serverTick,
            String playerId,
            float x,
            float y,
            float z,
            int hp,
            int maxHp,
            long gold
        ) {
            this.serverTick = serverTick;
            this.playerId = safeString(playerId);
            this.x = x;
            this.y = y;
            this.z = z;
            this.hp = hp;
            this.maxHp = maxHp;
            this.gold = gold;
        }

        @Override
        public PacketType getType() {
            return PacketType.STATE_SNAPSHOT;
        }

        @Override
        public void writePayload(DataOutputStream out) throws IOException {
            out.writeLong(serverTick);
            writeUtf8(out, playerId);
            out.writeFloat(x);
            out.writeFloat(y);
            out.writeFloat(z);
            out.writeInt(hp);
            out.writeInt(maxHp);
            out.writeLong(gold);
        }

        public static StateSnapshotPacket readPayload(DataInputStream in) throws IOException {
            long tick = in.readLong();
            String id = readUtf8(in);
            float x = in.readFloat();
            float y = in.readFloat();
            float z = in.readFloat();
            int hp = in.readInt();
            int maxHp = in.readInt();
            long gold = in.readLong();
            return new StateSnapshotPacket(tick, id, x, y, z, hp, maxHp, gold);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof StateSnapshotPacket)) return false;
            StateSnapshotPacket that = (StateSnapshotPacket) o;
            return serverTick == that.serverTick
                && Float.compare(that.x, x) == 0
                && Float.compare(that.y, y) == 0
                && Float.compare(that.z, z) == 0
                && hp == that.hp
                && maxHp == that.maxHp
                && gold == that.gold
                && Objects.equals(playerId, that.playerId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(serverTick, playerId, x, y, z, hp, maxHp, gold);
        }
    }

    public static final class HeartbeatPacket implements Packet {
        public final long clientTimeMs;

        public HeartbeatPacket(long clientTimeMs) {
            this.clientTimeMs = clientTimeMs;
        }

        @Override
        public PacketType getType() {
            return PacketType.HEARTBEAT;
        }

        @Override
        public void writePayload(DataOutputStream out) throws IOException {
            out.writeLong(clientTimeMs);
        }

        public static HeartbeatPacket readPayload(DataInputStream in) throws IOException {
            return new HeartbeatPacket(in.readLong());
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof HeartbeatPacket)) return false;
            HeartbeatPacket that = (HeartbeatPacket) o;
            return clientTimeMs == that.clientTimeMs;
        }

        @Override
        public int hashCode() {
            return Objects.hash(clientTimeMs);
        }
    }

    public static final class DisconnectPacket implements Packet {
        public final String reason;

        public DisconnectPacket(String reason) {
            this.reason = safeString(reason);
        }

        @Override
        public PacketType getType() {
            return PacketType.DISCONNECT;
        }

        @Override
        public void writePayload(DataOutputStream out) throws IOException {
            writeUtf8(out, reason);
        }

        public static DisconnectPacket readPayload(DataInputStream in) throws IOException {
            return new DisconnectPacket(readUtf8(in));
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof DisconnectPacket)) return false;
            DisconnectPacket that = (DisconnectPacket) o;
            return Objects.equals(reason, that.reason);
        }

        @Override
        public int hashCode() {
            return Objects.hash(reason);
        }
    }

    /**
     * Serializes a [Packet] into a self-contained binary byte array prefixed with
     * magic header, protocol version, and packet opcode.
     */
    public static byte[] serialize(Packet packet) throws IOException {
        Objects.requireNonNull(packet, "packet must not be null");
        ByteArrayOutputStream baos = new ByteArrayOutputStream(128);
        try (DataOutputStream out = new DataOutputStream(baos)) {
            out.writeInt(MAGIC_HEADER);
            out.writeShort(PROTOCOL_VERSION);
            out.writeShort(packet.getType().getOpcode());
            packet.writePayload(out);
            out.flush();
        }
        return baos.toByteArray();
    }

    /**
     * Deserializes a binary byte array created by {@link #serialize(Packet)} back into a typed {@link Packet}.
     */
    public static Packet deserialize(byte[] data) throws IOException {
        Objects.requireNonNull(data, "data must not be null");
        if (data.length > MAX_PACKET_BYTES) {
            throw new IOException("Packet size exceeds maximum limit: " + data.length);
        }
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            int magic = in.readInt();
            if (magic != MAGIC_HEADER) {
                throw new IOException("Invalid protocol magic header: 0x" + Integer.toHexString(magic));
            }
            int version = in.readUnsignedShort();
            if (version != PROTOCOL_VERSION) {
                throw new IOException("Unsupported protocol version: " + version);
            }
            int opcode = in.readUnsignedShort();
            PacketType type = PacketType.fromOpcode(opcode);
            switch (type) {
                case HANDSHAKE:
                    return HandshakePacket.readPayload(in);
                case LOGIN_REQUEST:
                    return LoginRequestPacket.readPayload(in);
                case LOGIN_RESPONSE:
                    return LoginResponsePacket.readPayload(in);
                case PLAYER_MOVE:
                    return PlayerMovePacket.readPayload(in);
                case CHAT_MESSAGE:
                    return ChatMessagePacket.readPayload(in);
                case ACTION_COMMAND:
                    return ActionCommandPacket.readPayload(in);
                case STATE_SNAPSHOT:
                    return StateSnapshotPacket.readPayload(in);
                case HEARTBEAT:
                    return HeartbeatPacket.readPayload(in);
                case DISCONNECT:
                    return DisconnectPacket.readPayload(in);
                default:
                    throw new IOException("Unhandled packet type: " + type);
            }
        }
    }

    /**
     * Writes a length-prefixed packet frame directly onto a network/stream {@link DataOutputStream}.
     */
    public static void writeFrame(DataOutputStream out, Packet packet) throws IOException {
        byte[] encoded = serialize(packet);
        if (encoded.length > MAX_PACKET_BYTES) {
            throw new IOException("Encoded packet exceeds MAX_PACKET_BYTES");
        }
        out.writeInt(encoded.length);
        out.write(encoded);
        out.flush();
    }

    /**
     * Reads a length-prefixed packet frame from a {@link DataInputStream}.
     */
    public static Packet readFrame(DataInputStream in) throws IOException {
        int length = in.readInt();
        if (length <= 0 || length > MAX_PACKET_BYTES) {
            throw new IOException("Invalid frame length: " + length);
        }
        byte[] buf = new byte[length];
        in.readFully(buf);
        return deserialize(buf);
    }

    private static void writeUtf8(DataOutputStream out, String value) throws IOException {
        byte[] bytes = safeString(value).getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_STRING_BYTES) {
            throw new IOException("UTF-8 string exceeds MAX_STRING_BYTES: " + bytes.length);
        }
        out.writeShort(bytes.length);
        out.write(bytes);
    }

    private static String readUtf8(DataInputStream in) throws IOException {
        int length = in.readUnsignedShort();
        if (length > MAX_STRING_BYTES) {
            throw new IOException("UTF-8 string exceeds MAX_STRING_BYTES: " + length);
        }
        byte[] bytes = new byte[length];
        try {
            in.readFully(bytes);
        } catch (EOFException eof) {
            throw new IOException("Unexpected EOF while reading UTF-8 field", eof);
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static String safeString(String value) {
        return value == null ? "" : value;
    }
}
