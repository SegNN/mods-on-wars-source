package dev.fieldlens.weapon;

import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import dev.fieldlens.FieldLens;
import net.minecraft.client.Minecraft;

public final class GunPresentation {
    private static final PausedPoseState state = new PausedPoseState();
    private static final AdsRelease exit = new AdsRelease();
    private static Object player;
    private static Object level;

    private static void session() {
        Minecraft mc = Minecraft.getInstance();
        if (player != mc.player || level != mc.level) {
            state.reset();
            exit.reset();
            player = mc.player;
            level = mc.level;
        }
    }

    public static float partial(float value) {
        session();
        return state.partial(value, Minecraft.getInstance().isPaused());
    }

    static void updateAds(double dt, boolean reset) {
        session();
        Minecraft mc = Minecraft.getInstance();
        boolean active = FieldLens.active() && TaczCompatibility.holdingGun();
        if (reset || !active) {
            exit.reset();
        }

        if (active) {
            float progress = IClientPlayerGunOperator.fromLocalPlayer(mc.player).getClientAimingProgress(mc.getFrameTime());
            exit.advance(state.ads(progress, mc.isPaused()), dt, Math.max(0.1, Math.min(0.3, ExperimentalAim.config.trueCam.adsTransition * 2.0)));
        }
    }

    static float cachedAds() {
        session();
        return exit.sample(Float.NaN);
    }

    public static float renderAds(float nativeProgress) {
        session();
        return FieldLens.active() ? exit.sample(nativeProgress) : nativeProgress;
    }
}
