package com.irondrone.client;

import com.irondrone.network.JammersPayload;
import java.util.List;

public final class JamClient {
    private static final long STALE_MILLIS = 2500L;
    private static List<JammersPayload.Site> jammers = List.of();
    private static long received;

    private JamClient() {
    }

    public static void accept(JammersPayload payload) {
        jammers = payload.jammers();
        received = System.currentTimeMillis();
    }

    public static List<JammersPayload.Site> jammers() {
        return System.currentTimeMillis() - received < 2500L ? jammers : List.of();
    }
}
