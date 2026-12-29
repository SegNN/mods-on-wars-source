package com.irondrone.client.map;

import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;

final class PngWriter {
    private static final byte[] SIGNATURE = new byte[]{-119, 80, 78, 71, 13, 10, 26, 10};

    private PngWriter() {
    }

    static void write(Path file, int[] abgr, int width, int height) throws IOException {
        int stride = width * 4;
        ByteArrayOutputStream packed = new ByteArrayOutputStream(stride * height / 4);
        Deflater deflater = new Deflater(-1);

        try (DeflaterOutputStream z = new DeflaterOutputStream(packed, deflater, 65536)) {
            byte[] prev = new byte[stride];
            byte[] cur = new byte[stride];
            byte[][] rows = new byte[5][stride];

            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int c = abgr[y * width + x];
                    int i = x * 4;
                    cur[i] = (byte)c;
                    cur[i + 1] = (byte)(c >> 8);
                    cur[i + 2] = (byte)(c >> 16);
                    cur[i + 3] = (byte)(c >>> 24);
                }

                int best = 0;
                long bestSum = Long.MAX_VALUE;

                for (int f = 0; f < 5; f++) {
                    byte[] row = rows[f];
                    long sum = 0L;

                    for (int i = 0; i < stride; i++) {
                        int a = i >= 4 ? cur[i - 4] & 255 : 0;
                        int b = prev[i] & 255;
                        int d = i >= 4 ? prev[i - 4] & 255 : 0;

                        int predicted = switch (f) {
                            case 1 -> a;
                            case 2 -> b;
                            case 3 -> a + b >> 1;
                            case 4 -> paeth(a, b, d);
                            default -> 0;
                        };
                        row[i] = (byte)(cur[i] - predicted);
                        sum += Math.abs(row[i]);
                    }

                    if (sum < bestSum) {
                        bestSum = sum;
                        best = f;
                    }
                }

                z.write(best);
                z.write(rows[best], 0, stride);
                byte[] t = prev;
                prev = cur;
                cur = t;
            }
        } finally {
            deflater.end();
        }

        Files.createDirectories(file.getParent());
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");

        try (
            OutputStream var42 = Files.newOutputStream(tmp);
            DataOutputStream out = new DataOutputStream(new BufferedOutputStream(var42));
        ) {
            out.write(SIGNATURE);
            ByteArrayOutputStream header = new ByteArrayOutputStream(13);
            DataOutputStream h = new DataOutputStream(header);
            h.writeInt(width);
            h.writeInt(height);
            h.writeByte(8);
            h.writeByte(6);
            h.writeByte(0);
            h.writeByte(0);
            h.writeByte(0);
            chunk(out, "IHDR", header.toByteArray());
            chunk(out, "IDAT", packed.toByteArray());
            chunk(out, "IEND", new byte[0]);
        }

        try {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException var36) {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static int paeth(int a, int b, int c) {
        int p = a + b - c;
        int pa = Math.abs(p - a);
        int pb = Math.abs(p - b);
        int pc = Math.abs(p - c);
        return pa <= pb && pa <= pc ? a : (pb <= pc ? b : c);
    }

    private static void chunk(DataOutputStream out, String type, byte[] data) throws IOException {
        byte[] name = type.getBytes(StandardCharsets.US_ASCII);
        out.writeInt(data.length);
        out.write(name);
        out.write(data);
        CRC32 crc = new CRC32();
        crc.update(name);
        crc.update(data);
        out.writeInt((int)crc.getValue());
    }
}
