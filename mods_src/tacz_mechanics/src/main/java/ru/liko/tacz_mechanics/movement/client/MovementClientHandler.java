package ru.liko.tacz_mechanics.movement.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.InputEvent.Key;
import net.minecraftforge.client.event.RenderPlayerEvent.Pre;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import ru.liko.tacz_mechanics.Config;
import ru.liko.tacz_mechanics.mixin.movement.EntityDimensionsAccessor;
import ru.liko.tacz_mechanics.movement.MovementStateManager;
import ru.liko.tacz_mechanics.movement.PlayerState;
import ru.liko.tacz_mechanics.movement.network.MovementNetworkHandler;

@EventBusSubscriber(
    modid = "tacz_mechanics",
    value = {Dist.CLIENT},
    bus = Bus.FORGE
)
public class MovementClientHandler {
    private static PlayerState clientState = new PlayerState();
    private static int lastSentCode = 0;
    private static Vec3 slideDirection = Vec3.ZERO;
    private static double slideAmplifier = 0.0;
    private static double slideCharging = 0.0;
    public static double cameraOffsetY = 0.0;
    public static float cameraProbeOffset = 0.0F;
    private static long lastSyncTime = System.currentTimeMillis();
    private static boolean sitKeyLock = false;
    private static boolean crawlKeyLock = false;
    private static boolean probeKeyLock = false;
    public static int crawlingMousePosXMove = 0;

    public static PlayerState getClientState() {
        return clientState;
    }

