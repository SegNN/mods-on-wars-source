package dev.mcsrts.client;

import dev.mcsrts.McsRts;
import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import net.minecraftforge.fml.loading.FMLPaths;

final class RadioToolsDownloader {
    static final Path TOOLS_DIR = FMLPaths.CONFIGDIR.get().resolve("mcsrts/tools");
    private static final boolean WINDOWS = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");
    private static final Pattern SHA256_PATTERN = Pattern.compile("(?<![0-9a-fA-F])[0-9a-fA-F]{64}(?![0-9a-fA-F])");
    private static final String FFMPEG_ZIP = "ffmpeg-n8.1-latest-win64-lgpl-shared-8.1.zip";

    private static final ToolDownload YT_DLP = new ToolDownload(
            "yt-dlp",
            "https://github.com/yt-dlp/yt-dlp/releases/latest/download/yt-dlp.exe",
            "https://github.com/yt-dlp/yt-dlp/releases/latest/download/SHA2-256SUMS",
            "yt-dlp.exe",
            23
    );
    private static final ToolDownload DENO = new ToolDownload(
            "Deno",
            "https://github.com/denoland/deno/releases/latest/download/deno-x86_64-pc-windows-msvc.zip",
            "https://github.com/denoland/deno/releases/latest/download/deno-x86_64-pc-windows-msvc.zip.sha256sum",
            null,
            41
    );
    private static final ToolDownload FFMPEG = new ToolDownload(
            "ffmpeg",
            "https://github.com/FFmpeg-Builds/FFmpeg-Builds/releases/download/latest/" + FFMPEG_ZIP,
            "https://github.com/FFmpeg-Builds/FFmpeg-Builds/releases/download/latest/checksums.sha256",
            FFMPEG_ZIP,
            78
    );

    private static ToolPaths cachedPaths;
    private static long lastScanMs;
    private static volatile float progress = -1.0F;
    private static volatile String errorMessage;

    private RadioToolsDownloader() {
    }

    static synchronized ToolPaths getTools() {
        long now = System.currentTimeMillis();
        if (cachedPaths == null || now - lastScanMs > 3000L) {
            cachedPaths = new ToolPaths(findBinary("yt-dlp"), findBinary("deno"), findBinary("ffmpeg"));
            lastScanMs = now;
        }
        return cachedPaths;
    }

    private static synchronized void invalidate() {
        cachedPaths = null;
    }

    private static String findBinary(String name) {
        String fileName = WINDOWS ? name + ".exe" : name;
        Path local = TOOLS_DIR.resolve(fileName);
        if (Files.isRegularFile(local)) {
            return local.toAbsolutePath().toString();
        }
        String pathEnv = System.getenv("PATH");
        if (pathEnv == null) {
            return null;
        }
        for (String dir : pathEnv.split(Pattern.quote(File.pathSeparator))) {
            if (!dir.isBlank()) {
                try {
                    Path candidate = Path.of(dir).resolve(fileName);
                    if (candidate.isAbsolute() && Files.isRegularFile(candidate)) {
                        return candidate.toString();
                    }
                } catch (Exception ignored) {
                }
            }
        }
        return null;
    }

    static boolean isWindows() {
        return WINDOWS;
    }

    static float progress() {
        return progress;
    }

    static String error() {
        return errorMessage;
    }

    static int estimatedDownloadMb() {
        ToolPaths paths = getTools();
        return (paths.ytDlp() == null ? YT_DLP.sizeMb() : 0)
                + (paths.deno() == null ? DENO.sizeMb() : 0)
                + (paths.ffmpeg() == null ? FFMPEG.sizeMb() : 0);
    }

    static synchronized void startDownload() {
        if (!WINDOWS || progress >= 0.0F) {
            return;
        }
        progress = 0.0F;
        errorMessage = null;
        invalidate();
        ToolPaths current = getTools();
        List<ToolDownload> queue = new ArrayList<>();
        if (current.ytDlp() == null) {
            queue.add(YT_DLP);
        }
        if (current.deno() == null) {
            queue.add(DENO);
        }
        if (current.ffmpeg() == null) {
            queue.add(FFMPEG);
        }

        Thread thread = new Thread(() -> {
            String activeTool = "";
            try {
                Files.createDirectories(TOOLS_DIR);
                HttpClient client = HttpClient.newBuilder()
                        .followRedirects(HttpClient.Redirect.NORMAL)
                        .connectTimeout(Duration.ofSeconds(20L))
                        .build();
                int totalMb = queue.stream().mapToInt(ToolDownload::sizeMb).sum();
                int doneMb = 0;
                for (ToolDownload tool : queue) {
                    activeTool = tool.name();
                    downloadTool(client, tool, doneMb, totalMb);
                    doneMb += tool.sizeMb();
                }
                McsRts.LOGGER.info("Radio programs downloaded into {}", TOOLS_DIR);
            } catch (Exception e) {
                McsRts.LOGGER.warn("Could not download {} for the radio", activeTool, e);
                errorMessage = activeTool + ": " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
            } finally {
                invalidate();
                progress = -1.0F;
            }
        }, "mcsrts-radio-download");
        thread.setDaemon(true);
        thread.start();
    }

