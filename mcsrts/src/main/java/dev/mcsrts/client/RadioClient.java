package dev.mcsrts.client;

import dev.mcsrts.McsRts;
import dev.mcsrts.net.RtsNetwork;
import dev.mcsrts.radio.RadioState;
import dev.mcsrts.radio.Radios;
import java.util.UUID;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;
import org.joml.Vector4f;

@EventBusSubscriber(modid = McsRts.MOD_ID, value = Dist.CLIENT)
public final class RadioClient {
    static final KeyMapping PLAY_KEY = new KeyMapping(
            "key.mcsrts.radio",
            com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM,
            46,
            "key.categories.mcsrts");

    private static final double INTERACT_REACH = 4.5;
    private static final int HUD_CARD_W = 168;

    private static int lookedEntityId = -1;
    private static final Matrix4f LAST_MV = new Matrix4f();
    private static final Matrix4f LAST_PROJ = new Matrix4f();
    private static Vec3 lastCamPos = Vec3.ZERO;

    private RadioClient() {
    }

    private static int findLookedRadioId() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || player.isSpectator() || mc.getCameraEntity() != player) {
            return -1;
        }
        float pt = mc.getFrameTime();
        Vec3 eye = player.getEyePosition(pt);
        Vec3 end = eye.add(player.getViewVector(pt).scale(INTERACT_REACH));
        double maxDist = INTERACT_REACH;
        HitResult hit = mc.hitResult;
        if (hit instanceof BlockHitResult blockHit && blockHit.getType() == HitResult.Type.BLOCK) {
            maxDist = blockHit.getLocation().distanceTo(eye) + 0.05;
        }

        int bestId = -1;
        for (int entityId : RtsNetwork.radios.keySet()) {
            Entity entity = mc.level.getEntity(entityId);
            if (entity == null || entity.isRemoved()) {
                continue;
            }
            AABB box = entity.getBoundingBox().inflate(0.1);
            double dist = box.contains(eye) ? 0.0 : box.clip(eye, end).map(eye::distanceTo).orElse(Double.MAX_VALUE);
            if (dist <= maxDist) {
                maxDist = dist;
                bestId = entityId;
            }
        }
        return bestId;
    }

    static RadioState getState(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return null;
        }
        if (entityId >= 0) {
            return mc.level.getEntity(entityId) == null ? null : RtsNetwork.radios.get(entityId);
        }
        ItemStack held = mc.player.getMainHandItem();
        if (!Radios.isRadioItem(held)) {
            return null;
        }
        RadioState state = RadioState.fromNbt(held.getTag());
        return state != null ? state : new RadioState(new UUID(0L, 0L), "", false, 0L, 0L, false, 70);
    }

    static void sendAction(int entityId, Radios.Action action, String url, int value) {
        RtsNetwork.sendToServer(new RtsNetwork.RadioActionPacket(action, entityId, url, value));
    }

    static boolean isActivePlay(RadioState state) {
        RadioAudioManager.Status status = RadioAudioManager.getStatus(state.id());
        return state.playing()
                && status != RadioAudioManager.Status.ENDED
                && status != RadioAudioManager.Status.ERROR;
    }

    static void togglePlay(int entityId) {
        RadioState state = getState(entityId);
        if (state == null || state.videoId().isEmpty()) {
            return;
        }
        RadioAudioManager.Status status = RadioAudioManager.getStatus(state.id());
        if (status != RadioAudioManager.Status.ENDED && status != RadioAudioManager.Status.ERROR) {
            sendAction(entityId, state.playing() ? Radios.Action.PAUSE : Radios.Action.PLAY, "", 0);
        } else {
            RadioResolver.clearFailed(state.videoId());
            sendAction(entityId, Radios.Action.RESTART, "", 0);
        }
        UiTheme.playSound("click", 1.0F);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUse(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.isUseItem() || event.getHand() != InteractionHand.MAIN_HAND || mc.player == null) {
            return;
        }
        int targetId = findLookedRadioId();
        boolean sneaking = mc.player.isShiftKeyDown();
        boolean swing = false;
        if (targetId >= 0 && sneaking) {
            mc.setScreen(new RadioScreen(targetId));
        } else if (targetId >= 0 && mc.player.getMainHandItem().isEmpty()) {
            sendAction(targetId, Radios.Action.PICKUP, "", 0);
            swing = true;
        } else if (targetId < 0 && sneaking && Radios.isRadioItem(mc.player.getMainHandItem())) {
            mc.setScreen(new RadioScreen(-1));
        } else {
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(swing);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        int prevId = lookedEntityId;
        lookedEntityId = mc.screen == null && !RtsClient.isActive() ? findLookedRadioId() : -1;
        if (lookedEntityId >= 0 && prevId < 0) {
            UiTheme.reload();
        }

        while (PLAY_KEY.consumeClick()) {
            if (mc.screen == null && mc.player != null) {
                int targetId = lookedEntityId >= 0 ? lookedEntityId : -1;
                RadioState state = getState(targetId);
                if (state != null) {
                    if (state.videoId().isEmpty()) {
                        UiTheme.reload();
                        mc.setScreen(new RadioScreen(targetId));
                    } else {
                        togglePlay(targetId);
                    }
                }
            }
        }
        RadioAudioManager.tick(mc);
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            RtsNetwork.radios.remove(event.getEntity().getId());
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        RadioAudioManager.stopAll();
        RtsNetwork.radios.clear();
        lookedEntityId = -1;
    }

    @SubscribeEvent
    public static void onLevelStage(RenderLevelStageEvent event) {
        if (lookedEntityId >= 0 && event.getStage() == Stage.AFTER_ENTITIES) {
            LAST_MV.set(event.getPoseStack().last().pose());
            LAST_PROJ.set(event.getProjectionMatrix());
            lastCamPos = event.getCamera().getPosition();
        }
    }

    @SubscribeEvent
    public static void onGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (lookedEntityId < 0 || mc.screen != null || mc.options.hideGui || mc.level == null) {
            return;
        }
        RadioState state = getState(lookedEntityId);
        Entity entity = mc.level.getEntity(lookedEntityId);
        if (state == null || entity == null) {
            return;
        }
        Vec3 rel = entity.getPosition(event.getPartialTick()).add(0.0, 0.7, 0.0).subtract(lastCamPos);
        Vector4f clip = new Vector4f((float) rel.x, (float) rel.y, (float) rel.z, 1.0F);
        LAST_MV.transform(clip);
        LAST_PROJ.transform(clip);
        if (clip.w <= 0.0F) {
            return;
        }

        GuiGraphics g = event.getGuiGraphics();
        int screenW = g.guiWidth();
        int screenH = g.guiHeight();
        int cardH = 74;
        int cardX = Math.round((clip.x / clip.w * 0.5F + 0.5F) * screenW) - 84;
        int cardY = Math.round((0.5F - clip.y / clip.w * 0.5F) * screenH) - cardH;
        cardX = Math.max(4, Math.min(screenW - HUD_CARD_W - 4, cardX));
        cardY = Math.max(4, Math.min(screenH - cardH - 40, cardY));

        UiTheme.drawCard(g, cardX, cardY, HUD_CARD_W, cardH);
        renderStatusBlock(g, state, cardX + 8, cardY + 7, 152);
        g.fill(cardX + 8, cardY + 37, cardX + HUD_CARD_W - 8, cardY + 38, UiTheme.RULE);

        int hintsY = cardY + 42;
        String playKeyLabel = PLAY_KEY.getTranslatedKeyMessage().getString();
        drawHintRow(g, playKeyLabel, tr(isActivePlay(state) ? "mcsrts.radio.hint_pause" : "mcsrts.radio.hint_play"), cardX + 8, hintsY);
        String rmbLabel = tr("mcsrts.radio.rmb");
        if (mc.player.getMainHandItem().isEmpty()) {
            int takeW = UiTheme.keycapWidth(rmbLabel) + 4 + UiTheme.textWidth(tr("mcsrts.radio.hint_take"));
            drawHintRow(g, rmbLabel, tr("mcsrts.radio.hint_take"), cardX + HUD_CARD_W - 8 - takeW, hintsY);
        }
        drawHintRow(g, "Shift+" + rmbLabel, tr("mcsrts.radio.hint_menu"), cardX + 8, hintsY + 15);
    }

    private static void drawHintRow(GuiGraphics g, String key, String desc, int x, int y) {
        int capW = UiTheme.drawKeycap(g, key, x, y);
        UiTheme.drawText(g, desc, x + capW + 4, y + 2, UiTheme.GREY);
    }

    static String tr(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }

    static void renderStatusBlock(GuiGraphics g, RadioState state, int x, int y, int width) {
        Minecraft mc = Minecraft.getInstance();
        boolean toolsReady = RadioToolsDownloader.getTools().ready();
        if (toolsReady && !state.videoId().isEmpty()) {
            RadioResolver.resolveAsync(state.videoId());
        }
        RadioResolver.ResolvedTrack track = state.videoId().isEmpty() ? null : RadioResolver.getCached(state.videoId());
        RadioAudioManager.Status status = RadioAudioManager.getStatus(state.id());
        long gameTime = mc.level.getGameTime();

        String title = track != null
                ? track.title()
                : (state.videoId().isEmpty() ? tr("mcsrts.radio.title") : "youtu.be/" + state.videoId());
        UiTheme.drawTextElided(g, title, x, y, width - 22, UiTheme.INK);

        boolean playingBars = state.playing() && status == RadioAudioManager.Status.PLAYING;
        for (int bar = 0; bar < 4; ++bar) {
            double amp = playingBars
                    ? Math.abs(Math.sin(System.currentTimeMillis() / (130.0 + bar * 37.0) + bar * 1.9))
                    : 0.0;
            int barH = 2 + (int) Math.round(amp * 7.0);
            g.fill(
                    x + width - 15 + bar * 4,
                    y + 8 - barH,
                    x + width - 12 + bar * 4,
                    y + 8,
                    playingBars ? UiTheme.GREEN_ACCENT : UiTheme.PALE);
        }

        double elapsedSec = state.videoId().isEmpty() ? 0.0 : RadioAudioManager.estimatedSeconds(state, gameTime);
        int statusColor = UiTheme.GREY;
        String statusLine;
        if (state.videoId().isEmpty()) {
            statusLine = tr("mcsrts.radio.empty");
        } else if (!toolsReady) {
            statusLine = tr("mcsrts.radio.need_programs");
            statusColor = UiTheme.HUD_WHEEL_RIM;
        } else if (state.playing() && RadioAudioManager.isGameMuted(mc)) {
            statusLine = tr("mcsrts.radio.muted");
            statusColor = UiTheme.HUD_WHEEL_RIM;
        } else if (status == RadioAudioManager.Status.ERROR) {
            statusLine = tr("mcsrts.radio.error", RadioAudioManager.getError(state.id()));
            statusColor = UiTheme.HUD_WHEEL_RIM;
        } else {
            String durStr = track == null
                    ? ""
                    : (track.live() ? tr("mcsrts.radio.live") : formatDuration(track.durationSeconds()));
            String timePair = formatDuration((long) elapsedSec) + (durStr.isEmpty() ? "" : " / " + durStr);
            String stateTag = !state.playing()
                    ? tr(state.pausedAtTick() > 0L ? "mcsrts.radio.paused" : "mcsrts.radio.stopped")
                    : (status == RadioAudioManager.Status.LOADING
                    ? tr("mcsrts.radio.loading")
                    : (status == RadioAudioManager.Status.ENDED ? tr("mcsrts.radio.ended") : ""));
            statusLine = stateTag.isEmpty() ? timePair : stateTag + "  " + timePair;
        }

        UiTheme.drawTextElided(g, statusLine, x, y + 12, width, statusColor);
        g.fill(x, y + 24, x + width, y + 27, UiTheme.RULE);
        if (track != null && !track.live() && track.durationSeconds() > 0L) {
            g.fill(
                    x,
                    y + 24,
                    x + (int) Math.round(width * Math.min(1.0, elapsedSec / track.durationSeconds())),
                    y + 27,
                    UiTheme.GREEN_ACCENT);
        }
    }

    private static String formatDuration(long seconds) {
        return seconds >= 3600L
                ? String.format("%d:%02d:%02d", seconds / 3600L, seconds / 60L % 60L, seconds % 60L)
                : String.format("%d:%02d", seconds / 60L, seconds % 60L);
    }

    @EventBusSubscriber(modid = McsRts.MOD_ID, value = Dist.CLIENT, bus = Bus.MOD)
    public static final class RadioKeys {
        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            event.register(PLAY_KEY);
        }
    }
}
