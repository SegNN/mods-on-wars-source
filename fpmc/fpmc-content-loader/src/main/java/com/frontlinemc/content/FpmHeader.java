package com.frontlinemc.content;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.regex.Pattern;

/**
 * Parsed header of an {@code .fpm} container.
 *
 * <pre>
 * offset  size  field
 * 0       8     magic "FPMOD\r\n\x1a"
 * 8       1     major version (1)
 * 9       1     minor version (1)
 * 10      2     header length (uint16)
 * 12      4     chunk size (int32)
 * 16      8     plaintext size (int64)
 * 24      7     nonce prefix
 * 31      1     reserved (0)
 * 32      ...   five length-prefixed UTF-8 strings: keyId, modId, version, jarName, reserved
 * </pre>
 *
 * The whole header ({@code data[0..length)}) is authenticated as AES-GCM AAD.
 */
final class FpmHeader {
    static final byte[] MAGIC = {'F', 'P', 'M', 'O', 'D', '\r', '\n', 0x1A};
    static final int FIXED = 32;
    static final int MAX_HEADER = 4096;
    static final int TAG = 16;

    private static final int MIN_CHUNK = 4096;
    private static final int MAX_CHUNK = 0x100000;
    private static final long MAX_PLAIN = 0x40000000L;
    private static final Pattern KEY_ID = Pattern.compile("[A-Za-z0-9._-]{1,64}");
    private static final Pattern JAR_NAME = Pattern.compile("[^\\\\/:*?\"<>|\\p{Cntrl}]{1,200}\\.jar");

    final int length;
    final int chunk;
    final long plainSize;
    /** Seven random bytes; the remaining five nonce bytes are derived per chunk. */
    final byte[] noncePrefix;
    final String keyId;
    final String modId;
    final String version;
    final String jarName;
    /** SHA-256 of the serialized header, used as AES-GCM associated data. */
    final byte[] aad;

    private FpmHeader(int length, int chunk, long plainSize, byte[] noncePrefix,
                      String keyId, String modId, String version, String jarName, byte[] aad) {
        this.length = length;
        this.chunk = chunk;
        this.plainSize = plainSize;
        this.noncePrefix = noncePrefix;
        this.keyId = keyId;
        this.modId = modId;
        this.version = version;
        this.jarName = jarName;
        this.aad = aad;
    }

    int chunks() {
        return (int) ((this.plainSize + (long) this.chunk - 1L) / (long) this.chunk);
    }

    int plainLength(int index) {
        return (int) Math.min((long) this.chunk, this.plainSize - (long) index * (long) this.chunk);
    }

    long offset(int index) {
        return (long) this.length + (long) index * (long) (this.chunk + TAG);
    }

    long fileSize() {
        return (long) this.length + this.plainSize + (long) this.chunks() * TAG;
    }

    byte[] nonce(int index) {
        return ByteBuffer.allocate(12)
                .put(this.noncePrefix)
                .putInt(index)
                .put((byte) (index == this.chunks() - 1 ? 1 : 0))
                .array();
    }

    static FpmHeader parse(byte[] data, long fileSize) throws ContentException {
        if (data.length < FIXED || !startsWith(data, MAGIC)) {
            throw new ContentException("это не файл мода FrontPole");
        }

        ByteBuffer buffer = ByteBuffer.wrap(data);
        buffer.position(MAGIC.length);
        byte major = buffer.get();
        byte minor = buffer.get();
        if (major != 1 || minor != 1) {
            throw new ContentException("неизвестный формат " + major + "." + minor);
        }

        int headerLength = buffer.getShort() & 0xFFFF;
        int chunkSize = buffer.getInt();
        long plainSize = buffer.getLong();
        byte[] noncePrefix = new byte[7];
        buffer.get(noncePrefix);

        boolean valid = buffer.get() == 0
                && headerLength >= 40 && headerLength <= Math.min(MAX_HEADER, data.length)
                && chunkSize >= MIN_CHUNK && chunkSize <= MAX_CHUNK
                && plainSize > 0L && plainSize <= MAX_PLAIN;
        if (!valid) {
            throw new ContentException("повреждён заголовок");
        }

        buffer.limit(headerLength);
        String[] strings = new String[5];
        for (int i = 0; i < strings.length; i++) {
            if (buffer.remaining() < 2) {
                throw new ContentException("повреждён заголовок");
            }
            int stringLength = buffer.getShort() & 0xFFFF;
            if (buffer.remaining() < stringLength) {
                throw new ContentException("повреждён заголовок");
            }
            strings[i] = new String(data, buffer.position(), stringLength, StandardCharsets.UTF_8);
            buffer.position(buffer.position() + stringLength);
        }
        if (buffer.hasRemaining()
                || !KEY_ID.matcher(strings[0]).matches()
                || !JAR_NAME.matcher(strings[3]).matches()) {
            throw new ContentException("повреждён заголовок");
        }

        FpmHeader header = new FpmHeader(headerLength, chunkSize, plainSize, noncePrefix,
                strings[0], strings[1], strings[2], strings[3], sha256(data, headerLength));
        if (header.fileSize() != fileSize) {
            throw new ContentException("неполный файл (" + fileSize + " байт вместо " + header.fileSize() + ")");
        }
        return header;
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        for (int i = 0; i < prefix.length; i++) {
            if (data[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }

    private static byte[] sha256(byte[] data, int length) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(data, 0, length);
            return digest.digest();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
