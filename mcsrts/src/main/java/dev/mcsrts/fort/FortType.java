package dev.mcsrts.fort;

public enum FortType {
    TRENCH("trench", true),
    DUGOUT("dugout", false),
    COMM("comm", true),
    SANDBAGS("sandbags", true),
    NEST("nest", false),
    WIRE("wire", true),
    DZOT("dzot", false),
    TOWER("tower", false),
    MEDPOST("medpost", false),
    OUTPOST("outpost", false);

    public final String key;
    public final boolean line;

    FortType(String key, boolean line) {
        this.key = key;
        this.line = line;
    }

    public boolean sunken() {
        return this == TRENCH || this == COMM || this == DUGOUT || this == DZOT;
    }

    public boolean roofed() {
        return this == DUGOUT || this == DZOT;
    }
}
