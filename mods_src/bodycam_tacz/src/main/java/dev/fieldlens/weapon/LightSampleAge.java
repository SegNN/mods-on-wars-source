package dev.fieldlens.weapon;

public final class LightSampleAge {
    private LightSampleAge() {
    }

    public static boolean current(long captured, long display) {
        return captured >= 0L && display >= captured && display - captured <= 1L;
    }
}
