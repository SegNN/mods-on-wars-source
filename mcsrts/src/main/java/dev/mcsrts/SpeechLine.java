package dev.mcsrts;

public enum SpeechLine {
    CONTACT("contact", 4),
    UNDER_FIRE("under_fire", 4),
    HIT("hit", 4),
    COVER("cover", 3),
    MAN_DOWN("man_down", 3),
    ROGER("roger", 4),
    HEALING("healing", 3),
    BUILDING("building", 3),
    BUILT("built", 3),
    CAPTURING("capturing", 3),
    CAPTURED("captured", 3);

    public final String key;
    public final int variants;

    SpeechLine(String key, int variants) {
        this.key = key;
        this.variants = variants;
    }
}
