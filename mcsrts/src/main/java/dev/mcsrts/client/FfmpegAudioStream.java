package dev.mcsrts.client;

import dev.mcsrts.McsRts;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import javax.sound.sampled.AudioFormat;
import net.minecraft.client.sounds.AudioStream;
import org.lwjgl.BufferUtils;

final class FfmpegAudioStream implements AudioStream {
    private static final AudioFormat FORMAT = new AudioFormat(48000.0F, 16, 1, true, false);
    private static final int BYTES_PER_SECOND = 96000;
    private static final int CHUNK_BYTES = 9600;

    private final BlockingQueue<byte[]> queue = new ArrayBlockingQueue<>(150);
    private final String videoId;
    private final double startSeconds;
    private final Thread worker;
    volatile boolean loop;
    private volatile boolean closed;
    private volatile boolean finished;
    private volatile String error;
    private volatile Process ffmpegProcess;
    private byte[] currentChunk;
    private int chunkOffset;
    private volatile long bytesEmitted;

    FfmpegAudioStream(String videoId, double startSeconds, boolean loop) {
        this.videoId = videoId;
        this.startSeconds = startSeconds;
        this.loop = loop;
        this.worker = new Thread(this::runStreamLoop, "mcsrts-radio-stream");
        this.worker.setDaemon(true);
        this.worker.start();
    }

    double bufferedSeconds() {
        return this.queue.size() * 0.1;
    }

    boolean isFinished() {
        return this.finished;
    }

    String error() {
        return this.error;
    }

    long bytesEmitted() {
        return this.bytesEmitted;
    }

    private void runStreamLoop() {
        try {
            double seekSeconds = this.startSeconds;
            while (!this.closed) {
                RadioResolver.ResolvedTrack track = RadioResolver.resolveAsync(this.videoId).get(100L, TimeUnit.SECONDS);
                long decodedBytes = this.decodeTrack(track, track.live() ? 0.0 : seekSeconds);
                if (this.closed) {
                    break;
                }
                if (decodedBytes == 0L) {
                    if (this.error == null) {
                        this.error = "no sound";
                    }
                    break;
                }
                if (!this.loop || track.live()) {
                    break;
                }
                seekSeconds = 0.0;
            }
        } catch (InterruptedException ignored) {
        } catch (Exception e) {
            if (!this.closed) {
                Throwable cause = e.getCause() == null ? e : e.getCause();
                this.error = String.valueOf(cause.getMessage());
                McsRts.LOGGER.warn("Radio stream of {} failed: {}", this.videoId, this.error);
            }
        } finally {
            this.finished = true;
            Process process = this.ffmpegProcess;
            if (process != null) {
                RadioResolver.destroyProcess(process);
            }
        }
    }

    private long decodeTrack(RadioResolver.ResolvedTrack track, double seekSeconds) throws Exception {
        String ffmpeg = RadioToolsDownloader.getTools().ffmpeg();
        if (ffmpeg == null) {
            throw new IllegalStateException("ffmpeg is missing");
        }

        List<String> args = new ArrayList<>(List.of(
                ffmpeg,
                "-nostdin",
                "-loglevel", "error",
                "-protocol_whitelist", "https,tls,tcp,crypto,http",
                "-reconnect", "1",
                "-reconnect_streamed", "1",
                "-reconnect_delay_max", "5",
                "-user_agent", track.userAgent()
        ));
        if (seekSeconds > 0.0) {
            args.addAll(List.of("-ss", String.format(Locale.ROOT, "%.2f", seekSeconds)));
        }
        args.addAll(List.of(
                "-i", track.streamUrl(),
                "-vn",
                "-ac", "1",
                "-ar", "48000",
                "-f", "s16le",
                "pipe:1"
        ));

        Path logFile = Files.createTempFile("mcsrts-ffmpeg", ".log");
        try {
            Process process = RadioResolver.startProcess(new ProcessBuilder(args).redirectError(logFile.toFile()));
            this.ffmpegProcess = process;
            if (this.closed) {
                return 0L;
            }
            process.getOutputStream().close();
            long totalBytes = 0L;
            try (InputStream in = process.getInputStream()) {
                while (!this.closed) {
                    byte[] chunk = in.readNBytes(CHUNK_BYTES);
                    if (chunk.length == 0) {
                        break;
                    }
                    if ((chunk.length & 1) != 0) {
                        chunk = Arrays.copyOf(chunk, chunk.length - 1);
                    }
                    totalBytes += chunk.length;
                    this.queue.put(chunk);
                }
            }
            if (!this.closed && process.waitFor() != 0) {
                String msg = RadioResolver.readLastError(logFile, "ffmpeg: " + process.exitValue());
                McsRts.LOGGER.warn("Radio: ffmpeg stopped on {}: {}", this.videoId, msg);
                if (totalBytes == 0L) {
                    this.error = msg;
                }
            }
            return totalBytes;
        } finally {
            logFile.toFile().delete();
        }
    }

    @Override
    public AudioFormat getFormat() {
        return FORMAT;
    }

    @Override
    public ByteBuffer read(int maxBytes) {
        ByteBuffer buffer = BufferUtils.createByteBuffer(maxBytes);
        boolean ending = this.finished || this.closed;
        while (buffer.hasRemaining()) {
            if (this.currentChunk == null || this.chunkOffset == this.currentChunk.length) {
                this.currentChunk = this.queue.poll();
                this.chunkOffset = 0;
                if (this.currentChunk == null) {
                    break;
                }
            }
            int copy = Math.min(buffer.remaining(), this.currentChunk.length - this.chunkOffset);
            buffer.put(this.currentChunk, this.chunkOffset, copy);
            this.chunkOffset += copy;
        }

        this.bytesEmitted += buffer.position();
        if (buffer.position() == 0 && ending) {
            return null;
        }
        while (buffer.hasRemaining()) {
            buffer.put((byte) 0);
        }
        buffer.flip();
        return buffer;
    }

    @Override
    public void close() {
        if (!this.closed) {
            this.closed = true;
            this.worker.interrupt();
            Process process = this.ffmpegProcess;
            if (process != null) {
                RadioResolver.destroyProcess(process);
            }
            this.queue.clear();
        }
    }
}
