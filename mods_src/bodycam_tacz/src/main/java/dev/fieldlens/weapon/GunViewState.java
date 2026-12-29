package dev.fieldlens.weapon;

import com.tacz.guns.client.animation.screen.RefitTransform;

public final class GunViewState {
    public static boolean customizing() {
        return RefitTransform.getOpeningProgress() > 1.0E-4;
    }

    public static float poseWeight() {
        float t = Math.max(0.0F, Math.min(1.0F, RefitTransform.getOpeningProgress()));
        return 1.0F - t * t * (3.0F - 2.0F * t);
    }
}
