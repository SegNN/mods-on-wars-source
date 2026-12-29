package dev.fieldlens;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Objects;
import net.minecraft.client.Camera;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

public final class WeaponDynamicsBridge {
    private static final WeaponDynamicsBridge.Provider NONE = new WeaponDynamicsBridge.Provider() {};
    private static WeaponDynamicsBridge.Provider provider = NONE;

    public static void install(WeaponDynamicsBridge.Provider extension) {
        provider = Objects.requireNonNull(extension);
    }

    public static boolean installed() {
        return provider != NONE;
    }

    public static boolean holdingGun() {
        return provider.holdingGun();
    }

    public static boolean aiming() {
        return provider.aiming();
    }

    public static double adsWeight() {
        return provider.adsWeight();
    }

    public static boolean independentAim() {
        return provider.independentAim();
    }

    public static boolean cleanScope() {
        return provider.cleanScope();
    }

    public static boolean interferenceEnabled() {
        return FieldLens.config.interferenceEnabled && provider.interferenceEnabled();
    }

    public static Component lightKey() {
        return provider.lightKey();
    }

    public static boolean nativeWeaponView() {
        return provider.nativeWeaponView();
    }

    public static boolean lightActive() {
        return provider.lightActive();
    }

    public static void renderLight(int color, int depth, int width, int height) {
        provider.renderLight(color, depth, width, height);
    }

    public static void closeLight() {
        provider.closeLight();
    }

    public static void settings(Screen parent) {
        provider.settings(parent);
    }

    public static void handPose(PoseStack pose, Camera camera, float partial) {
        provider.handPose(pose, camera, partial);
    }

    public static MotionModel.Pose update(Vec3 eye, float yaw, float pitch, double dt, MotionModel.Pose pose) {
        MotionModel.Pose result = provider.update(eye, yaw, pitch, dt, pose);
        if (provider.ownsCameraPose()) {
            return result;
        } else {
            double hip = 1.0 - GunCompatibility.adsWeight();
            return new MotionModel.Pose(result.pitch() * hip, result.yaw() * hip, result.roll() * hip, result.vertical() * hip, result.lateral() * hip);
        }
    }

    public interface Provider {
        default boolean holdingGun() {
            return false;
        }

        default boolean aiming() {
            return false;
        }

        default double adsWeight() {
            return 0.0;
        }

        default boolean independentAim() {
            return false;
        }

        default boolean ownsCameraPose() {
            return false;
        }

        default MotionModel.Pose update(Vec3 eye, float yaw, float pitch, double dt, MotionModel.Pose pose) {
            return pose;
        }

        default void handPose(PoseStack pose, Camera camera, float partial) {
        }

        default void settings(Screen parent) {
        }

        default boolean cleanScope() {
            return false;
        }

        default boolean interferenceEnabled() {
            return true;
        }

        default Component lightKey() {
            return Component.literal("K");
        }

        default boolean nativeWeaponView() {
            return false;
        }

        default boolean lightActive() {
            return false;
        }

        default void renderLight(int color, int depth, int width, int height) {
        }

        default void closeLight() {
        }
    }
}
