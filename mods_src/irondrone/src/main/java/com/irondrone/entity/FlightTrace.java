package com.irondrone.entity;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import net.neoforged.fml.loading.FMLEnvironment;

public final class FlightTrace {
    public static final boolean ON = !FMLEnvironment.production;
    public static final int TICKS = 900;
    private static PrintWriter out;
    private static boolean failed;

    private FlightTrace() {
    }

    public static synchronized void line(String text) {
        if (!failed) {
            try {
                if (out == null) {
                    out = new PrintWriter(new BufferedWriter(new FileWriter("flight-trace.log", false), 65536), false);
                    Thread writer = new Thread(() -> {
                        while (true) {
                            try {
                                Thread.sleep(500L);
                            } catch (InterruptedException var3) {
                                return;
                            }

                            synchronized (FlightTrace.class) {
                                out.flush();
                            }
                        }
                    }, "Iron Drone flight trace");
                    writer.setDaemon(true);
                    writer.start();
                    Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                        synchronized (FlightTrace.class) {
                            out.flush();
                        }
                    }));
                }

                out.println(text);
            } catch (IOException var2) {
                failed = true;
            }
        }
    }
}
