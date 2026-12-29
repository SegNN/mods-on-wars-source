package dev.fieldlens.weapon.compat;

import java.lang.ref.WeakReference;

public final class ReloadStartLatch {
    private WeakReference<Object> owner = new WeakReference<>(null);
    private long started;
    private boolean active;

    public void begin(Object player, long now) {
        this.owner = new WeakReference<>(player);
        this.started = now;
        this.active = player != null;
    }

    public boolean pending(Object player, long now) {
        if (!this.active) {
            return false;
        } else if (player != null && this.owner.get() == player && now - this.started >= 0L && now - this.started < 250000000L) {
            return true;
        } else {
            this.clear();
            return false;
        }
    }

    public void clear() {
        this.owner.clear();
        this.active = false;
    }
}
