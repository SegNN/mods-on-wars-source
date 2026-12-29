package com.irondrone;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.neoforged.fml.loading.FMLEnvironment;

public final class LagWatch {
    public static final boolean ON = !FMLEnvironment.production || Boolean.getBoolean("irondrone.lagwatch");
    private static final long FROM_MS = 30L;
    private static final long EVERY_MS = 10L;
    private static final int MOST_SAMPLES = 150;
    private static final int FRAMES = 24;
    private static final int MOST_REPORTS = 300;
    private static final long SUMMED_NANOS = 30000000000L;
    private static final long SUMMED_FROM_MS = 40L;
    public static final LagWatch.Span SERVER_TICK = new LagWatch.Span("server tick", 100L, 50L, 50L);
    public static final LagWatch.Span FRAME = new LagWatch.Span("frame", 70L, 0L, 40L);
    private static Thread watcher;

    private LagWatch() {
    }

    private static boolean resting(StackTraceElement[] stack) {
        for (int i = 0; i < Math.min(4, stack.length); i++) {
            String m = stack[i].getMethodName();
            if (m.startsWith("park")
                || m.equals("sleep")
                || m.equals("sleep0")
                || m.equals("yield")
                || m.equals("yield0")
                || m.equals("glfwSwapBuffers")
                || m.startsWith("glfwWaitEvents")
                || m.equals("glfwPollEvents")) {
                return true;
            }
        }

        return false;
    }

    private static long gcMillis() {
        long ms = 0L;

        for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
            ms += Math.max(0L, gc.getCollectionTime());
        }

        return ms;
    }

    private static synchronized void watch() {
        if (watcher == null) {
            watcher = new Thread(() -> {
                while (true) {
                    try {
                        Thread.sleep(10L);
                        long now = System.nanoTime();
                        SERVER_TICK.sample(now);
                        FRAME.sample(now);
                    } catch (InterruptedException var2) {
                        return;
                    } catch (RuntimeException var3) {
                    }
                }
            }, "Iron Drone lag watch");
            watcher.setDaemon(true);
            watcher.start();
        }
    }

    public static final class Span {
        private final String name;
        private final long slowMs;
        private final long restMs;
        private final long overMs;
        private volatile Thread thread;
        private volatile long began;
        private volatile long ended;
        private final List<StackTraceElement[]> samples = new ArrayList<>();
        private long gcBefore;
        private int reports;
        private long summedAt;
        private long count;
        private long totalMs;
        private long worstMs;
        private long overs;

        private Span(String name, long slowMs, long restMs, long overMs) {
            this.name = name;
            this.slowMs = slowMs;
            this.restMs = restMs;
            this.overMs = overMs;
        }

        public void begin() {
            long now = System.nanoTime();
            long e = this.ended;
            if (e != 0L && (now - e) / 1000000L >= this.slowMs + this.restMs) {
                this.report("its thread busy before a " + this.name, (now - e) / 1000000L, 2);
            }

            LagWatch.watch();
            this.reset();
            this.thread = Thread.currentThread();
            this.ended = 0L;
            this.began = now;
        }

        public void end() {
            long now = System.nanoTime();
            long b = this.began;
            this.began = 0L;
            if (b != 0L) {
                long ms = (now - b) / 1000000L;
                if (ms >= this.slowMs) {
                    this.report("slow " + this.name, ms, 0);
                }

                this.sum(now, ms);
            }

            this.reset();
            this.ended = b == 0L ? 0L : now;
        }

        public void skip() {
            this.began = 0L;
            this.ended = 0L;
        }

        private void sum(long now, long ms) {
            if (this.summedAt == 0L) {
                this.summedAt = now;
            }

            this.count++;
            this.totalMs += ms;
            this.worstMs = Math.max(this.worstMs, ms);
            if (ms > this.overMs) {
                this.overs++;
            }

            if (now - this.summedAt >= 30000000000L) {
                if (this.worstMs >= 40L) {
                    IronDrone.LOGGER
                        .info(
                            "Lag watch: {} {}s in {} s: {} ms each on the average, the longest {} ms, {} over {} ms",
                            new Object[]{
                                this.count,
                                this.name,
                                (now - this.summedAt) / 1000000000L,
                                String.format(Locale.ROOT, "%.1f", (double)this.totalMs / this.count),
                                this.worstMs,
                                this.overs,
                                this.overMs
                            }
                        );
                }

                this.summedAt = now;
                this.count = this.totalMs = this.worstMs = this.overs = 0L;
            }
        }

        private synchronized void reset() {
            this.samples.clear();
            this.gcBefore = LagWatch.gcMillis();
        }

        private void sample(long now) {
            long b = this.began;
            long e = this.ended;
            Thread t = this.thread;
            long sinceMs = b != 0L ? (now - b) / 1000000L : (e != 0L ? (now - e) / 1000000L - this.restMs : 0L);
            if (t != null && sinceMs >= 30L) {
                StackTraceElement[] stack = t.getStackTrace();
                if (stack.length != 0 && (b != 0L || !LagWatch.resting(stack))) {
                    synchronized (this) {
                        if (this.began == b && this.ended == e && this.samples.size() < 150) {
                            this.samples.add(stack);
                        }
                    }
                }
            }
        }

        private void report(String what, long ms, int least) {
            List<StackTraceElement[]> got;
            long gc;
            synchronized (this) {
                got = new ArrayList<>(this.samples);
                gc = LagWatch.gcMillis() - this.gcBefore;
            }

            if (got.size() >= least && this.reports < 300) {
                this.reports++;
                Map<String, int[]> counts = new LinkedHashMap<>();
                Map<String, StackTraceElement[]> first = new LinkedHashMap<>();

                for (StackTraceElement[] stack : got) {
                    StringBuilder key = new StringBuilder();

                    for (int i = 0; i < Math.min(8, stack.length); i++) {
                        key.append(stack[i].getClassName()).append('.').append(stack[i].getMethodName()).append(';');
                    }

                    counts.computeIfAbsent(key.toString(), k -> new int[1])[0]++;
                    first.putIfAbsent(key.toString(), stack);
                }

                StringBuilder out = new StringBuilder("Lag watch: ")
                    .append(what)
                    .append(", ")
                    .append(ms)
                    .append(" ms (garbage collector ")
                    .append(gc)
                    .append(" ms), ")
                    .append(got.size())
                    .append(" looks at its thread");
                counts.entrySet().stream().sorted((a, b) -> b.getValue()[0] - a.getValue()[0]).limit(3L).forEach(entry -> {
                    out.append("\n  ").append(entry.getValue()[0]).append(" of them:");
                    StackTraceElement[] stackx = first.get(entry.getKey());

                    for (int ix = 0; ix < Math.min(24, stackx.length); ix++) {
                        out.append("\n    at ").append(stackx[ix]);
                    }
                });
                IronDrone.LOGGER.warn(out.toString());
            }
        }
    }
}
