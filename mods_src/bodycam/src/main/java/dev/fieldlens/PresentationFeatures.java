package dev.fieldlens;

public final class PresentationFeatures {
    public static final boolean EXPERIMENTAL = PresentationFeatures.class.getResource("/fieldlens-experimental-presentation") != null;

    private PresentationFeatures() {
    }

    public static double signalGlitch() {
        return EXPERIMENTAL ? FieldLens.settings().signalGlitch : 0.0;
    }
}
