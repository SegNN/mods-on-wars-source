package com.frontlinemc.content;

import java.io.EOFException;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Random-access view over a single {@code .fpm} container.
 *
 * <p>Each chunk is encrypted independently with AES-256-GCM. The nonce is
 * {@code noncePrefix (7 bytes) || chunkIndex (4 bytes) || lastChunkFlag (1 byte)}
 * and the SHA-256 of the header is passed as AAD.</p>
 */
final class FpmFile {
    private static final int CACHED_CHUNKS = 64;

    final Path disk;
    final FpmHeader header;

    private final SecretKey key;
    private final RandomAccessFile file;
    private final Cipher cipher;
    private final Map<Integer, byte[]> cache = new LinkedHashMap<Integer, byte[]>(128, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Integer, byte[]> eldest) {
            return size() > CACHED_CHUNKS;
        }
    };

    private FpmFile(Path disk, FpmHeader header, SecretKey key, RandomAccessFile file) throws IOException {
        this.disk = disk;
        this.header = header;
        this.key = key;
        this.file = file;
        this.cipher = newCipher();
    }

    static FpmHeader readHeader(Path path) throws IOException {
        try (RandomAccessFile raf = new RandomAccessFile(path.toFile(), "r")) {
            byte[] prefix = new byte[(int) Math.min(4096L, raf.length())];
            raf.readFully(prefix);
            return FpmHeader.parse(prefix, raf.length());
        }
    }

    static FpmFile open(Path path, FpmHeader header, SecretKey key) throws IOException {
        return new FpmFile(path, header, key, new RandomAccessFile(path.toFile(), "r"));
    }

    /**
     * Decrypts every chunk in parallel to fail fast on corruption or a wrong key.
     */
    void verify(int threads) throws IOException {
        AtomicInteger nextChunk = new AtomicInteger();
        AtomicReference<IOException> failure = new AtomicReference<>();

        Runnable worker = () -> {
            try (RandomAccessFile raf = new RandomAccessFile(this.disk.toFile(), "r")) {
                Cipher localCipher = newCipher();
                byte[] encrypted = new byte[this.header.chunk + FpmHeader.TAG];
                byte[] plain = new byte[this.header.chunk];
                int index;
                while (failure.get() == null && (index = nextChunk.getAndIncrement()) < this.header.chunks()) {
                    decrypt(raf, localCipher, index, encrypted, plain);
                }
            } catch (IOException e) {
                failure.compareAndSet(null, e);
            } catch (Throwable t) {
                failure.compareAndSet(null, new IOException(t));
            }
        };

        Thread[] workers = new Thread[Math.max(0, threads - 1)];
        for (int i = 0; i < workers.length; i++) {
            workers[i] = new Thread(worker, "fp-content-verify-" + i);
            workers[i].start();
        }
        worker.run();
        try {
            for (Thread thread : workers) {
                thread.join();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("interrupted");
        }
        if (failure.get() != null) {
            throw failure.get();
        }
    }

    int read(long position, ByteBuffer destination) throws IOException {
        if (position >= this.header.plainSize) {
            return -1;
        }
        int total = 0;
        while (destination.hasRemaining() && position < this.header.plainSize) {
            int chunkIndex = (int) (position / (long) this.header.chunk);
            int offsetInChunk = (int) (position % (long) this.header.chunk);
            byte[] chunkData = chunk(chunkIndex);
            int toCopy = Math.min(destination.remaining(), chunkData.length - offsetInChunk);
            destination.put(chunkData, offsetInChunk, toCopy);
            position += toCopy;
            total += toCopy;
        }
        return total;
    }

    private synchronized byte[] chunk(int index) throws IOException {
        byte[] cached = this.cache.get(index);
        if (cached == null) {
            cached = new byte[this.header.plainLength(index)];
            decrypt(this.file, this.cipher, index, new byte[cached.length + FpmHeader.TAG], cached);
            this.cache.put(index, cached);
        }
        return cached;
    }

    private void decrypt(RandomAccessFile raf, Cipher cipher, int index,
                         byte[] encrypted, byte[] plain) throws IOException {
        int encryptedLength = this.header.plainLength(index) + FpmHeader.TAG;
        try {
            raf.seek(this.header.offset(index));
            raf.readFully(encrypted, 0, encryptedLength);
            cipher.init(Cipher.DECRYPT_MODE, this.key, new GCMParameterSpec(128, this.header.nonce(index)));
            cipher.updateAAD(this.header.aad);
            cipher.doFinal(encrypted, 0, encryptedLength, plain, 0);
        } catch (EOFException | AEADBadTagException e) {
            throw new ContentException("файл повреждён или ключ от другой версии (кусок " + index + ")");
        } catch (GeneralSecurityException e) {
            throw new IOException("AES-GCM: " + e, e);
        }
    }

    private static Cipher newCipher() throws IOException {
        try {
            return Cipher.getInstance("AES/GCM/NoPadding");
        } catch (GeneralSecurityException e) {
            throw new IOException("AES-GCM: " + e, e);
        }
    }
}
