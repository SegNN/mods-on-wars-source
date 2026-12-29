package dev.mcsrts.client;

import dev.mcsrts.McsRts;
import dev.mcsrts.TeamColor;
import dev.mcsrts.net.RtsNetwork;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

final class PveHud {
    private static final int POINT_BOX_SIZE = 15;
    private static final double CAPTURE_RADIUS = 5.0;
    static final int PANEL_HEIGHT = 36;

    private PveHud() {
    }

    static int teamColor(TeamColor team) {
        return team == TeamColor.BLUE ? UiTheme.HUD_COMPASS : (team == TeamColor.RED ? UiTheme.HUD_WHEEL_RIM : UiTheme.PALE);
    }

    static int panelWidth() {
        RtsNetwork.PveStatePacket pve = RtsNetwork.pveState;
        return Math.max(pve.points().size() * 17 + 76, UiTheme.textWidth(goalLabel(pve)) + 20);
    }

    private static String goalLabel(RtsNetwork.PveStatePacket pve) {
        return I18n.get("mcsrts.pve.goal", pve.targetScore());
    }

    static int drawScoreboard(GuiGraphics g, int screenWidth, int y) {
        RtsNetwork.PveStatePacket pve = RtsNetwork.pveState;
        int width = panelWidth();
        int left = (screenWidth - width) / 2;
        UiTheme.drawCard(g, left, y, width, PANEL_HEIGHT);

        String blueStr = Integer.toString(pve.blueScore());
        String redStr = Integer.toString(pve.redScore());
        UiTheme.fillRounded(g, left + 5, y + 6, 9, 9, UiTheme.HUD_COMPASS);
        UiTheme.drawText(g, blueStr, left + 18, y + 7, UiTheme.INK);
        UiTheme.fillRounded(g, left + width - 14, y + 6, 9, 9, UiTheme.HUD_WHEEL_RIM);
        UiTheme.drawText(g, redStr, left + width - 18 - UiTheme.textWidth(redStr), y + 7, UiTheme.INK);

        List<RtsNetwork.PvePointView> points = pve.points();
        int pointX = left + (width - points.size() * 17 + 2) / 2;
        for (int i = 0; i < points.size(); ++i) {
            drawPointBadge(g, points.get(i), i, pointX, y + 3);
            pointX += 17;
        }

        String goal = goalLabel(pve);
        g.fill(left + 4, y + 21, left + width - 4, y + 22, UiTheme.RULE);
        UiTheme.drawText(g, goal, left + (width - UiTheme.textWidth(goal)) / 2, y + 25, UiTheme.GREY);
        return left;
    }

    private static void drawPointBadge(
            GuiGraphics g, RtsNetwork.PvePointView point, int index, int x, int y) {
        boolean blink = point.contested() && System.currentTimeMillis() / 300L % 2L == 0L;
        UiTheme.fillRounded(g, x, y, POINT_BOX_SIZE, POINT_BOX_SIZE, blink ? UiTheme.HUD_WHEEL_LEAK : teamColor(point.owner()));
        String letter = pointLetter(index);
        UiTheme.drawText(g, letter, x + (POINT_BOX_SIZE - UiTheme.textWidth(letter) + 1) / 2, y + 4, UiTheme.INK);

        int filled = Math.round((float) (POINT_BOX_SIZE * Math.abs(point.progress())) / 100.0F);
        g.fill(x, y + POINT_BOX_SIZE + 1, x + POINT_BOX_SIZE, y + POINT_BOX_SIZE + 2, UiTheme.RULE);
        g.fill(
                x,
                y + POINT_BOX_SIZE + 1,
                x + filled,
                y + POINT_BOX_SIZE + 2,
                point.progress() > 0 ? UiTheme.HUD_COMPASS : UiTheme.HUD_WHEEL_RIM);
    }

    static String pointLetter(int index) {
        return String.valueOf((char) ('A' + index));
    }

    static void drawWorldMarkers(GuiGraphics g) {
        RtsNetwork.PveStatePacket pve = RtsNetwork.pveState;
        if (!pve.active()) {
            return;
        }
        for (int i = 0; i < pve.points().size(); ++i) {
            RtsNetwork.PvePointView point = pve.points().get(i);
            Vec3 base = Vec3.atBottomCenterOf(point.pos());
            int ringColor = point.owner() == TeamColor.NONE ? -1 : teamColor(point.owner());
            float[] prev = null;
            for (int seg = 0; seg <= 40; ++seg) {
                double angle = (Math.PI * 2.0) * seg / 40.0;
                float[] proj = RtsClient.camera.worldToScreen(
                        base.add(Math.cos(angle) * CAPTURE_RADIUS, 0.05, Math.sin(angle) * CAPTURE_RADIUS));
                if (prev != null && proj != null && seg % 2 == 0) {
                    UiTheme.drawLine(g, prev[0], prev[1], proj[0], proj[1], 1.5F, ringColor);
                }
                prev = proj;
            }
            float[] labelScreen = RtsClient.camera.worldToScreen(base.add(0.0, 3.2, 0.0));
            if (labelScreen != null) {
                int cardX = Math.round(labelScreen[0]) - 9;
                int cardY = Math.round(labelScreen[1]) - 21;
                UiTheme.drawCard(g, cardX, cardY, 19, 21);
                drawPointBadge(g, point, i, cardX + 2, cardY + 2);
            }
        }
    }

    @EventBusSubscriber(modid = McsRts.MOD_ID, value = Dist.CLIENT, bus = Bus.MOD)
    public static final class PveOverlay {
        @SubscribeEvent
        public static void register(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("pve", (gui, g, partialTick, width, height) -> {
                Minecraft mc = Minecraft.getInstance();
                if (RtsNetwork.pveState.active()
                        && !RtsClient.isActive()
                        && !mc.options.hideGui
                        && !mc.options.renderDebug) {
                    UiTheme.ensureLoaded();
                    drawScoreboard(g, width, 4);
                }
            });
        }
    }
}
