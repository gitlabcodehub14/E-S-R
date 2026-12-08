package com.example.shared;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class CacheArchiveTest {

    @Test
    public void encodeAndDecodeArchive_preservesCompressedAndUncompressedEntries() throws IOException {
        byte[] meshData = "MESH_VERTEX_DATA_ELDERGEN_V2_0001_0002_0003_REPEATED_REPEATED".getBytes(StandardCharsets.UTF_8);
        byte[] shaderData = "PRECISION_MEDIUMP_FLOAT_V2020_HD_RIM_FOG".getBytes(StandardCharsets.UTF_8);

        CacheArchive.CacheEntry e1 = new CacheArchive.CacheEntry(
            CacheArchive.ArchiveGroup.MODELS, 101, "shadow_wyvern_mesh", 4, true, meshData
        );
        CacheArchive.CacheEntry e2 = new CacheArchive.CacheEntry(
            CacheArchive.ArchiveGroup.SHADERS, 202, "eldergen_hd_shader", 2, false, shaderData
        );

        CacheArchive.CacheManifest manifest = new CacheArchive.CacheManifest(2026, Arrays.asList(e1, e2));
        byte[] binary = CacheArchive.encodeArchive(manifest);
        CacheArchive.CacheManifest decoded = CacheArchive.decodeArchive(binary);

        assertEquals(2026, decoded.cacheRevision);
        assertEquals(2, decoded.entries.size());
        assertEquals(e1, decoded.entries.get(0));
        assertEquals(e2, decoded.entries.get(1));
        assertTrue(decoded.totalRawBytes() > 0L);
    }

    @Test
    public void decodeArchive_rejectsTamperedChecksum() throws IOException {
        CacheArchive.CacheEntry entry = new CacheArchive.CacheEntry(
            CacheArchive.ArchiveGroup.CREATURES, 1, "briar_goblin", 1, false, "hp=25".getBytes(StandardCharsets.UTF_8)
        );
        byte[] binary = CacheArchive.encodeArchive(new CacheArchive.CacheManifest(1, Arrays.asList(entry)));
        // Corrupt final byte of payload
        binary[binary.length - 1] ^= 0x55;
        assertThrows(IOException.class, () -> CacheArchive.decodeArchive(binary));
    }
}
