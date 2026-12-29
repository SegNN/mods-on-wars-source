package dev.fieldlens.weapon;

public final class FlashPulsePool {
    public static final int CAPACITY = 4;
    public static final long LIFETIME = 70000000L;
    private final FlashPulsePool.Pulse[] pulses = new FlashPulsePool.Pulse[4];

    public FlashPulsePool() {
        for (int i = 0; i < 4; i++) {
            this.pulses[i] = new FlashPulsePool.Pulse();
        }
    }

    public void clear() {
        for (FlashPulsePool.Pulse pulse : this.pulses) {
            pulse.used = false;
        }
    }

    public FlashPulsePool.Pulse get(int i) {
        return this.pulses[i];
    }

    public void fire(int actor, double x, double y, double z, long now) {
        if (Double.isFinite(x + y + z)) {
            FlashPulsePool.Pulse slot = null;

            for (FlashPulsePool.Pulse p : this.pulses) {
                if (p.used && p.actor == actor) {
                    slot = p;
                    break;
                }
            }

            if (slot == null) {
                for (FlashPulsePool.Pulse px : this.pulses) {
                    if (!px.used || px.energy(now) == 0.0F) {
                        slot = px;
                        break;
                    }
                }
            }

            if (slot == null) {
                slot = this.pulses[0];

                for (FlashPulsePool.Pulse pxx : this.pulses) {
                    if (pxx.start < slot.start) {
                        slot = pxx;
                    }
                }
            }

            slot.actor = actor;
            slot.x = x;
            slot.y = y;
            slot.z = z;
            slot.start = now;
            slot.used = true;
        }
    }

    public boolean active(long now) {
        boolean any = false;

        for (FlashPulsePool.Pulse p : this.pulses) {
            if (p.used) {
                if (p.energy(now) == 0.0F) {
                    p.used = false;
                } else {
                    any = true;
                }
            }
        }

        return any;
    }

    public static final class Pulse {
        public int actor;
        public double x;
        public double y;
        public double z;
        public long start;
        public boolean used;

        public float energy(long now) {
            double t = Math.max(0.0, (now - this.start) / 7.0E7);
            return t >= 1.0 ? 0.0F : (float)((1.0 - t) * (1.0 - t));
        }
    }
}
