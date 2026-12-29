package dev.fieldlens.weapon;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.fieldlens.CameraAddons;
import dev.fieldlens.FieldLens;
import dev.fieldlens.GunCompatibility;
import dev.fieldlens.HelpScreen;
import dev.fieldlens.ModPresence;
import dev.fieldlens.ScopePassBridge;
import dev.fieldlens.WeaponDynamicsBridge;
import dev.fieldlens.CameraAddons.Page;
import dev.fieldlens.MotionModel.Pose;
import dev.fieldlens.WeaponDynamicsBridge.Provider;
import dev.fieldlens.weapon.compat.TaczApiLayout;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod("bodycam_weapon_dynamics")
public final class WeaponDynamics {
    public WeaponDynamics() {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> WeaponDynamics.Client::init);
    }

    private static class Client {
        static void init() {
            WeaponMountConfig.get();
            HelpScreen.registerAddonGuide("bodycam.help.weapons", 9);
            ScopePassBridge.precisionView(GunCompatibility::precisionView);
            ScopePassBridge.aperturePolicy(() -> TaczCompatibility.holdingGun() && TaczCompatibility.adsWeight() > 5.0E-4);
            if (TaczApiLayout.modern()) {
                ScopePassBridge.inlineReusePolicy(OpticFrameIdentity::matchesHeld);
            }

            WeaponDynamicsBridge.install(new Provider() {
                public boolean holdingGun() {
                    return TaczCompatibility.holdingGun();
                }

                public boolean aiming() {
                    return TaczCompatibility.aiming() && !GunActionState.busy();
                }

                public double adsWeight() {
                    return TaczCompatibility.adsWeight();
                }

                public boolean nativeWeaponView() {
                    return GunViewState.customizing();
                }

                public boolean lightActive() {
                    return BuiltinFlashlight.active();
                }

                public void renderLight(int color, int depth, int width, int height) {
                    BuiltinFlashlight.render(color, depth, width, height);
                }

                public void closeLight() {
                    BuiltinFlashlight.close();
                    ScopeOnlyZoom.close();
                }

                public boolean independentAim() {
                    return ExperimentalAim.mountEnabled();
                }

                public boolean ownsCameraPose() {
                    return true;
                }

                public boolean cleanScope() {
                    return !ScopeOverhaulCompat.installed() && FieldLens.active() && GunCompatibility.holdingGun() && GunCompatibility.precisionView();
                }

                public boolean interferenceEnabled() {
                    return true;
                }

                public Component lightKey() {
                    return FlashlightControl.TOGGLE.getTranslatedKeyMessage();
                }

                public Pose update(Vec3 eye, float yaw, float pitch, double dt, Pose pose) {
                    return ExperimentalAim.update(eye, yaw, pitch, dt, pose);
                }

                public void handPose(PoseStack pose, Camera camera, float partial) {
                    ExperimentalAim.handPose(pose, camera, partial);
                }

                public void settings(Screen parent) {
                    Minecraft.getInstance().setScreen(new ExperimentalSettingsScreen(parent));
                }
            });
            IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
            bus.addListener((RegisterClientReloadListenersEvent e) -> e.registerReloadListener((ResourceManagerReloadListener)manager -> WeaponParticles.clear()));
            bus.addListener(DecalBatch::register);
            FlashlightItems.register(bus);
            FlashlightControl.register(bus);
            CameraAddons.register(new Page("weapons", Component.translatable("bodycam.tab.weapons"), ExperimentalSettingsScreen::new));
            if (ModPresence.loaded("tacz")) {
                TaczLaserIntegration.register();
                MuzzleLight.register();
                SightEffects.register();
                WeaponParticles.register();
            }
        }
    }
}
