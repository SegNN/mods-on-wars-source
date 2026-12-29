package dev.fieldlens.weapon;

public final class NativeActionPhase {
    private NativeActionPhase() {
    }

    public static float readiness(String from, boolean running, boolean transitioning, String to, double progress) {
        boolean a = ActionPoseBlend.actionClip(from);
        boolean b = ActionPoseBlend.actionClip(to);
        if (transitioning) {
            if (!a && !b) {
                return Float.NaN;
            } else {
                double t = Double.isFinite(progress) ? Math.max(0.0, Math.min(1.0, progress)) : 0.0;
                float blend = (float)(1.0 - Math.pow(1.0 - t, 3.0));
                return a ? (b ? 0.0F : blend) : 1.0F - blend;
            }
        } else {
            return a && running ? 0.0F : Float.NaN;
        }
    }

    public static float resolve(boolean active, float nativePhase) {
        return Float.isFinite(nativePhase) ? nativePhase : (active ? 0.0F : 1.0F);
    }

    public static final class Gate {
        private boolean completed;
        private boolean wasActive;
        private boolean exiting;

        public void reset() {
            this.completed = this.wasActive = this.exiting = false;
        }

        public float update(boolean active, float phase) {
            return this.update(active, phase, false);
        }

        public float update(boolean active, float phase, boolean nativeExit) {
            if (active && !this.wasActive) {
                this.completed = false;
                this.exiting = false;
            }

            this.wasActive = active;
            if (Float.isFinite(phase)) {
                this.exiting = nativeExit;
                if (phase < 0.99999F) {
                    this.completed = false;
                } else {
                    this.completed = true;
                }

                return phase;
            } else {
                return !this.completed && !this.exiting ? (active ? 0.0F : 1.0F) : 1.0F;
            }
        }
    }
}
