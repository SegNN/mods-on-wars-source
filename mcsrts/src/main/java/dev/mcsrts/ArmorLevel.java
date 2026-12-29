package dev.mcsrts;

import java.util.Locale;

public enum ArmorLevel {
    NONE,
    LIGHT,
    FULL;

    public final String key;

    ArmorLevel() {
        this.key = this.name().toLowerCase(Locale.ROOT);
    }

    public static ArmorLevel named(String name, ArmorLevel fallback) {
        for (ArmorLevel level : values()) {
            if (level.name().equals(name)) {
                return level;
            }
        }
        return fallback;
    }
}
