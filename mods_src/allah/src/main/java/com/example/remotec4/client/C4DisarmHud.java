package com.example.remotec4.client;

import com.example.remotec4.entity.C4ChargeEntity;
import com.example.remotec4.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
    modid = "allah",
    bus = Bus.FORGE,
    value = {Dist.CLIENT}
)
public final class C4DisarmHud {
    private static final ResourceLocation FONT = new ResourceLocation("allah", "disarm");
    private static final int HEARTBEAT_INTERVAL = 5;
    private static int activeChargeId = -1;
    private static int startedAtTick;
    private static int lastHeartbeatTick;
    private static ClientLevel observedLevel;

    private C4DisarmHud() {
    }

    @SubscribeEvent
    public static void onUse(InteractionKeyMappingTriggered event) {
        if (event.isUseItem()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && minecraft.options.keyShift.isDown() && findLookedCharge(minecraft) != null) {
                event.setSwingHand(false);
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent event) {
        if (event.phase == Phase.END) {
            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer player = minecraft.player;
            if (player != null && minecraft.level != null && minecraft.screen == null && !player.isSpectator()) {
                if (minecraft.level != observedLevel) {
                    stop();
                    observedLevel = minecraft.level;
                }

                C4ChargeEntity target = minecraft.options.keyShift.isDown() && minecraft.options.keyUse.isDown() ? findLookedCharge(minecraft) : null;
                if (target == null) {
                    stop();
                } else {
                    if (target.getId() != activeChargeId) {
                        stop();
                        activeChargeId = target.getId();
                        startedAtTick = player.tickCount;
                        lastHeartbeatTick = player.tickCount;
                        ModNetwork.sendDisarm(activeChargeId, true);
                    } else if (player.tickCount - lastHeartbeatTick >= 5) {
                        lastHeartbeatTick = player.tickCount;
                        ModNetwork.sendDisarm(activeChargeId, true);
                    }
                }
            } else {
                stop();
                observedLevel = minecraft.level;
            }
        }
    }

    @SubscribeEvent
    public static void onRenderHud(Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (activeChargeId >= 0 && player != null && minecraft.level != null && minecraft.screen == null && !minecraft.options.hideGui) {
            if (minecraft.level.getEntity(activeChargeId) instanceof C4ChargeEntity charge && charge.isAlive() && charge.isStuck()) {
                float elapsed = Mth.clamp(player.tickCount - startedAtTick + event.getPartialTick(), 0.0F, 100.0F);
                int seconds = Math.max(0, 5 - (int)(elapsed / 20.0F));
                float progress = elapsed / 100.0F;
                int centerX = event.getWindow().getGuiScaledWidth() / 2;
                int top = event.getWindow().getGuiScaledHeight() / 2 + 36;
                int left = centerX - 80;
                event.getGuiGraphics().fill(left, top, left + 160, top + 42, -1173350382);
                event.getGuiGraphics().fill(left, top, left + 160, top + 1, -9929644);
                Component title = Component.translatable("hud.allah.disarming", new Object[]{seconds}).withStyle(style -> style.withFont(FONT));
                int textX = centerX - minecraft.font.width(title) / 2;
                event.getGuiGraphics().drawString(minecraft.font, title, textX, top + 7, -1249319, false);
                int barLeft = left + 13;
                int barTop = top + 27;
                int barWidth = 134;
                event.getGuiGraphics().fill(barLeft - 1, barTop - 1, barLeft + barWidth + 1, barTop + 6, -10193580);
                event.getGuiGraphics().fill(barLeft, barTop, barLeft + barWidth, barTop + 5, -14998245);
                int filled = Mth.clamp(Math.round(barWidth * progress), 0, barWidth);
                if (filled > 0) {
                    event.getGuiGraphics().fill(barLeft, barTop, barLeft + filled, barTop + 5, -4335228);
                }
            }
        }
    }

    private static void stop() {
        if (activeChargeId >= 0 && Minecraft.getInstance().getConnection() != null) {
            ModNetwork.sendDisarm(activeChargeId, false);
        }

        activeChargeId = -1;
    }

    private static C4ChargeEntity findLookedCharge(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (player != null && level != null) {
            Vec3 eye = player.getEyePosition();
            Vec3 end = eye.add(player.getLookAngle().scale(5.0));
            C4ChargeEntity nearest = null;
            double nearestDistance = Double.MAX_VALUE;

            for (C4ChargeEntity charge : level.getEntitiesOfClass(C4ChargeEntity.class, player.getBoundingBox().inflate(5.0), c -> c.isAlive() && c.isStuck() && !c.isArmed())) {
                Vec3 contact = (Vec3)charge.getBoundingBox().inflate(0.18).clip(eye, end).orElse(null);
                if (contact != null) {
                    double distance = eye.distanceToSqr(contact);
                    if (!(distance >= nearestDistance)) {
                        BlockHitResult obstruction = level.clip(new ClipContext(eye, contact, Block.COLLIDER, Fluid.NONE, player));
                        if (obstruction.getType() != Type.BLOCK || !(eye.distanceToSqr(obstruction.getLocation()) + 0.05 < distance)) {
                            nearestDistance = distance;
                            nearest = charge;
                        }
                    }
                }
            }

            return nearest;
        } else {
            return null;
        }
    }
}
