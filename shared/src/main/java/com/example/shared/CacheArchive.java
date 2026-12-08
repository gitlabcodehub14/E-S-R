package com.example.shared;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * Pure Java cross-platform binary Cache Archive system for Eldergen-Shattered-Realms.
 * Stores indexed, CRC32-verified, DEFLATE-compressed asset binaries (3D mesh tables,
 * shader definitions, NPC/item/bestiary definitions, UI frames, audio presets, and map chunks).
 */
public final class CacheArchive {

    /** Magic header bytes ('E', 'L', 'D', 'C') identifying Eldergen binary cache archives. */
    public static final int MAGIC_CACHE = 0x454C4443;
    public static final int CACHE_FORMAT_VERSION = 1;

    private CacheArchive() {
    }

    public enum ArchiveGroup {
        MODELS(0, "models.dat"),
        TEXTURES(1, "textures.dat"),
        ITEMS(2, "items.idx"),
        CREATURES(3, "creatures.idx"),
        OBJECTS(4, "objects.idx"),
        INTERFACES(5, "interfaces.idx"),
        SHADERS(6, "shaders.bin"),
        AUDIO(7, "audio_synth.bin"),
        WORLD_REGIONS(8, "regions.map");

        public final int id;
        public final String archiveFileName;

        ArchiveGroup(int id, String archiveFileName) {
            this.id = id;
            this.archiveFileName = archiveFileName;
        }

        public static ArchiveGroup fromId(int id) throws IOException {
            for (ArchiveGroup group : values()) {
                if (group.id == id) {
                    return group;
                }
            }
            throw new IOException("Unknown cache archive group id: " + id);
        }
    }

    public static final class CacheEntry {
        public final ArchiveGroup group;
        public final int entryId;
        public final String key;
        public final int revision;
        public final boolean compressed;
        public final long crc32;
        public final byte[] rawPayload;

        public CacheEntry(
            ArchiveGroup group,
            int entryId,
            String key,
            int revision,
            boolean compressed,
            byte[] rawPayload
        ) {
            this.group = Objects.requireNonNull(group, "group");
            this.entryId = entryId;
            this.key = key == null ? "" : key;
            this.revision = revision;
            this.compressed = compressed;
            this.rawPayload = rawPayload == null ? new byte[0] : rawPayload.clone();
            this.crc32 = computeCrc32(this.rawPayload);
        }

