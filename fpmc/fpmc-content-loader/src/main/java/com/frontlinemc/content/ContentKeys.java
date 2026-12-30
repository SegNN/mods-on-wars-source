package com.frontlinemc.content;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

/**
 * Receives the AES-256 content keys from the launcher over stdin.
 *
 * <p>The protocol is line based:</p>
 * <pre>
 * FPKEYS 1 &lt;count&gt;
 * &lt;keyId&gt; &lt;base64-encoded 32-byte key&gt;   (repeated &lt;count&gt; times)
 * END
 * </pre>
 */
final class ContentKeys {
    static final String ENV = "FPMC_CONTENT_KEYS";

    private static final String MESSAGE_OUTDATED =
            "Лаунчер устарел. Закрой игру и открой лаунчер заново, он обновится.";
    private static final String MESSAGE_NO_KEYS =
            "Лаунчер не передал ключи модов. Перезапусти лаунчер и нажми «Играть».";
    private static final int MAX_LINE_LENGTH = 256;
    private static final int MAX_KEY_COUNT = 64;
    private static final long WAIT_TIMEOUT_MS = 30_000L;

    private ContentKeys() {
    }

    static Map<String, SecretKey> receive() throws IOException {
        if (!"stdin".equals(System.getenv(ENV))) {
            throw new ContentException(MESSAGE_OUTDATED);
        }
        return read(System.in, WAIT_TIMEOUT_MS);
    }

    static Map<String, SecretKey> read(InputStream input, long timeoutMs) throws IOException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        try {
            while (input.available() == 0) {
                if (System.currentTimeMillis() > deadline) {
                    throw new ContentException(MESSAGE_NO_KEYS);
                }
                Thread.sleep(20L);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ContentException(MESSAGE_NO_KEYS);
        }

        String[] header = line(input).split(" ");
        if (header.length != 3 || !header[0].equals("FPKEYS")) {
            throw new ContentException(MESSAGE_NO_KEYS);
        }
        if (!header[1].equals("1")) {
            throw new ContentException(MESSAGE_OUTDATED);
        }
        int count = header[2].matches("[0-9]{1,2}") ? Integer.parseInt(header[2]) : -1;
        if (count < 0 || count > MAX_KEY_COUNT) {
            throw new ContentException(MESSAGE_NO_KEYS);
        }

        Map<String, SecretKey> keys = new HashMap<>();
        for (int i = 0; i < count; i++) {
            String[] parts = line(input).split(" ");
            byte[] rawKey = parts.length == 2 ? decode(parts[1]) : new byte[0];
            if (rawKey.length != 32) {
                throw new ContentException(MESSAGE_NO_KEYS);
            }
            keys.put(parts[0], new SecretKeySpec(rawKey, "AES"));
            Arrays.fill(rawKey, (byte) 0);
        }
        if (!line(input).equals("END")) {
            throw new ContentException(MESSAGE_NO_KEYS);
        }
        return keys;
    }

    private static byte[] decode(String base64) {
        try {
            return Base64.getDecoder().decode(base64);
        } catch (IllegalArgumentException e) {
            return new byte[0];
        }
    }

    private static String line(InputStream input) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        int b;
        while ((b = input.read()) != '\n') {
            if (b < 0 || buffer.size() >= MAX_LINE_LENGTH) {
                throw new ContentException(MESSAGE_NO_KEYS);
            }
            if (b == '\r') {
                continue;
            }
            buffer.write(b);
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }
}
