package com.frontlinemc.guard.hook.network;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * HTTP client for the launcher's local ticket broker.
 *
 * <p>Activated only when both {@code FPMC_BROKER_URL} (must be a loopback URL)
 * and {@code FPMC_BROKER_KEY} are set. Tickets are cached per nonce for
 * 10 seconds.</p>
 */
final class TicketBrokerClient {
    private static final Pattern NONCE_PATTERN = Pattern.compile("^[A-Za-z0-9_.:-]{8,128}$");
    private static final Pattern TICKET_PATTERN =
            Pattern.compile("\"ticket\"\\s*:\\s*\"(fpt1\\.[A-Za-z0-9_.-]{20,1100})\"");

    private static final String ENV_BROKER_URL = "FPMC_BROKER_URL";
    private static final String ENV_BROKER_KEY = "FPMC_BROKER_KEY";
    private static final String LOOPBACK_PREFIX = "http://127.0.0.1:";
    private static final long CACHE_TTL_MS = 10_000L;

    private static final Object CACHE_LOCK = new Object();
    /** nonce -> [ticket, fetchedAtMillis] */
    private static final Map<String, Object[]> TICKET_CACHE = new LinkedHashMap<>();

    private TicketBrokerClient() {
    }

    private static String brokerUrl() {
        String value = System.getenv(ENV_BROKER_URL);
        if (value == null) {
            return null;
        }
        value = value.trim();
        return value.startsWith(LOOPBACK_PREFIX) && value.length() < 40 ? value : null;
    }

    private static String brokerKey() {
        String value = System.getenv(ENV_BROKER_KEY);
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }

    static boolean isConfigured() {
        return brokerUrl() != null && brokerKey() != null;
    }

    static String requestTicket(String nonce) {
        if (nonce == null || !NONCE_PATTERN.matcher(nonce).matches()) {
            return null;
        }
        synchronized (CACHE_LOCK) {
            long now = System.currentTimeMillis();
            Iterator<Object[]> iterator = TICKET_CACHE.values().iterator();
            while (iterator.hasNext()) {
                Object[] entry = iterator.next();
                if (now - (Long) entry[1] > CACHE_TTL_MS) {
                    iterator.remove();
                }
            }
            Object[] cached = TICKET_CACHE.get(nonce);
            if (cached != null) {
                return (String) cached[0];
            }
            String ticket = fetchTicket(nonce);
            if (ticket != null) {
                TICKET_CACHE.put(nonce, new Object[]{ticket, now});
            }
            return ticket;
        }
    }

    private static String fetchTicket(String nonce) {
        String baseUrl = brokerUrl();
        String key = brokerKey();
        if (baseUrl == null || key == null) {
            return null;
        }

        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(baseUrl + "/ticket").openConnection(Proxy.NO_PROXY);
            connection.setRequestMethod("POST");
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(2000);
            connection.setReadTimeout(20000);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("X-Broker-Key", key);

            byte[] body = ("{\"nonce\":\"" + nonce + "\"}").getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(body.length);
            try (OutputStream out = connection.getOutputStream()) {
                out.write(body);
            }

            if (connection.getResponseCode() != 200) {
                return null;
            }
            try (InputStream in = connection.getInputStream()) {
                String response = new String(in.readNBytes(4096), StandardCharsets.UTF_8);
                Matcher matcher = TICKET_PATTERN.matcher(response);
                return matcher.find() ? matcher.group(1) : null;
            }
        } catch (Exception e) {
            System.err.println("[FrontPole Guard Hook] Ticket broker request failed: "
                    + e.getClass().getSimpleName());
            return null;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}
