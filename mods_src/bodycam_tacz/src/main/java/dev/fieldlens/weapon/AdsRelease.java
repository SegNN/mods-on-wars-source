package dev.fieldlens.weapon;

final class AdsRelease {
    private double value;
    private boolean ready;

    void reset() {
        this.ready = false;
    }

    void advance(double nativeProgress, double dt, double duration) {
        double target = Math.max(0.0, Math.min(1.0, nativeProgress));
        if (this.ready && !(target >= this.value)) {
            this.value = Math.max(target, this.value - Math.max(0.0, Math.min(0.05, dt)) / duration);
        } else {
            this.value = target;
            this.ready = true;
        }
    }

    float sample(float nativeProgress) {
        return this.ready ? (float)this.value : nativeProgress;
    }
}