    public static PlayerState getStateForPlayer(Player player) {
        Minecraft mc = Minecraft.getInstance();
        return player == mc.player ? clientState : MovementStateManager.get(player.getUUID());
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent event) {
        if (event.phase == Phase.END) {
            if (Config.Movement.enabled) {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player != null && mc.level != null) {
                    clientState.updateOffset();
                    if (mc.player.isSprinting() && !clientState.isSitting()) {
                        slideCharging += 0.05;
                        slideCharging = Math.min(slideCharging, 1.0);
                    } else {
                        slideCharging = 0.0;
                    }

                    if (slideAmplifier > 0.0 && clientState.isSitting()) {
                        applySlideMovement(mc.player);
                    }

                    updateClientDimensions(mc.player);
                    syncStateToServer();
                } else {
                    resetState();
                }
            }
        }
    }

    @SubscribeEvent
    public static void onKeyInput(Key event) {
        if (Config.Movement.enabled) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.screen == null) {
                handleSitInput(mc, event);
                handleCrawlInput(mc, event);
                handleLeanInput(mc, event);
            }
        }
    }

    private static void handleSitInput(Minecraft mc, Key event) {
    }

    private static void handleCrawlInput(Minecraft mc, Key event) {
    }

    private static void handleLeanInput(Minecraft mc, Key event) {
        KeyMapping leftLean = MovementKeyBindings.LEAN_LEFT_KEY;
        KeyMapping rightLean = MovementKeyBindings.LEAN_RIGHT_KEY;
        if (clientState.canProbe()) {
            if (leftLean.isDown() && !probeKeyLock) {
                probeKeyLock = true;
                if (clientState.getProbe() != -1) {
                    clientState.leftProbe();
                } else {
                    clientState.resetProbe();
                }
            }

            if (rightLean.isDown() && !probeKeyLock) {
                probeKeyLock = true;
                if (clientState.getProbe() != 1) {
                    clientState.rightProbe();
                } else {
                    clientState.resetProbe();
                }
            }

            if (!leftLean.isDown() && !rightLean.isDown()) {
                probeKeyLock = false;
                if (!Config.Movement.leanAutoHold && clientState.getProbe() != 0) {
                    clientState.resetProbe();
                }
            }
        }
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (Config.Movement.enabled) {
            if (clientState.isSitting()) {
                event.getInput().forwardImpulse *= 0.3F;
                event.getInput().leftImpulse *= 0.3F;
                if (event.getInput().jumping) {
                    slideAmplifier = 0.0;
                }
            }

            if (clientState.isCrawling()) {
                event.getInput().forwardImpulse *= 0.4F;
                event.getInput().leftImpulse *= 0.4F;
                if (event.getInput().jumping) {
                    event.getInput().jumping = false;
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.player != null && canFitInHeight(mc.player, 1.8F)) {
                        clientState.disableCrawling();
                    }
                }
            }

            if (clientState.getProbe() != 0) {
                event.getInput().forwardImpulse *= 0.9F;
                event.getInput().leftImpulse *= 0.9F;
            }
        }
    }

    @SubscribeEvent
    public static void onCameraSetup(ComputeCameraAngles event) {
        if (Config.Movement.enabled) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                double amplifier = (System.currentTimeMillis() - lastSyncTime) * 0.06;
                lastSyncTime = System.currentTimeMillis();
                double speed = 0.05;
                if (clientState.getProbe() == -1) {
                    if (cameraProbeOffset > -1.0F) {
                        cameraProbeOffset = (float)(cameraProbeOffset - speed * amplifier);
                    }

                    if (cameraProbeOffset < -1.0F) {
                        cameraProbeOffset = -1.0F;
                    }
                } else if (clientState.getProbe() == 1) {
                    if (cameraProbeOffset < 1.0F) {
                        cameraProbeOffset = (float)(cameraProbeOffset + speed * amplifier);
                    }

                    if (cameraProbeOffset > 1.0F) {
                        cameraProbeOffset = 1.0F;
                    }
                } else if (Math.abs(cameraProbeOffset) <= speed * amplifier) {
                    cameraProbeOffset = 0.0F;
                } else if (cameraProbeOffset < 0.0F) {
                    cameraProbeOffset = (float)(cameraProbeOffset + speed * amplifier);
                } else if (cameraProbeOffset > 0.0F) {
                    cameraProbeOffset = (float)(cameraProbeOffset - speed * amplifier);
                }

                float roll = event.getRoll();
                event.setRoll(roll + 10.0F * cameraProbeOffset);
            }
        }
    }

    private static void applySlideMovement(LocalPlayer player) {
        double var10001 = slideDirection.x * slideAmplifier * 0.8;
        double var10003 = slideDirection.z * slideAmplifier;
        player.setDeltaMovement(var10001, player.getDeltaMovement().y, var10003 * 0.8);
        slideAmplifier -= 0.1;
        if (slideAmplifier <= 0.0) {
            slideAmplifier = 0.0;
            if (!Config.Movement.sitAutoHold) {
                clientState.disableSit();
            }
        }
    }

    private static void updateClientDimensions(LocalPlayer player) {
        MovementStateManager.updateState(player.getUUID(), clientState.writeCode());
        EntityDimensions newDims = clientState.getCustomDimensions();
        if (newDims != null) {
            float newEyeHeight = clientState.getCustomEyeHeight();
            ((EntityDimensionsAccessor)player).tacz$setDimensions(newDims);
            ((EntityDimensionsAccessor)player).tacz$setEyeHeight(newEyeHeight);
            player.setPos(player.getX(), player.getY(), player.getZ());
        } else {
            player.refreshDimensions();
        }
    }

    private static boolean canFitInHeight(Player player, float height) {
        float width = player.getBbWidth();
        AABB box = new AABB(
            player.getX() - width / 2.0F,
            player.getY(),
            player.getZ() - width / 2.0F,
            player.getX() + width / 2.0F,
            player.getY() + height,
            player.getZ() + width / 2.0F
        );
        return player.level().noCollision(player, box);
    }

    private static void syncStateToServer() {
        int code = clientState.writeCode();
        if (code != lastSentCode) {
            MovementNetworkHandler.sendStateToServer(code);
            lastSentCode = code;
        }
    }

    private static void resetState() {
        clientState.reset();
        slideAmplifier = 0.0;
        slideCharging = 0.0;
        cameraOffsetY = 0.0;
        cameraProbeOffset = 0.0F;
        lastSentCode = 0;
    }

    @SubscribeEvent
    public static void onRenderPlayerPre(Pre event) {
        if (Config.Movement.enabled) {
            Player player = event.getEntity();
            PlayerState state = getStateForPlayer(player);
            if (state != null) {
                PoseStack poseStack = event.getPoseStack();
                float yBodyRot = player.yBodyRot;
                float probeOffset = state.getProbeOffset();
                if (state.isSitting()) {
                    poseStack.translate(0.0, -0.5, 0.0);
                }

                if (state.isCrawling()) {
                    poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yBodyRot));
                    poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
                    poseStack.translate(0.0, -1.3, 0.1);
                    poseStack.translate(probeOffset * 0.4, 0.0, 0.0);
                    poseStack.mulPose(Axis.YP.rotationDegrees(-(180.0F - yBodyRot)));
                } else if (probeOffset != 0.0F) {
                    float partialTick = event.getPartialTick();
                    float headYaw = player.yHeadRotO + (player.yHeadRot - player.yHeadRotO) * partialTick;
                    float bodyYaw = player.yBodyRotO + (player.yBodyRot - player.yBodyRotO) * partialTick;
                    double headRadians = Math.toRadians(headYaw);
                    double offsetX = -probeOffset * 0.1 * Math.cos(headRadians);
                    double offsetZ = -probeOffset * 0.1 * Math.sin(headRadians);
                    poseStack.translate(offsetX, 0.0, offsetZ);
                    poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
                    poseStack.mulPose(Axis.ZP.rotationDegrees(probeOffset * -20.0F));
                    poseStack.mulPose(Axis.YP.rotationDegrees(-(180.0F - bodyYaw)));
                }
            }
        }
    }
}
