package dev.mcsrts.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.mcsrts.McsRts;
import dev.mcsrts.net.RtsNetwork;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = McsRts.MOD_ID, value = Dist.CLIENT)
public final class Bubbles {
    private static final long DURATION_MS = 3000L;
    private static final long FADE_MS = 500L;
    private static final double MAX_RANGE = 32.0;

    private static final Map<Integer, ActiveBubble> BUBBLES = new HashMap<>();
    private static MultiBufferSource.BufferSource worldBuffer;

    private Bubbles() {
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        long now = Util.getMillis();
        for (RtsNetwork.SpeechPacket pkt = RtsNetwork.speechQueue.poll(); pkt != null; pkt = RtsNetwork.speechQueue.poll()) {
            UiTheme.ensureLoaded();
            String text = I18n.get("mcsrts.say." + pkt.line().key + "." + pkt.variant());
            BUBBLES.put(pkt.entityId(), new ActiveBubble(text, now));
        }
        BUBBLES.values().removeIf(b -> now - b.shownAtMs > DURATION_MS);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        BUBBLES.clear();
        RtsNetwork.speechQueue.clear();
    }

    static void drawBubble(GuiGraphics g, int entityId, int x, int y, float zOffset) {
        ActiveBubble bubble = BUBBLES.get(entityId);
        if (bubble == null || !ClientConfig.get().bubbles) {
            return;
        }
        long remainingMs = DURATION_MS - (Util.getMillis() - bubble.shownAtMs);
        if (remainingMs <= 40L) {
            return;
        }
        float alphaFactor = Math.min(1.0F, (float) remainingMs / FADE_MS);
        int width = UiTheme.textWidth(bubble.text) + 8;
        int left = x - width / 2;
        int top = y - 15;
        int bgColor = UiTheme.withAlpha(UiTheme.CARD, (int) (175.0F * alphaFactor));

        UiTheme.fillRounded(g, left, top, width, 13, bgColor);
        g.fill(x - 2, top + 13, x + 3, top + 14, bgColor);
        g.fill(x - 1, top + 14, x + 2, top + 15, bgColor);

        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, zOffset);
        UiTheme.drawText(
                g,
                bubble.text,
                x - UiTheme.textWidth(bubble.text) / 2,
                top + 3,
                UiTheme.withAlpha(UiTheme.INK, Math.max(8, (int) (255.0F * alphaFactor))));
        g.pose().popPose();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void inWorld(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        Minecraft mc = Minecraft.getInstance();
        if (!BUBBLES.containsKey(entity.getId())
                || RtsClient.isActive()
                || mc.player == null
                || entity.distanceToSqr(mc.player) > MAX_RANGE * MAX_RANGE) {
            return;
        }
        if (worldBuffer == null) {
            worldBuffer = MultiBufferSource.immediate(new BufferBuilder(1024));
        }
        GuiGraphics g = new GuiGraphics(mc, worldBuffer);
        PoseStack sourcePose = event.getPoseStack();
        g.pose().last().pose().set(sourcePose.last().pose());
        g.pose().translate(0.0, entity.getBbHeight() + 0.35, 0.0);
        g.pose().mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        g.pose().scale(-0.02F, -0.02F, 0.02F);
        g.drawManaged(() -> drawBubble(g, entity.getId(), 0, 0, -0.6F));
    }

    private record ActiveBubble(String text, long shownAtMs) {
    }
}
