package store.frontpolemc.servers;

import com.mojang.logging.LogUtils;
import java.io.ByteArrayOutputStream;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpClient.Version;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;

public final class DohResolver {
    private static final Logger LOG = LogUtils.getLogger();
    static final List<String[]> SERVERS = List.of(
        new String[]{"Cloudflare", "https://1.1.1.1/dns-query"},
        new String[]{"Google", "https://8.8.8.8/dns-query"},
        new String[]{"Yandex", "https://77.88.8.8/dns-query"}
    );
    private static final Duration TIMEOUT = Duration.ofSeconds(3L);
    private static final long CACHE_MS = 300000L;
    private static volatile HttpClient http;
    private static final Map<String, DohResolver.Cached> CACHE = new ConcurrentHashMap<>();

    private static HttpClient http() {
        HttpClient c = http;
        if (c == null) {
            synchronized (DohResolver.class) {
                if (http == null) {
                    http = HttpClient.newBuilder().version(Version.HTTP_2).connectTimeout(TIMEOUT).followRedirects(Redirect.NEVER).build();
                }

                c = http;
            }
        }

        return c;
    }

    private DohResolver() {
    }

    public static InetAddress resolve(String host) {
        if (host == null) {
            return null;
        } else {
            String name = host.trim().toLowerCase(Locale.ROOT);
            if (name.endsWith(".")) {
                name = name.substring(0, name.length() - 1);
            }

            if (!name.isEmpty() && name.length() <= 253 && name.matches("[a-z0-9.-]+") && name.contains(".")) {
                DohResolver.Cached c = CACHE.get(name);
                if (c != null && c.until() > System.currentTimeMillis()) {
                    return c.address();
                } else {
                    for (String[] server : SERVERS) {
                        try {
                            List<byte[]> ips = query(server[1], name);
                            if (!ips.isEmpty()) {
                                byte[] ip = ips.get(ThreadLocalRandom.current().nextInt(ips.size()));
                                InetAddress address = InetAddress.getByAddress(host.trim(), ip);
                                CACHE.put(name, new DohResolver.Cached(address, System.currentTimeMillis() + 300000L));
                                LOG.info("[FpServers] system DNS did not find {}, {} DNS gave {}", new Object[]{name, server[0], address.getHostAddress()});
                                return address;
                            }

                            LOG.info("[FpServers] {} DNS has no address for {}", server[0], name);
                        } catch (LinkageError | Exception var8) {
                            LOG.info("[FpServers] {} DNS failed for {}: {}", new Object[]{server[0], name, var8.toString()});
                        }
                    }

                    return null;
                }
            } else {
                return null;
            }
        }
    }

    private static List<byte[]> query(String url, String name) throws Exception {
        String dns = Base64.getUrlEncoder().withoutPadding().encodeToString(question(name));
        HttpRequest request = HttpRequest.newBuilder(URI.create(url + "?dns=" + dns))
            .timeout(TIMEOUT)
            .header("accept", "application/dns-message")
            .GET()
            .build();
        HttpResponse<byte[]> response = http().send(request, BodyHandlers.ofByteArray());
        if (response.statusCode() != 200) {
            throw new IllegalStateException("HTTP " + response.statusCode());
        } else {
            return answers(response.body());
        }
    }

    static byte[] question(String name) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes(new byte[]{0, 0, 1, 0, 0, 1, 0, 0, 0, 0, 0, 0});

        for (String label : name.split("\\.")) {
            byte[] b = label.getBytes(StandardCharsets.US_ASCII);
            if (b.length == 0 || b.length > 63) {
                throw new IllegalArgumentException("bad name");
            }

            out.write(b.length);
            out.writeBytes(b);
        }

        out.writeBytes(new byte[]{0, 0, 1, 0, 1});
        return out.toByteArray();
    }

    static List<byte[]> answers(byte[] msg) {
        ByteBuffer b = ByteBuffer.wrap(msg);
        if (msg.length < 12) {
            throw new IllegalStateException("short reply");
        } else {
            int flags = b.getShort(2) & '\uffff';
            if ((flags & 32768) == 0) {
                throw new IllegalStateException("not a reply");
            } else {
                int rcode = flags & 15;
                if (rcode != 0) {
                    throw new IllegalStateException("rcode " + rcode);
                } else {
                    int qd = b.getShort(4) & '\uffff';
                    int an = b.getShort(6) & '\uffff';
                    b.position(12);

                    for (int i = 0; i < qd; i++) {
                        skipName(b);
                        b.position(b.position() + 4);
                    }

                    List<byte[]> ips = new ArrayList<>();

                    for (int i = 0; i < an; i++) {
                        skipName(b);
                        int type = b.getShort() & '\uffff';
                        int cls = b.getShort() & '\uffff';
                        b.getInt();
                        int len = b.getShort() & '\uffff';
                        if (type == 1 && cls == 1 && len == 4) {
                            byte[] ip = new byte[4];
                            b.get(ip);
                            ips.add(ip);
                        } else {
                            b.position(b.position() + len);
                        }
                    }

                    return ips;
                }
            }
        }
    }

    private static void skipName(ByteBuffer b) {
        while (true) {
            int len = b.get() & 255;
            if (len == 0) {
                return;
            }

            if ((len & 192) == 192) {
                b.get();
                return;
            }

            b.position(b.position() + len);
        }
    }

    private record Cached(InetAddress address, long until) {
    }
}
