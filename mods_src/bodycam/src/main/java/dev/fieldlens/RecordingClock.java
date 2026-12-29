package dev.fieldlens;

final class RecordingClock {
    private Object scene;
    private Object player;
    private long previous;
    private double elapsed;
    private boolean running;

    void update(Object scene, Object player, boolean enabled, boolean paused, long now) {
        if (this.scene != scene || this.player != player || !enabled) {
            this.elapsed = 0.0;
            this.running = false;
        }

        if (this.running && enabled && !paused) {
            this.elapsed = this.elapsed + Math.max(0.0, (now - this.previous) * 1.0E-9);
        }

        this.scene = scene;
        this.player = player;
        this.previous = now;
        this.running = enabled && !paused;
    }

    long seconds() {
        return (long)Math.floor(this.elapsed + 1.0E-8);
    }
}
