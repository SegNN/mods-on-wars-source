package dev.mcsrts;

import java.util.Locale;

public enum Tactic {
    FRONTAL,
    AUTO,
    FLANK,
    PINCER,
    LINE,
    COVER,
    BOUND,
    BUILDING,
    WITHDRAW,
    SNEAK,
    BREAKTHROUGH,
    SPREAD;

    public final String key;

    Tactic() {
        this.key = this.name().toLowerCase(Locale.ROOT);
    }

    public static Tactic named(String name, Tactic fallback) {
        for (Tactic tactic : values()) {
            if (tactic.name().equals(name)) {
                return tactic;
            }
        }
        return fallback;
    }
}
