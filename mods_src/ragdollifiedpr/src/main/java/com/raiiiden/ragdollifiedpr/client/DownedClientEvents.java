package com.raiiiden.ragdollifiedpr.client;

import com.raiiiden.ragdollified.RagdollPart;
import com.raiiiden.ragdollified.api.RagdollHit;
import com.raiiiden.ragdollified.api.RagdollState;
import com.raiiiden.ragdollified.api.RagdollifiedApi;
import com.raiiiden.ragdollifiedpr.config.ReviveConfig;
import com.raiiiden.ragdollifiedpr.network.DownedNetwork;
import com.raiiiden.ragdollifiedpr.sound.ModSounds;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.InputEvent.MouseButton.Pre;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
    modid = "ragdollifiedpr",
    bus = Bus.FORGE,
    value = {Dist.CLIENT}
)
public final class DownedClientEvents {
    private static final int DRAG_HEARTBEAT_TICKS = 10;
    static final float DRAG_JUMP_SCALE = 0.45F;
    private static final int BODY_REPORT_TICKS = 2;
    private static final int GIVE_UP_TICKS = 100;
    private static final int GIVE_UP_BAR_COUNT = 5;
    private static final int GIVE_UP_POP_TICKS = 8;
    private static final double REVIVE_RANGE_SQR = 6.25;
    private static int inputTicker;
    private static long nextBeatTick = Long.MIN_VALUE;
    private static long lastBeatTick = Long.MIN_VALUE;
    private static long secondBeatTick = Long.MIN_VALUE;
    private static float secondBeatVolume;
    private static float secondBeatPitch;
    private static int giveUpHeldTicks;
    private static int giveUpPopTicks;
    private static int giveUpPoppedBar = -1;
    private static boolean giveUpHeldLastTick;

    private DownedClientEvents() {
    }

