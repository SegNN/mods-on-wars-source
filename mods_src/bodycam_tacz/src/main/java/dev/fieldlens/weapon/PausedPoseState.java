package dev.fieldlens.weapon;

public final class PausedPoseState {
    private double ads;
    private float partial;
    private boolean hasAds;
    private boolean hasPartial;

    public void reset() {
        this.hasAds = this.hasPartial = false;
    }

    public double ads(double value, boolean paused) {
        if (!paused || !this.hasAds) {
            this.ads = Double.isFinite(value) ? Math.max(0.0, Math.min(1.0, value)) : 0.0;
            this.hasAds = true;
        }

        return this.ads;
    }

    public float partial(float value, boolean paused) {
        if (!paused || !this.hasPartial) {
            this.partial = Float.isFinite(value) ? Math.max(0.0F, Math.min(1.0F, value)) : 0.0F;
            this.hasPartial = true;
        }

        return this.partial;
    }
}
