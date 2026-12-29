package dev.fieldlens;

public final class SignalSequence {
    private SignalSequence.Phase phase = SignalSequence.Phase.IDLE;
    private Object session;
    private long started;
    private long requested;
    private long connected;

    public SignalSequence.Phase phase() {
        return this.phase;
    }

    public long elapsed(long now) {
        return Math.max(0L, now - this.started);
    }

    public long connectedElapsed(long now) {
        return Math.max(0L, now - this.connected);
    }

    public void clear() {
        this.phase = SignalSequence.Phase.IDLE;
        this.session = null;
        this.started = this.requested = this.connected = 0L;
    }

    public void lost(Object connection, long now) {
        if (connection == null) {
            this.clear();
        } else if (this.session != connection || this.phase != SignalSequence.Phase.DISCONNECTED && this.phase != SignalSequence.Phase.RECONNECTING) {
            this.session = connection;
            this.phase = SignalSequence.Phase.DISCONNECTED;
            this.started = now;
            this.requested = this.connected = 0L;
        }
    }

    public boolean request(Object connection, long now) {
        if (this.phase == SignalSequence.Phase.DISCONNECTED && connection == this.session) {
            this.phase = SignalSequence.Phase.RECONNECTING;
            this.requested = now;
            return true;
        } else {
            return false;
        }
    }

    public void observe(Object connection, boolean enabled, boolean world, boolean alive, boolean ready, long now) {
        if (enabled && connection != null && (this.session == null || this.session == connection)) {
            if (!world) {
                if (this.phase != SignalSequence.Phase.IDLE && now - Math.max(this.started, this.requested) > 20000000000L) {
                    this.clear();
                }
            } else {
                if (this.phase == SignalSequence.Phase.RECONNECTING && now - this.requested > 20000000000L) {
                    if (alive) {
                        this.clear();
                        return;
                    }

                    this.phase = SignalSequence.Phase.DISCONNECTED;
                    this.started = now;
                    this.requested = 0L;
                }

                if (!alive) {
                    if (this.phase == SignalSequence.Phase.IDLE || this.phase == SignalSequence.Phase.CONNECTED) {
                        this.lost(connection, now);
                    }
                } else {
                    if (ready && (this.phase == SignalSequence.Phase.DISCONNECTED || this.phase == SignalSequence.Phase.RECONNECTING)) {
                        this.phase = SignalSequence.Phase.CONNECTED;
                        this.connected = now;
                    }

                    if (this.phase == SignalSequence.Phase.CONNECTED && now - this.connected >= 550000000L) {
                        this.clear();
                    }
                }
            }
        } else {
            this.clear();
        }
    }

    public static enum Phase {
        IDLE,
        DISCONNECTED,
        RECONNECTING,
        CONNECTED;
    }
}
