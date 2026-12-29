package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import com.irondrone.IronDrone;
import com.irondrone.entity.CannonAirDefence;
import com.irondrone.entity.GroundVehicle;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.StrelaMissileEntity;
import com.irondrone.entity.TechnicalEntity;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class ThermalSight {
    private static final ResourceLocation SHADER = IronDrone.id("shaders/post/thermal.json");
    public static final int SIGNATURE = -65281;
    public static final ResourceLocation BLANK = IronDrone.id("textures/entity/thermal_blank.png");
    public static final int FULL_BRIGHT = 15728880;
    public static final KeyMapping KEY = new KeyMapping("key.irondrone.thermal", Type.KEYSYM, 78, "key.categories.irondrone");
    private static boolean wanted;
    @Nullable
    private static PostChain loaded;
    private static final Vector3f SUN = new Vector3f(0.5F, 0.75F, 0.4F).normalize();

    private ThermalSight() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent event) -> event.register(KEY));
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerBelow(VanillaGuiLayers.CROSSHAIR, IronDrone.id("thermal"), ThermalSight::render));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> {
            if (event.getStage() == Stage.AFTER_LEVEL) {
                scene(event);
            }
        });
    }

    private static void scene(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (loaded != null && mc.gameRenderer.currentEffect() == loaded && mc.level != null) {
            RenderTarget main = mc.getMainRenderTarget();
            RenderTarget kept = loaded.getTempTarget("scene");
            boolean depth = kept != null
                && kept.useDepth
                && kept.width == main.width
                && kept.height == main.height
                && !main.isStencilEnabled()
                && !ShaderPacks.inUse();
            if (depth) {
                kept.copyDepthFrom(main);
                main.bindWrite(false);
            }

            Matrix4f projection = event.getProjectionMatrix();
            Matrix4f view = event.getModelViewMatrix();
            Vector3f up = view.transformDirection(new Vector3f(0.0F, 1.0F, 0.0F));
            Vector3f sun = view.transformDirection(new Vector3f(SUN));
            loaded.setUniform("Depth", depth ? 1.0F : 0.0F);
            loaded.setUniform("ProjA", projection.m22());
            loaded.setUniform("ProjB", projection.m32());
            loaded.setUniform("TanX", 1.0F / projection.m00());
            loaded.setUniform("TanY", 1.0F / projection.m11());
            loaded.setUniform("UpX", up.x);
            loaded.setUniform("UpY", up.y);
            loaded.setUniform("UpZ", up.z);
            loaded.setUniform("SunX", sun.x);
            loaded.setUniform("SunY", sun.y);
            loaded.setUniform("SunZ", sun.z);
            float night = 1.0F - Mth.clamp((mc.level.getSkyDarken(event.getPartialTick().getGameTimeDeltaPartialTick(true)) - 0.2F) / 0.8F, 0.0F, 1.0F);
            loaded.setUniform("Gain", 1.0F + 1.6F * night);
        }
    }

    static boolean atSight() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return false;
        } else {
            Entity v = player.getVehicle();
            return v instanceof CannonAirDefence && !(v instanceof TechnicalEntity) || OrionCameraView.active() || HornetFpvView.active();
        }
    }

    public static boolean active() {
        return wanted && atSight() || M2Scope.thermal();
    }

    static boolean wanted() {
        return wanted;
    }

    static void flip() {
        if (atSight()) {
            wanted = !wanted;
        }
    }

    public static boolean signature(Entity entity) {
        return on() && (entity instanceof GuidedMunition m && m.getState() != GuidedMunition.State.DETONATED || entity instanceof StrelaMissileEntity);
    }

    public static boolean on() {
        Minecraft mc = Minecraft.getInstance();
        return loaded != null && mc.gameRenderer.currentEffect() == loaded && active() && mc.options.getCameraType().isFirstPerson();
    }

    public static int marker(float heat) {
        int blue = Math.round(255.0F * (0.4F + 0.6F * Math.max(0.0F, Math.min(1.0F, heat))));
        return -65536 | blue;
    }

    public static boolean vehicleRunning(GroundVehicle v) {
        return v.controller() != null || Math.abs(v.groundSpeed()) > 0.02;
    }

    public static float vehicleHeat(GroundVehicle v) {
        return v.controller() == null && !(Math.abs(v.groundSpeed()) > 0.02) ? 0.12F : 0.5F;
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();

        while (KEY.consumeClick()) {
            if (atSight()) {
                wanted = !wanted;
            }
        }

        sync();
        if (!atSight()) {
            wanted = false;
        }
    }

    static void sync() {
        Minecraft mc = Minecraft.getInstance();
        boolean on = active() && mc.options.getCameraType().isFirstPerson();
        PostChain current = mc.gameRenderer.currentEffect();
        if (!on || current != null && current == loaded) {
            if (!on && loaded != null) {
                if (current == loaded) {
                    mc.gameRenderer.shutdownEffect();
                }

                loaded = null;
            }
        } else {
            mc.gameRenderer.loadEffect(SHADER);
            loaded = mc.gameRenderer.currentEffect();
        }
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (loaded != null && !mc.options.hideGui && M2Scope.ads() <= 0.0F) {
            g.drawString(mc.font, Component.translatable("hud.irondrone.thermal"), g.guiWidth() / 2 - 8, 8, -1511178, true);
        }
    }
}
