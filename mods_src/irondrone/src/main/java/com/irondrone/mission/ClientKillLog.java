package com.irondrone.mission;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ClientKillLog {
    private static final List<ClientKillLog.Shown> entries = new ArrayList<>();
    private static long seen;
    private static boolean synced;

    private ClientKillLog() {
    }

    public static void accept(byte mode, List<KillLog.Entry> list) {
        long now = System.currentTimeMillis();
        if (mode == 2) {
            for (KillLog.Entry e : list) {
                entries.add(new ClientKillLog.Shown(e, 0L));
            }
        } else if (mode == 0) {
            Map<Long, Long> got = new HashMap<>();

            for (ClientKillLog.Shown s : entries) {
                got.put(s.e().id(), s.got());
            }

            entries.clear();

            for (KillLog.Entry e : list) {
                entries.add(new ClientKillLog.Shown(e, got.getOrDefault(e.id(), 0L)));
            }

            if (!synced) {
                synced = true;
                seen = newest();
            }
        } else {
            for (KillLog.Entry e : list) {
                if (entries.stream().noneMatch(s -> s.e().id() == e.id())) {
                    entries.add(0, new ClientKillLog.Shown(e, now));
                }
            }
        }

        while (entries.size() > 10000) {
            entries.remove(entries.size() - 1);
        }
    }

    public static List<ClientKillLog.Shown> entries() {
        return entries;
    }

    private static long newest() {
        return entries.isEmpty() ? seen : Math.max(seen, entries.get(0).e().id());
    }

    public static boolean unseen() {
        return newest() > seen;
    }

    public static void markSeen() {
        seen = newest();
    }

    public static void clear() {
        entries.clear();
        seen = 0L;
        synced = false;
    }

    public record Shown(KillLog.Entry e, long got) {
    }
}
