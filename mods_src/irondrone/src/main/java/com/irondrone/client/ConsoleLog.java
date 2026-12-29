package com.irondrone.client;

import com.irondrone.entity.AirDefence;
import com.irondrone.network.AirPicturePayload;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

public final class ConsoleLog {
    private static final int KEEP = 40;
    private static final long BLINK_MILLIS = 5000L;
    private static final long ALARM_GAP_MILLIS = 1500L;
    static final int NEW = -1;
    static final int DOWN = -2697514;
    static final int HIT = -592138;
    static final int INFO = -4934476;
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final Map<Integer, Deque<ConsoleLog.Entry>> logs = new HashMap<>();
    private static final Map<Integer, Long> spotted = new HashMap<>();
    private static long lastAlarm;

    private ConsoleLog() {
    }

    static void clear() {
        logs.clear();
        spotted.clear();
        lastAlarm = 0L;
    }

    public static List<ConsoleLog.Entry> of(int post) {
        Deque<ConsoleLog.Entry> log = logs.get(post);
        return log == null ? List.of() : List.copyOf(log);
    }

    public static float blink(int id) {
        Long at = spotted.get(id);
        if (at == null) {
            return -1.0F;
        } else {
            long age = System.currentTimeMillis() - at;
            if (age > 5000L) {
                spotted.remove(id);
                return -1.0F;
            } else {
                return (float)age / 5000.0F;
            }
        }
    }

    static void next(@Nullable AirPicturePayload before, AirPicturePayload now) {
        if (before != null && before.post() == now.post()) {
            Entity post = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(now.post());
            if (post == null) {
                post = RemoteConsole.post(now.post());
            }

            if (post != null) {
                Set<Integer> was = new HashSet<>();
                Set<Integer> is = new HashSet<>();
                before.blips().forEach(b -> was.add(b.id()));
                now.blips().forEach(b -> is.add(b.id()));
                boolean alarm = false;

                for (AirPicturePayload.Blip b : now.blips()) {
                    if (!was.contains(b.id()) && !b.own()) {
                        spotted.put(b.id(), System.currentTimeMillis());
                        double dx = b.x() - post.getX();
                        double dz = b.z() - post.getZ();
                        int azimuth = Math.floorMod(Math.round((float)Math.toDegrees(Math.atan2(dx, -dz))), 360);
                        add(now.post(), tr("new", name(b), Math.round(Math.sqrt(dx * dx + dz * dz)), String.format("%03d", azimuth)), -1, "end");
                        alarm = true;
                    }
                }

                for (AirPicturePayload.Blip bx : before.blips()) {
                    if (!is.contains(bx.id())) {
                        spotted.remove(bx.id());
                        AirPicturePayload.Gone why = now.gone().stream().filter(g -> g.id() == bx.id()).findFirst().orElse(null);
                        if (why == null) {
                            add(
                                now.post(),
                                tr(bx.own() ? "gone_own" : "gone", bx.own() ? Component.translatable("screen.irondrone.tablet.short." + bx.type()) : name(bx)),
                                -4934476,
                                "end"
                            );
                        } else if (why.cause() == 1) {
                            add(now.post(), tr("hit", name(bx)), -592138, "cross");
                        } else {
                            AirPicturePayload.Unit by = before.units().stream().filter(ux -> ux.id() == why.by()).findFirst().orElse(null);
                            add(now.post(), by != null ? tr("down_by", unitName(before, by), name(bx)) : tr("down", name(bx)), -2697514, "check");
                        }
                    }
                }

                Map<Integer, AirPicturePayload.Unit> units = new HashMap<>();
                before.units().forEach(ux -> units.put(ux.id(), ux));

                for (AirPicturePayload.Unit u : now.units()) {
                    AirPicturePayload.Unit w = units.get(u.id());
                    if (w != null) {
                        if (w.status() != 2 && u.status() == 2) {
                            add(now.post(), tr("lost", unitName(now, u)), -1, "close");
                        } else if (w.ammo() > 0 && u.ammo() == 0) {
                            add(now.post(), tr("empty", unitName(now, u)), -592138, "ammo");
                        }
                    }
                }

                long t = System.currentTimeMillis();
                if (alarm && t - lastAlarm > 1500L) {
                    lastAlarm = t;
                    SoundManager sounds = Minecraft.getInstance().getSoundManager();
                    sounds.play(SimpleSoundInstance.forUI((SoundEvent)SoundEvents.NOTE_BLOCK_BIT.value(), 1.5F, 0.8F));
                    sounds.playDelayed(SimpleSoundInstance.forUI((SoundEvent)SoundEvents.NOTE_BLOCK_BIT.value(), 1.5F, 0.8F), 4);
                }
            }
        }
    }

    static void course(int post, AirPicturePayload.Blip b) {
        add(post, tr("course", name(b)), -4934476, "waypoint");
    }

    private static void add(int post, Component text, int color, String icon) {
        Deque<ConsoleLog.Entry> log = logs.computeIfAbsent(post, p -> new ArrayDeque<>());
        log.addLast(new ConsoleLog.Entry(LocalTime.now().format(CLOCK), text, color, icon));

        while (log.size() > 40) {
            log.removeFirst();
        }
    }

    private static Component name(AirPicturePayload.Blip b) {
        Component kind = Component.translatable("screen.irondrone.tablet.short." + b.type());
        return (Component)(b.own() ? Component.translatable("screen.irondrone.console.log.own", new Object[]{kind}) : kind);
    }

    private static Component unitName(AirPicturePayload p, AirPicturePayload.Unit u) {
        return Component.translatable(
            "screen.irondrone.console.unit.name", new Object[]{Component.translatable(AirDefence.nameKey(u.kind())), p.units().indexOf(u) + 1}
        );
    }

    private static Component tr(String key, Object... args) {
        return Component.translatable("screen.irondrone.console.log." + key, args);
    }

    public record Entry(String time, Component text, int color, String icon) {
    }
}
