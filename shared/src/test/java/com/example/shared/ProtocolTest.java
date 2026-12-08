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
            new Protocol.HandshakePacket(2, "android-arm64"),
            new Protocol.LoginRequestPacket("EldergenHero", "pw1234", true, 0),
            new Protocol.LoginResponsePacket(true, "Welcome!", "id_hero", 1),
            new Protocol.PlayerMovePacket(4.5f, -12.0f, 0.0f, 90.0f, true),
            new Protocol.ChatMessagePacket(2, "EldergenHero", "Hello Eldergen!", 1796700000L),
            new Protocol.ActionCommandPacket(14, "tree_oak_1", 3.0f, 5.0f, 0),
            new Protocol.StateSnapshotPacket(420L, "id_hero", 1.5f, -3.5f, 0.0f, 95, 99, 12500L),
            new Protocol.HeartbeatPacket(1796700123L),
            new Protocol.DisconnectPacket("Player logged out"),
            new Protocol.EquipmentUpdatePacket("id_hero", 3, "crimson_scimitar", 1),
            new Protocol.SkillXpDropPacket(2, 145, 25400L, 35),
            new Protocol.EntitySpawnPacket("wyvern_1", 19, "Shadow Wyvern", 7.5f, -35.0f, 94, 180, 180),
            new Protocol.BestiaryQueryPacket("shadow_wyvern", true),
            new Protocol.ClanEventPacket("Vanguard of Eldergen", "HeroicKnight", 1, "Slayer contract complete"),
            new Protocol.TelemetryPingPacket(88, 60.0f, 142, 600L),
            new Protocol.PluginSyncPacket("loot_beams", true, "{\"minValue\":100}"),
            new Protocol.UiFrameCommandPacket("hud_modern_ribbon", 2, "MODERN_RIBBON")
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
        Protocol.HandshakePacket first = new Protocol.HandshakePacket(2, "desktop-jvm");
        Protocol.EntitySpawnPacket second = new Protocol.EntitySpawnPacket("goblin_1", 12, "Briar Goblin", 5.5f, 3.0f, 7, 25, 25);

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
        byte[] garbage = new byte[] { 0x00, 0x01, 0x02, 0x03, 0x00, 0x02, 0x00, 0x01 };
        assertThrows(IOException.class, () -> Protocol.deserialize(garbage));
    }
}