    private static void downloadTool(HttpClient client, ToolDownload tool, int doneMb, int totalMb) throws Exception {
        String expectedSha = parseChecksum(fetch(client, tool.checksumUrl(), HttpResponse.BodyHandlers.ofString()), tool);
        Path tempFile = TOOLS_DIR.resolve(tool.name() + ".download");
        try {
            HttpResponse<InputStream> response = client.send(request(tool.downloadUrl()), HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() != 200) {
                response.body().close();
                throw new IllegalStateException("HTTP " + response.statusCode());
            }
            long totalBytes = response.headers().firstValueAsLong("Content-Length").orElse((long) tool.sizeMb() * 1048576L);
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            try (InputStream in = response.body(); OutputStream out = Files.newOutputStream(tempFile)) {
                byte[] buffer = new byte[65536];
                long downloaded = 0L;
                int read;
                while ((read = in.read(buffer)) >= 0) {
                    out.write(buffer, 0, read);
                    sha256.update(buffer, 0, read);
                    downloaded += read;
                    progress = (doneMb + tool.sizeMb() * Math.min(1.0F, (float) downloaded / totalBytes)) / totalMb;
                }
            }
            if (!HexFormat.of().formatHex(sha256.digest()).equalsIgnoreCase(expectedSha)) {
                throw new IllegalStateException("SHA-256 mismatch");
            }
            if (tool == YT_DLP) {
                moveReplace(tempFile, TOOLS_DIR.resolve("yt-dlp.exe"));
            } else if (tool == DENO) {
                extractZip(tempFile, entry -> entry.equals("deno.exe"), "deno.exe");
            } else {
                extractZip(tempFile, entry -> entry.matches("[^/]+/bin/(ffmpeg\\.exe|[A-Za-z0-9._-]+\\.dll)"), "ffmpeg.exe");
            }
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    private static HttpRequest request(String url) {
        return HttpRequest.newBuilder(URI.create(url))
                .header("User-Agent", "mcsrts-addon")
                .timeout(Duration.ofMinutes(10L))
                .build();
    }

    private static <T> T fetch(HttpClient client, String url, HttpResponse.BodyHandler<T> handler) throws Exception {
        HttpResponse<T> response = client.send(request(url), handler);
        if (response.statusCode() != 200) {
            throw new IllegalStateException("HTTP " + response.statusCode());
        }
        return response.body();
    }

    private static String parseChecksum(String body, ToolDownload tool) {
        for (String line : body.split("\\R")) {
            if (tool.checksumSuffix() == null || line.trim().endsWith(" " + tool.checksumSuffix())) {
                Matcher matcher = SHA256_PATTERN.matcher(line);
                if (matcher.find()) {
                    return matcher.group();
                }
            }
        }
        throw new IllegalStateException("no checksum published");
    }

    private static void extractZip(Path archive, Predicate<String> filter, String mainExe) throws Exception {
        List<String> extracted = new ArrayList<>();
        try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(archive))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                String name = entry.getName();
                if (!entry.isDirectory() && filter.test(name)) {
                    String baseName = name.substring(name.lastIndexOf('/') + 1);
                    if (!baseName.contains("\\") && !baseName.contains("..")) {
                        Files.copy(zip, TOOLS_DIR.resolve(baseName + ".new"), StandardCopyOption.REPLACE_EXISTING);
                        extracted.add(baseName);
                    }
                }
            }
        }
        if (!extracted.remove(mainExe)) {
            throw new IllegalStateException(mainExe + " is not in the archive");
        }
        extracted.add(mainExe);
        for (String name : extracted) {
            moveReplace(TOOLS_DIR.resolve(name + ".new"), TOOLS_DIR.resolve(name));
        }
    }

    private static void moveReplace(Path source, Path target) throws Exception {
        Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
    }

    record ToolPaths(String ytDlp, String deno, String ffmpeg) {
        boolean ready() {
            return this.ytDlp != null && this.deno != null && this.ffmpeg != null;
        }
    }

    private record ToolDownload(String name, String downloadUrl, String checksumUrl, String checksumSuffix, int sizeMb) {
    }
}
