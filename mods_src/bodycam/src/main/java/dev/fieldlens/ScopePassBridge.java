package dev.fieldlens;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;

public final class ScopePassBridge {
    private static BooleanSupplier aperturePolicy = () -> true;
    private static BooleanSupplier precisionView = () -> false;
    private static BooleanSupplier inlineReusePolicy = () -> true;
    private static volatile int selectedOcular = -1;
    private static volatile int preferredOcular = -1;
    private static final float DEFAULT_APERTURE_SCALE = 0.97F;
    private static float apertureScale = 0.97F;
    private static float apertureTrim = 1.0F;
    private static final int RIM_DIRECTIONS = 24;
    private static final float[] RIM_X = new float[24];
    private static final float[] RIM_Y = new float[24];
    private static final float[] rimSupport = new float[24];
    private static boolean rimReady;
    private static boolean closedRimExtension;
    private static boolean standaloneSight;
    private static ScopePassBridge.GlassRadius glassRadius;
    private static List<Boolean> scopeOculars;
    private static final OptionalBooleanQuery SECONDARY;
    private static final OptionalBooleanQuery OWNER;

    public static void aperturePolicy(BooleanSupplier policy) {
        aperturePolicy = Objects.requireNonNull(policy);
    }

    public static void precisionView(BooleanSupplier policy) {
        precisionView = Objects.requireNonNull(policy);
    }

    public static boolean precisionView() {
        return precisionView.getAsBoolean();
    }

    public static void inlineReusePolicy(BooleanSupplier policy) {
        inlineReusePolicy = Objects.requireNonNull(policy);
    }

    public static boolean canReuseInlineProjection() {
        return inlineReusePolicy.getAsBoolean();
    }

    public static void beginFrame() {
        preferredOcular = -1;
        selectedOcular = -1;
        scopeOculars = List.of();
        apertureScale = 0.97F;
        apertureTrim = 1.0F;
        rimReady = false;
        closedRimExtension = false;
        standaloneSight = false;
        endGlass();
    }

    public static void selectedOcular(int index) {
        if (!secondary()) {
            selectedOcular = index;
        }
    }

    public static void preferredOcular(int index) {
        if (!secondary()) {
            preferredOcular = index;
        }
    }

    public static void apertureScale(float scale) {
        if (!secondary()) {
            apertureScale = scale;
        }
    }

    public static float apertureScale() {
        return apertureScale;
    }

    public static void apertureTrim(float scale) {
        if (!secondary()) {
            apertureTrim = scale;
        }
    }

    public static float apertureTrim() {
        return apertureTrim;
    }

    public static void closedRimExtension(boolean disabled) {
        closedRimExtension = disabled;
    }

    public static boolean skipsClosedRimExtension() {
        return closedRimExtension;
    }

    public static void standaloneSight(boolean sight) {
        standaloneSight = sight;
    }

    public static void beginGlass(ScopePassBridge.GlassRadius measure) {
        glassRadius = measure;
    }

    public static void endGlass() {
        glassRadius = null;
    }

    public static float glassRadius(Object ocular, float x, float y) {
        return glassRadius == null ? 0.0F : glassRadius.measure(ocular, x, y);
    }

    public static void beginRim() {
        rimReady = false;
        Arrays.fill(rimSupport, Float.NEGATIVE_INFINITY);
    }

    public static void rimPoint(float x, float y) {
        if (Float.isFinite(x) && Float.isFinite(y)) {
            for (int i = 0; i < 24; i++) {
                rimSupport[i] = Math.max(rimSupport[i], x * RIM_X[i] + y * RIM_Y[i]);
            }

            rimReady = true;
        }
    }

    public static float fittedRadius(float x, float y, float opening, float nativeRadius, float measuredGlass) {
        if (Float.isFinite(measuredGlass) && measuredGlass > 1.0F) {
            float arcAllowance = Math.max(0.35F, measuredGlass * 0.006F);
            float glassLimit = measuredGlass - arcAllowance;
            opening = Math.min(opening, glassLimit);
            float radius = Math.min(opening * 1.01F, glassLimit);
            if (!rimReady) {
                return radius;
            } else {
                float outer = Float.POSITIVE_INFINITY;

                for (int i = 0; i < 24; i++) {
                    outer = Math.min(outer, rimSupport[i] - x * RIM_X[i] - y * RIM_Y[i]);
                }

                return Float.isFinite(outer) && outer > 0.75F ? Math.min(radius, outer - 0.75F) : radius;
            }
        } else if (!rimReady) {
            return Math.min(opening, nativeRadius) * apertureScale();
        } else {
            float outer = Float.POSITIVE_INFINITY;

            for (int i = 0; i < 24; i++) {
                outer = Math.min(outer, rimSupport[i] - x * RIM_X[i] - y * RIM_Y[i]);
            }

            if (Float.isFinite(outer) && !(outer <= 0.0F)) {
                float safeOuter = outer - Math.max(0.75F, outer * 0.004F);
                return safeOuter > opening
                    ? Math.min(opening * 1.01F, opening + (safeOuter - opening) * 0.5F)
                    : Math.max(0.0F, Math.min(safeOuter, Math.min(opening, nativeRadius) * apertureScale()));
            } else {
                return Math.min(opening, nativeRadius) * apertureScale();
            }
        }
    }

    public static void ocularKinds(List<Boolean> kinds) {
        if (!secondary()) {
            scopeOculars = kinds;
        }
    }

    public static int resolveOcular(int fallback) {
        return preferredOcular >= 0 && scopeOculars.size() > 1 && preferredOcular < scopeOculars.size() ? preferredOcular : fallback;
    }

    public static boolean reflexView() {
        int index = resolveOcular(-1);
        return standaloneSight || index >= 0 && !scopeOculars.get(index) && scopeOculars.contains(Boolean.TRUE);
    }

    public static boolean acceptsAperture(int reference) {
        if (!magnifiedPassAllowed()) {
            return false;
        } else {
            int selected = resolveOcular(selectedOcular);
            if (selected < 0) {
                return true;
            } else {
                int ocular = selected + 1;
                return reference == ocular || reference == (~ocular & 0xFF);
            }
        }
    }

    public static boolean magnifiedPassAllowed() {
        return aperturePolicy.getAsBoolean() && !reflexView();
    }

    private static OptionalBooleanQuery find(String name) {
        return OptionalBooleanQuery.find(
            ScopePassBridge.class.getClassLoader(),
            "com.raiiiden.taczso.PipScopeRenderer",
            name,
            true,
            problem -> FieldLens.LOG.warn("Scope Overhaul query failed: {}; retaining native optics until restart", name, problem)
        );
    }

    public static boolean installed() {
        return SECONDARY.available();
    }

    public static boolean ownsOptics() {
        return OWNER.get();
    }

    public static boolean secondary() {
        return SECONDARY.get();
    }

    static {
        for (int i = 0; i < 24; i++) {
            double angle = (Math.PI * 2) * i / 24.0;
            RIM_X[i] = (float)Math.cos(angle);
            RIM_Y[i] = (float)Math.sin(angle);
        }

        scopeOculars = List.of();
        SECONDARY = find("isRenderingPip");
        OWNER = find("isPipTakingMagnification");
    }

    @FunctionalInterface
    public interface GlassRadius {
        float measure(Object var1, float var2, float var3);
    }
}
