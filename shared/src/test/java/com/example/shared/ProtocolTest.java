package com.example.shared;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class ProtocolTest {

    @Test
    public void roundTripSerializeAndDeserialize_allPacketTypes() throws IOException {
        List<Protocol.Packet> packets = Arrays.asList(
            new Protocol.HandshakePacket(1, "android-arm64"),
            new Protocol.LoginRequestPacket("EldergenHero", "pw1234", true, 0),
            new Protocol.LoginResponsePacket(true, "Welcome!", "id_hero", 1),
            new Protocol.PlayerMovePacket(4.5f, -12.0f, 0.0f, 90.0f, true),
            new Protocol.ChatMessagePacket(2, "EldergenHero", "Hello Eldergen!", 1796700000L),
            new Protocol.ActionCommandPacket(14, "tree_oak_1", 3.0f, 5.0f, 0),
            new Protocol.StateSnapshotPacket(420L, "id_hero", 1.5f, -3.5f, 0.0f, 95, 99, 12500L),
            new Protocol.HeartbeatPacket(1796700123L),
            new Protocol.DisconnectPacket("Player logged out")
        );

        for (Protocol.Packet original : packets) {
            byte[] encoded = Protocol.serialize(original);
            Protocol.Packet decoded = Protocol.deserialize(encoded);
            assertEquals(original, decoded);
            assertEquals(original.getType(), decoded.getType());
        }
    }

    @Test
    public void frameWriteAndRead_streamsMultiplePackets() throws IOException {
        Protocol.HandshakePacket first = new Protocol.HandshakePacket(1, "desktop-jvm");
        Protocol.PlayerMovePacket second = new Protocol.PlayerMovePacket(-2.5f, -8.25f, 0f, 180f, false);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(baos);
        Protocol.writeFrame(out, first);
        Protocol.writeFrame(out, second);

        DataInputStream in = new DataInputStream(new ByteArrayInputStream(baos.toByteArray()));
        assertEquals(first, Protocol.readFrame(in));
        assertEquals(second, Protocol.readFrame(in));
    }

    @Test
    public void deserialize_rejectsInvalidMagicHeader() {
        byte[] garbage = new byte[] { 0x00, 0x01, 0x02, 0x03, 0x00, 0x01, 0x00, 0x01 };
        assertThrows(IOException.class, () -> Protocol.deserialize(garbage));
    }
}
