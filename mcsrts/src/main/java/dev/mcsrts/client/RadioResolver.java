package dev.mcsrts.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.mcsrts.McsRts;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import net.minecraftforge.fml.loading.FMLPaths;

final class RadioResolver {
    private static final long CACHE_TTL_MS = TimeUnit.HOURS.toMillis(1L);
    private static final Map<String, CompletableFuture<ResolvedTrack>> CACHE = new ConcurrentHashMap<>();
    private static final Map<String, Long> FAILURE_TIMESTAMPS = new ConcurrentHashMap<>();
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "mcsrts-radio-resolve");
        thread.setDaemon(true);
        return thread;
    });
    private static final Set<Process> ACTIVE_PROCESSES = ConcurrentHashMap.newKeySet();

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> ACTIVE_PROCESSES.forEach(RadioResolver::destroyProcess)));
    }

    private RadioResolver() {
    }

    static Process startProcess(ProcessBuilder builder) throws IOException {
        Process process = builder.start();
        ACTIVE_PROCESSES.add(process);
        process.onExit().thenRun(() -> ACTIVE_PROCESSES.remove(process));
        return process;
    }

    static void destroyProcess(Process process) {
        process.descendants().forEach(ProcessHandle::destroyForcibly);
        process.destroyForcibly();
    }

    static CompletableFuture<ResolvedTrack> resolveAsync(String videoId) {
        return CACHE.compute(videoId, (id, existing) -> {
            if (existing != null) {
                if (!existing.isDone()) {
                    return existing;
                }
                if (!existing.isCompletedExceptionally()
                        && System.currentTimeMillis() - existing.join().resolvedAtMs() < CACHE_TTL_MS) {
                    return existing;
                }
                if (existing.isCompletedExceptionally()
                        && System.currentTimeMillis() - FAILURE_TIMESTAMPS.getOrDefault(id, 0L) < 30000L) {
                    return existing;
                }
            }
            return CompletableFuture.supplyAsync(() -> resolveBlocking(id), EXECUTOR)
                    .whenComplete((res, err) -> {
                        if (err != null) {
                            FAILURE_TIMESTAMPS.put(id, System.currentTimeMillis());
                        }
                    });
        });
    }

    static void clearFailed(String videoId) {
        CACHE.computeIfPresent(videoId, (id, future) -> future.isCompletedExceptionally() ? null : future);
    }

    static ResolvedTrack getCached(String videoId) {
        CompletableFuture<ResolvedTrack> future = CACHE.get(videoId);
        return future != null && future.isDone() && !future.isCompletedExceptionally() ? future.join() : null;
    }

    private static ResolvedTrack resolveBlocking(String videoId) {
        RadioToolsDownloader.ToolPaths tools = RadioToolsDownloader.getTools();
        if (!tools.ready()) {
            throw new IllegalStateException("programs missing");
        }

        List<String> args = new ArrayList<>(List.of(
                tools.ytDlp(),
                "--ignore-config",
                "--no-playlist",
                "--encoding", "utf-8",
                "--js-runtimes", "deno:" + tools.deno(),
                "--cache-dir", FMLPaths.CONFIGDIR.get().resolve("mcsrts/cache").toAbsolutePath().toString(),
                "-f", "bestaudio/best",
                "-J",
                "--",
                "https://www.youtube.com/watch?v=" + videoId
        ));

        Path logFile = null;
        Process process = null;
        try {
            logFile = Files.createTempFile("mcsrts-ytdlp", ".log");
            process = startProcess(new ProcessBuilder(args).redirectError(logFile.toFile()));
            Process running = process;
            CompletableFuture.delayedExecutor(90L, TimeUnit.SECONDS).execute(() -> {
                if (running.isAlive()) {
                    destroyProcess(running);
                }
            });
            process.getOutputStream().close();

            byte[] output;
            try (InputStream in = process.getInputStream()) {
                output = in.readAllBytes();
            }

            int exitCode = process.waitFor();
            if (exitCode != 0) {
                throw new IllegalStateException(readLastError(logFile, "yt-dlp: " + exitCode));
            }

            JsonObject json = JsonParser.parseString(new String(output, StandardCharsets.UTF_8)).getAsJsonObject();
            String streamUrl = getString(json, "url");
            if (streamUrl == null || !streamUrl.startsWith("https://")) {
                throw new IllegalStateException("no audio address");
            }

            String userAgent = "Mozilla/5.0";
            if (json.has("http_headers") && json.get("http_headers").isJsonObject()) {
                String ua = getString(json.getAsJsonObject("http_headers"), "User-Agent");
                if (ua != null) {
                    userAgent = ua.replaceAll("[\"\\r\\n]", "");
                }
            }

            String title = getString(json, "title");
            JsonElement durationEl = json.get("duration");
            JsonElement liveEl = json.get("is_live");
            McsRts.LOGGER.info("Radio found \"{}\" ({})", title, videoId);
            return new ResolvedTrack(
                    title == null ? videoId : title,
                    durationEl != null && !durationEl.isJsonNull() ? durationEl.getAsLong() : 0L,
                    liveEl != null && !liveEl.isJsonNull() && liveEl.getAsBoolean(),
                    streamUrl,
                    userAgent,
                    System.currentTimeMillis()
            );
        } catch (Exception e) {
            McsRts.LOGGER.warn("Radio could not open {}: {}", videoId, e.getMessage());
            if (process != null) {
                destroyProcess(process);
            }
            if (e instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new IllegalStateException(e);
        } finally {
            if (logFile != null) {
                logFile.toFile().delete();
            }
        }
    }

    private static String getString(JsonObject obj, String key) {
        JsonElement element = obj.get(key);
        return element != null && !element.isJsonNull() ? element.getAsString() : null;
    }

    static String readLastError(Path logFile, String fallback) {
        try {
            List<String> lines = Files.readString(logFile, StandardCharsets.UTF_8)
                    .lines()
                    .filter(line -> !line.isBlank())
                    .toList();
            for (int i = lines.size() - 1; i >= 0; i--) {
                if (lines.get(i).startsWith("ERROR:")) {
                    return lines.get(i).substring(6).trim();
                }
            }
            return lines.isEmpty() ? fallback : lines.get(lines.size() - 1).trim();
        } catch (Exception ignored) {
            return fallback;
        }
    }

    static String errorMessage(CompletableFuture<ResolvedTrack> future) {
        try {
            future.join();
            return "";
        } catch (Exception e) {
            Throwable cause = e.getCause() == null ? e : e.getCause();
            return cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
        }
    }

    record ResolvedTrack(
            String title,
            long durationSeconds,
            boolean live,
            String streamUrl,
            String userAgent,
            long resolvedAtMs
    ) {
    }
}