        public String payloadAsUtf8() {
            return new String(rawPayload, StandardCharsets.UTF_8);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof CacheEntry)) return false;
            CacheEntry that = (CacheEntry) o;
            return entryId == that.entryId
                && revision == that.revision
                && compressed == that.compressed
                && crc32 == that.crc32
                && group == that.group
                && Objects.equals(key, that.key)
                && Arrays.equals(rawPayload, that.rawPayload);
        }

        @Override
        public int hashCode() {
            int result = Objects.hash(group, entryId, key, revision, compressed, crc32);
            result = 31 * result + Arrays.hashCode(rawPayload);
            return result;
        }
    }

    public static final class CacheManifest {
        public final int cacheRevision;
        public final List<CacheEntry> entries;

        public CacheManifest(int cacheRevision, List<CacheEntry> entries) {
            this.cacheRevision = cacheRevision;
            this.entries = Collections.unmodifiableList(new ArrayList<>(entries));
        }

        public long totalRawBytes() {
            long sum = 0L;
            for (CacheEntry e : entries) {
                sum += e.rawPayload.length;
            }
            return sum;
        }
    }

    public static byte[] encodeArchive(CacheManifest manifest) throws IOException {
        Objects.requireNonNull(manifest, "manifest must not be null");
        ByteArrayOutputStream baos = new ByteArrayOutputStream(1024);
        try (DataOutputStream out = new DataOutputStream(baos)) {
            out.writeInt(MAGIC_CACHE);
            out.writeShort(CACHE_FORMAT_VERSION);
            out.writeInt(manifest.cacheRevision);
            out.writeInt(manifest.entries.size());

            for (CacheEntry entry : manifest.entries) {
                out.writeInt(entry.group.id);
                out.writeInt(entry.entryId);
                byte[] keyBytes = entry.key.getBytes(StandardCharsets.UTF_8);
                out.writeShort(keyBytes.length);
                out.write(keyBytes);
                out.writeInt(entry.revision);
                out.writeBoolean(entry.compressed);
                out.writeLong(entry.crc32);

                byte[] stored = entry.compressed ? deflate(entry.rawPayload) : entry.rawPayload;
                out.writeInt(entry.rawPayload.length);
                out.writeInt(stored.length);
                out.write(stored);
            }
            out.flush();
        }
        return baos.toByteArray();
    }

    public static CacheManifest decodeArchive(byte[] bytes) throws IOException {
        Objects.requireNonNull(bytes, "bytes must not be null");
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes))) {
            int magic = in.readInt();
            if (magic != MAGIC_CACHE) {
                throw new IOException("Invalid Eldergen cache magic header: 0x" + Integer.toHexString(magic));
            }
            int version = in.readUnsignedShort();
            if (version != CACHE_FORMAT_VERSION) {
                throw new IOException("Unsupported cache format version: " + version);
            }
            int cacheRevision = in.readInt();
            int count = in.readInt();
            if (count < 0 || count > 100_000) {
                throw new IOException("Corrupt cache entry count: " + count);
            }

            List<CacheEntry> entries = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                ArchiveGroup group = ArchiveGroup.fromId(in.readInt());
                int entryId = in.readInt();
                int keyLen = in.readUnsignedShort();
                byte[] keyBytes = new byte[keyLen];
                in.readFully(keyBytes);
                String key = new String(keyBytes, StandardCharsets.UTF_8);

                int revision = in.readInt();
                boolean compressed = in.readBoolean();
                long expectedCrc = in.readLong();

                int rawLen = in.readInt();
                int storedLen = in.readInt();
                if (rawLen < 0 || storedLen < 0 || storedLen > 16 * 1024 * 1024) {
                    throw new IOException("Invalid cache payload size: " + storedLen);
                }
                byte[] stored = new byte[storedLen];
                in.readFully(stored);

                byte[] raw = compressed ? inflate(stored, rawLen) : stored;
                long actualCrc = computeCrc32(raw);
                if (actualCrc != expectedCrc) {
                    throw new IOException("CRC32 mismatch for cache entry '" + key + "'");
                }
                entries.add(new CacheEntry(group, entryId, key, revision, compressed, raw));
            }
            return new CacheManifest(cacheRevision, entries);
        }
    }

    public static long computeCrc32(byte[] data) {
        CRC32 crc = new CRC32();
        crc.update(data, 0, data.length);
        return crc.getValue();
    }

    private static byte[] deflate(byte[] input) throws IOException {
        Deflater deflater = new Deflater(Deflater.BEST_SPEED);
        deflater.setInput(input);
        deflater.finish();
        ByteArrayOutputStream out = new ByteArrayOutputStream(input.length);
        byte[] buf = new byte[1024];
        try {
            while (!deflater.finished()) {
                int n = deflater.deflate(buf);
                out.write(buf, 0, n);
            }
        } finally {
            deflater.end();
        }
        return out.toByteArray();
    }

    private static byte[] inflate(byte[] compressed, int expectedSize) throws IOException {
        Inflater inflater = new Inflater();
        inflater.setInput(compressed);
        ByteArrayOutputStream out = new ByteArrayOutputStream(Math.max(16, expectedSize));
        byte[] buf = new byte[1024];
        try {
            while (!inflater.finished()) {
                int n = inflater.inflate(buf);
                if (n == 0 && inflater.needsInput()) {
                    break;
                }
                out.write(buf, 0, n);
            }
        } catch (Exception e) {
            throw new IOException("Failed to decompress cache entry", e);
        } finally {
            inflater.end();
        }
        return out.toByteArray();
    }
}
