package dev.fieldlens;

public record MotionContext(boolean water, boolean submerged, boolean swimming, boolean climbing, int hurtTicks) {
    public static final MotionContext NONE = new MotionContext(false, false, false, false, 0);
}
