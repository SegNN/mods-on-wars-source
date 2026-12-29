package dev.fieldlens.weapon;

import java.util.Locale;

public final class ActionPoseBlend {
    private double tail;
    private double returnTime = 0.18;

    public void reset() {
        this.tail = 0.0;
        this.returnTime = 0.18;
    }

    public float update(boolean action, double dt) {
        dt = Math.max(0.0, Math.min(0.05, dt));
        if (action) {
            this.tail = 0.1;
            this.returnTime = 0.0;
            return 0.0F;
        } else {
            double wait = Math.min(this.tail, dt);
            this.tail -= wait;
            dt -= wait;
            if (this.tail > 1.0E-8) {
                return 0.0F;
            } else {
                this.returnTime = Math.min(0.18, this.returnTime + dt);
                double t = this.returnTime / 0.18;
                return (float)(t * t * t * (t * (t * 6.0 - 15.0) + 10.0));
            }
        }
    }

    public static boolean actionClip(String clip) {
        if (clip == null) {
            return false;
        } else {
            String name = clip.toLowerCase(Locale.ROOT);
            return name.contains("reload")
                || name.contains("inspect")
                || name.contains("melee")
                || name.contains("unload")
                || name.contains("put_away")
                || name.equals("draw")
                || name.endsWith(".draw")
                || name.startsWith("draw_")
                || name.equals("bolt")
                || name.endsWith(".bolt")
                || name.startsWith("bolt_") && !name.contains("caught");
        }
    }

    public static boolean actionTrack(String clip, boolean running, boolean transitioning, String next) {
        return (running || transitioning) && actionClip(clip) || transitioning && actionClip(next);
    }
}
