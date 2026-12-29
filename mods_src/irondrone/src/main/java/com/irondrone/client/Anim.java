package com.irondrone.client;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.Util;

public final class Anim {
    private static final Map<Object, Anim.Slot> VALUES = new HashMap<>();
    private static final Map<Object, Long> MARKS = new HashMap<>();
    private static long swept;

    private Anim() {
    }

    public static float toward(Object key, float target, float rate) {
        long now = Util.getMillis();
        sweep(now);
        Anim.Slot s = VALUES.get(key);
        if (s == null) {
            VALUES.put(key, new Anim.Slot(target, now));
            return target;
        } else {
            float dt = Math.min(0.1F, (float)(now - s.at) / 1000.0F);
            s.at = now;
            s.value = s.value + (target - s.value) * (1.0F - (float)Math.exp(-dt * rate));
            if (Math.abs(target - s.value) < 0.001F) {
                s.value = target;
            }

            return s.value;
        }
    }

    public static float toward(Object key, float target) {
        return toward(key, target, 14.0F);
    }

    public static void mark(Object key) {
        MARKS.put(key, Util.getMillis());
    }

    public static float since(Object key) {
        Long at = MARKS.get(key);
        return at == null ? 1000000.0F : (float)(Util.getMillis() - at) / 1000.0F;
    }

    public static float shown(Object key, float hold, float fade, float rise) {
        float a = since(key);
        if (a < rise) {
            return out(a / rise);
        } else {
            return a < hold ? 1.0F : 1.0F - out((a - hold) / fade);
        }
    }

    public static float out(float t) {
        t = Math.max(0.0F, Math.min(1.0F, t));
        float u = 1.0F - t;
        return 1.0F - u * u * u;
    }

    public static float back(float t) {
        t = Math.max(0.0F, Math.min(1.0F, t));
        float c1 = 1.4F;
        float c3 = c1 + 1.0F;
        float u = t - 1.0F;
        return 1.0F + c3 * u * u * u + c1 * u * u;
    }

    public static float pulse(float hz, float low) {
        double t = Util.getMillis() / 1000.0 * hz * Math.PI * 2.0;
        return low + (1.0F - low) * (0.5F + 0.5F * (float)Math.sin(t));
    }

    public static int mix(int a, int b, float t) {
        t = Math.max(0.0F, Math.min(1.0F, t));
        int r = 0;

        for (int sh = 0; sh < 32; sh += 8) {
            int ca = a >>> sh & 0xFF;
            int cb = b >>> sh & 0xFF;
            r |= Math.round(ca + (cb - ca) * t) << sh;
        }

        return r;
    }

    private static void sweep(long now) {
        if (now - swept >= 5000L) {
            swept = now;
            Iterator<Anim.Slot> it = VALUES.values().iterator();

            while (it.hasNext()) {
                if (now - it.next().at > 10000L) {
                    it.remove();
                }
            }

            MARKS.values().removeIf(at -> now - at > 60000L);
        }
    }

    private static final class Slot {
        float value;
        long at;

        Slot(float value, long at) {
            this.value = value;
            this.at = at;
        }
    }
}