    @SubscribeEvent
    public static void onMouse(Pre event) {
        if (event.getButton() == 1 && event.getAction() == 1) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.level != null && mc.screen == null) {
                int dragging = ClientDownedState.localDraggingEntityId();
                if (dragging >= 0) {
                    DownedNetwork.CHANNEL.sendToServer(new DownedNetwork.DragRequestPacket(dragging, 0, false));
                    event.setCanceled(true);
                } else if (mc.player.isShiftKeyDown()) {
                    findHit(mc).ifPresent(hit -> {
                        int part = choosePullPart(hit, mc.player.getEyePosition());
                        DownedNetwork.CHANNEL.sendToServer(new DownedNetwork.DragRequestPacket(hit.entityId(), part, true));
                        event.setCanceled(true);
                    });
                }
            }
        }
    }

    @SubscribeEvent
    public static void onInteractionKey(InteractionKeyMappingTriggered event) {
        if (ClientDownedState.localDownedEntityId() < 0 || !event.isAttack() && !ReviveConfig.blockActionsWhileKnocked()) {
            if (ClientDownedState.localDraggingEntityId() >= 0) {
                event.setSwingHand(false);
                event.setCanceled(true);
            }
        } else {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onJump(LivingJumpEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && event.getEntity() == mc.player) {
            if (ClientDownedState.localDraggingEntityId() >= 0) {
                Vec3 motion = mc.player.getDeltaMovement();
                mc.player.setDeltaMovement(motion.x, motion.y * 0.45F, motion.z);
            }
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent event) {
        if (event.phase == Phase.END) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.level != null) {
                inputTicker++;
                ClientDownedState.ensureRagdolls();
                ClientDownedState.tickPendingReveals();
                tickGiveUpInput(mc);
                tickHeartbeat(mc);
                reportOwnBody();
                DragDriver.refreshTargets();
                DragArmPose.tick();
                ClientDownedState.tickReviveProgress();
                int dragging = ClientDownedState.localDraggingEntityId();
                if (dragging >= 0 && !ClientDownedState.isDowned(dragging)) {
                    ClientDownedState.clearDrag(dragging);
                    dragging = -1;
                }

                if (dragging >= 0) {
                    if (inputTicker % 10 == 0) {
                        DownedNetwork.CHANNEL.sendToServer(new DownedNetwork.DragRequestPacket(dragging, ClientDownedState.localDraggingPart(), true));
                    }
                } else {
                    if (mc.options.keyUse.isDown() && !mc.player.isShiftKeyDown() && inputTicker % 3 == 0) {
                        findHit(mc)
                            .filter(hit -> ClientDownedState.drag(hit.entityId()) == null)
                            .ifPresent(hit -> DownedNetwork.CHANNEL.sendToServer(new DownedNetwork.ReviveInputPacket(hit.entityId())));
                    }
                }
            }
        }
    }

    private static void tickGiveUpInput(Minecraft mc) {
        if (giveUpPopTicks > 0) {
            giveUpPopTicks--;
        }

        boolean holding = ClientDownedState.localDownedEntityId() >= 0 && mc.screen == null && mc.options.keyAttack.isDown();
        if (holding) {
            int oldBars = giveUpHeldTicks / 20;
            giveUpHeldTicks = Math.min(100, giveUpHeldTicks + 1);
            int newBars = giveUpHeldTicks / 20;
            if (newBars > oldBars) {
                giveUpPoppedBar = Math.min(4, newBars - 1);
                giveUpPopTicks = 8;
            }

            DownedNetwork.CHANNEL.sendToServer(new DownedNetwork.GiveUpInputPacket(true));
        } else {
            if (giveUpHeldLastTick) {
                DownedNetwork.CHANNEL.sendToServer(new DownedNetwork.GiveUpInputPacket(false));
            }

            giveUpHeldTicks = 0;
            giveUpPopTicks = 0;
            giveUpPoppedBar = -1;
        }

        giveUpHeldLastTick = holding;
    }

    private static void reportOwnBody() {
        if (inputTicker % 2 == 0) {
            int id = ClientDownedState.localDownedEntityId();
            if (id >= 0) {
                RagdollifiedApi.getState(id).ifPresent(state -> {
                    Vec3 torso = state.torsoPosition();
                    DownedNetwork.CHANNEL.sendToServer(new DownedNetwork.BodyPositionPacket(id, torso.x, torso.y, torso.z));
                });
            }
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(LoggingOut event) {
        ClientDownedState.clear();
        DragArmPose.clear();
        DownedCameraSmoothing.reset();
        DownedDesaturation.release();
        resetHeartbeat();
        resetGiveUpInput();
        inputTicker = 0;
    }

    private static void resetGiveUpInput() {
        giveUpHeldTicks = 0;
        giveUpPopTicks = 0;
        giveUpPoppedBar = -1;
        giveUpHeldLastTick = false;
    }

    private static void tickHeartbeat(Minecraft mc) {
        if (mc.level != null && ClientDownedState.get(ClientDownedState.localDownedEntityId()) != null) {
            long now = mc.level.getGameTime();
            if (secondBeatTick != Long.MIN_VALUE && now >= secondBeatTick) {
                playBeat(mc, secondBeatVolume, secondBeatPitch);
                secondBeatTick = Long.MIN_VALUE;
            }

            if (nextBeatTick == Long.MIN_VALUE) {
                nextBeatTick = now + 8L;
            }

            if (now >= nextBeatTick) {
                float progress = ClientDownedState.localDownedProgress();
                float volume = 0.5F + 0.5F * progress;
                float pitch = 0.8F + 0.32F * progress;
                playBeat(mc, volume, pitch);
                lastBeatTick = now;
                secondBeatTick = now + Math.max(2L, (long)Math.round(5.0F - 2.0F * progress));
                secondBeatVolume = volume * 0.66F;
                secondBeatPitch = pitch * 0.92F;
                nextBeatTick = now + Math.max(8L, (long)Math.round(Mth.lerp(progress, 30.0F, 12.0F)));
            }
        } else {
            resetHeartbeat();
        }
    }

    private static void playBeat(Minecraft mc, float volume, float pitch) {
        Vec3 at = mc.gameRenderer.getMainCamera().getPosition();
        mc.getSoundManager()
            .play(
                new SimpleSoundInstance(
                    (SoundEvent)ModSounds.HEARTBEAT.get(), SoundSource.PLAYERS, volume, pitch, RandomSource.create(), at.x, at.y, at.z
                )
            );
    }

    private static void resetHeartbeat() {
        nextBeatTick = Long.MIN_VALUE;
        lastBeatTick = Long.MIN_VALUE;
        secondBeatTick = Long.MIN_VALUE;
    }

    private static float heartbeatPulse(Minecraft mc, float partialTick) {
        if (lastBeatTick != Long.MIN_VALUE && mc.level != null) {
            float since = (float)mc.level.getGameTime() + partialTick - (float)lastBeatTick;
            float decay = Math.max(0.0F, 1.0F - since / 7.0F);
            return decay * decay;
        } else {
            return 0.0F;
        }
    }

    @SubscribeEvent
    public static void onRenderOverlay(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre event) {
        if (hidingInterface()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (hidingInterface()) {
            event.setCanceled(true);
        }
    }

    private static boolean hidingInterface() {
        return ClientDownedState.localDownedEntityId() >= 0 && ReviveConfig.hideHudWhenDowned();
    }

    @SubscribeEvent
    public static void desaturate(net.minecraftforge.client.event.RenderGuiEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        int downed = ClientDownedState.localDownedEntityId();
        if (downed >= 0 && mc.level != null) {
            float progress = ClientDownedState.localDownedProgress();
            ClientDownedState.Entry entry = ClientDownedState.get(downed);
            float remaining = entry == null ? Float.MAX_VALUE : (1.0F - progress) * entry.durationTicks();
            DownedDesaturation.render(mc, DownedOverlay.saturation(progress, remaining), event.getPartialTick());
        } else {
            DownedDesaturation.release();
        }
    }

    @SubscribeEvent
    public static void renderOverlay(Post event) {
        Minecraft mc = Minecraft.getInstance();
        int downed = ClientDownedState.localDownedEntityId();
        if (downed >= 0 && mc.level != null) {
            float partialTick = event.getPartialTick();
            double time = (float)mc.level.getGameTime() + partialTick;
            float progress = ClientDownedState.localDownedProgress();
            ClientDownedState.Entry entry = ClientDownedState.get(downed);
            float duration = entry == null ? 0.0F : entry.durationTicks();
            float remaining = entry == null ? Float.MAX_VALUE : (1.0F - progress) * duration;
            DownedOverlay.render(
                event.getGuiGraphics(),
                event.getWindow().getGuiScaledWidth(),
                event.getWindow().getGuiScaledHeight(),
                DownedOverlay.closure(progress, remaining, duration, time),
                progress,
                remaining,
                heartbeatPulse(mc, partialTick)
            );
            renderGiveUpPrompt(event, time);
        }

        if (shouldShowReviveProgress(mc)) {
            float progress = ClientDownedState.reviveProgress();
            String label = "Reviving: " + Math.round(progress * 100.0F) + "%";
            int x = (event.getWindow().getGuiScaledWidth() - mc.font.width(label)) / 2;
            int y = event.getWindow().getGuiScaledHeight() / 2 + 26;
            event.getGuiGraphics().drawString(mc.font, label, x, y, reviveColour(progress), true);
        }
    }

    private static void renderGiveUpPrompt(Post event, double time) {
        Minecraft mc = Minecraft.getInstance();
        int width = event.getWindow().getGuiScaledWidth();
        int height = event.getWindow().getGuiScaledHeight();
        String label = "Hold to give up...";
        float wave = 0.5F + 0.5F * Mth.sin((float)time * 0.1F);
        int textAlpha = Math.round(Mth.lerp(wave, 105.0F, 245.0F));
        int textX = (width - mc.font.width(label)) / 2;
        int textY = height / 2 + 48;
        event.getGuiGraphics().drawString(mc.font, label, textX, textY, textAlpha << 24 | 16777215, false);
        int barWidth = 18;
        int barHeight = 6;
        int gap = 5;
        int totalWidth = 110;
        int startX = (width - totalWidth) / 2;
        int barY = textY + 9 + 7;
        float heldTicks = Math.min(100.0F, giveUpHeldTicks + (giveUpHeldLastTick ? event.getPartialTick() : 0.0F));
        float ticksPerBar = 20.0F;

        for (int bar = 0; bar < 5; bar++) {
            float scale = 1.0F;
            if (bar == giveUpPoppedBar && giveUpPopTicks > 0) {
                float remaining = Math.max(0.0F, giveUpPopTicks - event.getPartialTick());
                float phase = 1.0F - remaining / 8.0F;
                scale += 0.06F * Mth.sin((float) Math.PI * phase);
            }

            int x = startX + bar * 23;
            float barProgress = Mth.clamp((heldTicks - bar * ticksPerBar) / ticksPerBar, 0.0F, 1.0F);
            int fillWidth = Math.min(18, Mth.ceil(18.0F * barProgress));
            event.getGuiGraphics().pose().pushPose();
            event.getGuiGraphics().pose().translate(x + 9.0F, barY + 3.0F, 0.0F);
            event.getGuiGraphics().pose().scale(scale, scale, 1.0F);
            int localX = -9;
            int localY = -3;
            drawSoftBar(event, localX, localY, 18, 6, 956301311);
            drawSoftBarFill(event, localX, localY, fillWidth, 18, 6, -385875969);
            event.getGuiGraphics().pose().popPose();
        }
    }

    private static void drawSoftBarFill(Post event, int x, int y, int fillWidth, int fullWidth, int height, int colour) {
        if (fillWidth > 0) {
            if (fillWidth >= fullWidth) {
                drawSoftBar(event, x, y, fullWidth, height, colour);
            } else {
                if (fillWidth > 1) {
                    event.getGuiGraphics().fill(x + 1, y, x + fillWidth, y + height, colour);
                }

                event.getGuiGraphics().fill(x, y + 1, x + fillWidth, y + height - 1, colour);
            }
        }
    }

    private static void drawSoftBar(Post event, int x, int y, int width, int height, int colour) {
        event.getGuiGraphics().fill(x + 1, y, x + width - 1, y + height, colour);
        event.getGuiGraphics().fill(x, y + 1, x + width, y + height - 1, colour);
    }

    private static boolean shouldShowReviveProgress(Minecraft mc) {
        int id = ClientDownedState.reviveEntityId();
        return id >= 0 && !(ClientDownedState.reviveProgress() <= 0.0F) && mc.player != null && mc.level != null
            ? findHit(mc).filter(hit -> hit.entityId() == id).isPresent()
                && RagdollifiedApi.getState(id).filter(state -> mc.player.distanceToSqr(state.torsoPosition()) <= 6.25).isPresent()
            : false;
    }

    private static int reviveColour(float progress) {
        int[] from = progress < 0.333F ? new int[]{255, 48, 48} : (progress < 0.666F ? new int[]{255, 150, 0} : new int[]{255, 235, 0});
        int[] to = progress < 0.333F ? new int[]{255, 150, 0} : (progress < 0.666F ? new int[]{255, 235, 0} : new int[]{60, 255, 60});
        float t = progress * 3.0F % 1.0F;
        int red = (int)(from[0] + (to[0] - from[0]) * t);
        int green = (int)(from[1] + (to[1] - from[1]) * t);
        int blue = (int)(from[2] + (to[2] - from[2]) * t);
        return red << 16 | green << 8 | blue;
    }

    private static Optional<RagdollHit> findHit(Minecraft mc) {
        Vec3 start = mc.player.getEyePosition();
        Vec3 end = start.add(mc.player.getLookAngle().scale(5.0));
        return RagdollifiedApi.raycast(start, end, ClientDownedState::isDowned);
    }

    private static int choosePullPart(RagdollHit hit, Vec3 eye) {
        RagdollPart part = hit.part();
        if (part == RagdollPart.HEAD || part == RagdollPart.LEFT_ARM || part == RagdollPart.RIGHT_ARM) {
            return RagdollPart.HEAD.index;
        } else {
            return part != RagdollPart.LEFT_LEG && part != RagdollPart.RIGHT_LEG
                ? RagdollifiedApi.getState(hit.entityId()).map(state -> nearestEnd(state, eye)).orElse(RagdollPart.HEAD.index)
                : part.index;
        }
    }

    private static int nearestEnd(RagdollState state, Vec3 eye) {
        Vec3 head = (Vec3)state.partPositions().get(RagdollPart.HEAD);
        Vec3 leftLeg = (Vec3)state.partPositions().get(RagdollPart.LEFT_LEG);
        Vec3 rightLeg = (Vec3)state.partPositions().get(RagdollPart.RIGHT_LEG);
        if (head != null && leftLeg != null && rightLeg != null) {
            double headDistance = eye.distanceToSqr(head);
            double leftDistance = eye.distanceToSqr(leftLeg);
            double rightDistance = eye.distanceToSqr(rightLeg);
            if (headDistance <= leftDistance && headDistance <= rightDistance) {
                return RagdollPart.HEAD.index;
            } else {
                return leftDistance <= rightDistance ? RagdollPart.LEFT_LEG.index : RagdollPart.RIGHT_LEG.index;
            }
        } else {
            return RagdollPart.HEAD.index;
        }
    }
}
