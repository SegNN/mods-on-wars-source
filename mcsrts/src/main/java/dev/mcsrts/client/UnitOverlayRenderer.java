package dev.mcsrts.client;

import dev.mcsrts.Stances;
import dev.mcsrts.UnitRole;
import dev.mcsrts.net.FortPlanView;
import dev.mcsrts.net.RtsNetwork;
import dev.mcsrts.net.UnitView;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class UnitOverlayRenderer {
    static final int BADGE_SIZE = 13;
    static final int BADGE_OFFSET_Y = 19;
    private static final ResourceLocation MOVE_MARKER_TEX = new ResourceLocation("mcs", "textures/gui/map_point.png");
    private static final ResourceLocation ATTACK_MARKER_TEX = new ResourceLocation("mcs", "textures/gui/attack_point.png");

    private static final String[][] ROLE_ICONS = {
            {
                    ".........",
                    "......##.",
                    ".....##..",
                    "########.",
                    "#######..",
                    "##.#.....",
                    "#..##....",
                    ".........",
                    "........."
            },
            {
                    ".........",
                    "...###...",
                    "...###...",
                    ".#######.",
                    ".#######.",
                    ".#######.",
                    "...###...",
                    "...###...",
                    "........."
            },
            {
                    ".........",
                    ".#..#..#.",
                    "###.#.###",
                    "###.#.###",
                    "###.#.###",
                    "###.#.###",
                    ".........",
                    "###.#.###",
                    "........."
            },
            {
                    "....#....",
                    "..#####..",
                    ".#..#..#.",
                    ".#.....#.",
                    "###.#.###",
                    ".#.....#.",
                    ".#..#..#.",
                    "..#####..",
                    "....#...."
            }
    };

    private static final String[] DOWN_ICON = {
            ".........",
            "...###...",
            "...###...",
            "...###...",
            "...###...",
            "....#....",
            ".........",
            "...###...",
            "........."
    };

    private static final List<ClickPulse> PULSES = new ArrayList<>();

    private UnitOverlayRenderer() {
    }

    static void addClickPulse(Vec3 pos, boolean attack) {
        PULSES.add(new ClickPulse(pos, attack, Util.getMillis()));
    }

    static String[] roleIcon(UnitRole role) {
        return ROLE_ICONS[role.ordinal()];
    }

    static void renderWorldOverlays(GuiGraphics g, UnitView hoveredUnit) {
        List<UnitView> units = RtsClient.allUnits();
        Map<Integer, UnitView> byId = new HashMap<>();
        units.forEach(u -> byId.put(u.entityId(), u));
        long now = Util.getMillis();

        FortPlanRenderer.drawActivePlans(g);
        PveHud.drawWorldMarkers(g);
        g.flush();

        for (UnitView unit : units) {
            drawSelectionRing(g, unit, hoveredUnit);
        }
        for (UnitView unit : units) {
            if (unit.ally() && !unit.incapacitated()) {
                drawOrderLine(g, unit, byId.get(unit.attackTargetId()), now);
            }
        }
        drawPulses(g, now);
        drawWaypointsAndTargets(g, units, byId);

        for (UnitView unit : units) {
            drawUnitBadge(g, unit, hoveredUnit != null && unit.entityId() == hoveredUnit.entityId());
        }
        for (UnitView unit : units) {
            float[] headProj = RtsClient.camera.worldToScreen(
                    RtsClient.interpPos(unit).add(0.0, RtsClient.entityHeight(unit), 0.0));
            if (headProj != null) {
                Bubbles.drawBubble(g, unit.entityId(), Math.round(headProj[0]), Math.round(headProj[1]) - BADGE_OFFSET_Y - 9, 0.6F);
            }
        }
    }

    private static void drawSelectionRing(GuiGraphics g, UnitView unit, UnitView hovered) {
        boolean selected = RtsClient.selectedIds.contains(unit.entityId());
        boolean isHovered = hovered != null && hovered.entityId() == unit.entityId();
        Vec3 ringPos = adjustRingHeight(RtsClient.interpPos(unit));
        if (ringPos == null) {
            return;
        }
        Vec3 ground = ringPos.add(0.0, 0.05, 0.0);
        int color = unit.incapacitated()
                ? UiTheme.HUD_WHEEL_FLAT
                : (unit.ally() ? (selected ? UiTheme.WHITE : UiTheme.HUD_COMPASS) : UiTheme.HUD_WHEEL_RIM);
        if (selected) {
            drawCircle(g, ground, 0.75, 2.0F, color, 0);
            double angleBase = Util.getMillis() / 900.0;
            for (int tick = 0; tick < 4; ++tick) {
                double ang = angleBase + tick * Math.PI / 2.0;
                drawSegmentWithShadow(
                        g,
                        ground.add(Math.cos(ang) * 0.95, 0.0, Math.sin(ang) * 0.95),
                        ground.add(Math.cos(ang) * 1.3, 0.0, Math.sin(ang) * 1.3),
                        2.0F,
                        color);
            }
        } else {
            drawCircle(g, ground, isHovered ? 0.8 : 0.65, isHovered ? 2.0F : 1.2F, color, unit.ally() ? 0 : 2);
        }
    }

    private static Vec3 adjustRingHeight(Vec3 pos) {
        int bx = Mth.floor(pos.x);
        int bz = Mth.floor(pos.z);
        for (FortPlanView plan : RtsNetwork.plans) {
            for (BlockPos fp : plan.footprints()) {
                if (fp.getX() == bx && fp.getZ() == bz && pos.y <= fp.getY() - 0.5) {
                    return plan.type().roofed() ? null : new Vec3(pos.x, fp.getY(), pos.z);
                }
            }
        }
        return pos;
    }

    private static void drawOrderLine(GuiGraphics g, UnitView unit, UnitView target, long nowMs) {
        boolean selected = RtsClient.selectedIds.contains(unit.entityId());
        float dashOffset = (nowMs % 640L) / 640.0F * 8.0F;
        int alpha = selected ? 255 : 150;
        Vec3 start = RtsClient.interpPos(unit).add(0.0, 0.1, 0.0);

        if (unit.order() == UnitView.OrderMode.ATTACK && target != null) {
            Vec3 targetPos = RtsClient.interpPos(target);
            if (unit.path().isEmpty()) {
                drawDashedPath(
                        g,
                        List.of(
                                start.add(0.0, RtsClient.entityHeight(unit) * 0.6, 0.0),
                                targetPos.add(0.0, RtsClient.entityHeight(target) * 0.6, 0.0)),
                        UiTheme.withAlpha(UiTheme.HUD_WHEEL_RIM, alpha),
                        selected ? 1.6F : 1.0F,
                        dashOffset);
            } else {
                drawDashedPath(
                        g,
                        buildPolyline(start, unit.path(), targetPos),
                        UiTheme.withAlpha(UiTheme.HUD_WHEEL_RIM, alpha),
                        selected ? 2.0F : 1.2F,
                        dashOffset);
            }
        } else if (unit.order() == UnitView.OrderMode.BUILD && !unit.path().isEmpty()) {
            drawDashedPath(
                    g,
                    buildPolyline(start, unit.path(), unit.path().get(unit.path().size() - 1)),
                    UiTheme.withAlpha(UiTheme.GREEN_ACCENT, alpha),
                    1.2F,
                    dashOffset);
        } else if (unit.order() == UnitView.OrderMode.MOVE) {
            drawDashedPath(
                    g,
                    buildPolyline(start, unit.path(), unit.targetPos()),
                    UiTheme.withAlpha(selected ? UiTheme.WHITE : UiTheme.HUD_COMPASS, alpha),
                    selected ? 2.0F : 1.2F,
                    dashOffset);
        }
    }

    private static List<Vec3> buildPolyline(Vec3 origin, List<Vec3> waypoints, Vec3 end) {
        List<Vec3> pts = new ArrayList<>();
        pts.add(origin);
        for (int i = 0; i < waypoints.size(); ++i) {
            if (i != 0 || !(waypoints.get(i).distanceToSqr(origin) < 2.0)) {
                pts.add(waypoints.get(i).add(0.0, 0.1, 0.0));
            }
        }
        pts.add(end.add(0.0, 0.1, 0.0));
        return pts;
    }

    private static void drawWaypointsAndTargets(GuiGraphics g, List<UnitView> units, Map<Integer, UnitView> byId) {
        List<Integer> attackedIds = new ArrayList<>();
        List<float[]> selectedMoveScreenPts = new ArrayList<>();

        for (UnitView unit : units) {
            if (!unit.ally() || unit.incapacitated()) {
                continue;
            }
            if (unit.order() == UnitView.OrderMode.MOVE) {
                Vec3 goal = unit.targetPos().add(0.0, 0.05, 0.0);
                if (RtsClient.selectedIds.contains(unit.entityId())) {
                    drawCircle(g, goal, 0.45, 1.5F, UiTheme.WHITE, 0);
                    float[] proj = RtsClient.camera.worldToScreen(goal);
                    if (proj != null) {
                        selectedMoveScreenPts.add(proj);
                    }
                } else {
                    drawCircle(g, goal, 0.25, 1.5F, UiTheme.HUD_COMPASS, 0, 4);
                }
            } else if (unit.order() == UnitView.OrderMode.ATTACK
                    && byId.containsKey(unit.attackTargetId())
                    && !attackedIds.contains(unit.attackTargetId())) {
                attackedIds.add(unit.attackTargetId());
            }
        }

        for (int targetId : attackedIds) {
            double radius = 0.95 + Math.sin(Util.getMillis() / 150.0) * 0.12;
            drawCircle(
                    g,
                    RtsClient.interpPos(byId.get(targetId)).add(0.0, 0.05, 0.0),
                    radius,
                    1.6F,
                    UiTheme.HUD_WHEEL_RIM,
                    2);
        }

        g.flush();
        for (float[] pt : selectedMoveScreenPts) {
            g.blit(MOVE_MARKER_TEX, (int) pt[0] - 8, (int) pt[1] - 15, 0.0F, 0.0F, 16, 16, 16, 16);
        }
        for (int targetId : attackedIds) {
            UnitView target = byId.get(targetId);
            float[] proj = RtsClient.camera.worldToScreen(
                    RtsClient.interpPos(target).add(0.0, RtsClient.entityHeight(target), 0.0));
            if (proj != null) {
                int bob = (int) (Math.sin(Util.getMillis() / 150.0) * 2.0);
                g.blit(ATTACK_MARKER_TEX, (int) proj[0] - 8, (int) proj[1] - 41 + bob, 0.0F, 0.0F, 16, 16, 16, 16);
            }
        }
    }

    private static void drawPulses(GuiGraphics g, long nowMs) {
        PULSES.removeIf(p -> nowMs - p.createdAtMs > 600L);
        for (ClickPulse pulse : PULSES) {
            float progress = (nowMs - pulse.createdAtMs) / 600.0F;
            int color = UiTheme.withAlpha(pulse.attack ? UiTheme.HUD_WHEEL_RIM : UiTheme.WHITE, (int) (255.0F * (1.0F - progress)));
            drawCircle(g, pulse.pos.add(0.0, 0.06, 0.0), 0.3 + progress * 1.8, 2.5F * (1.0F - progress) + 0.5F, color, 0);
            drawCircle(g, pulse.pos.add(0.0, 0.06, 0.0), 0.2 + progress * 0.9, 1.0F, color, 0);
        }
    }

    private static void drawUnitBadge(GuiGraphics g, UnitView unit, boolean hovered) {
        float[] headProj = RtsClient.camera.worldToScreen(
                RtsClient.interpPos(unit).add(0.0, RtsClient.entityHeight(unit), 0.0));
        if (headProj == null) {
            return;
        }
        int x = Math.round(headProj[0]) - 6;
        int y = Math.round(headProj[1]) - BADGE_OFFSET_Y;
        boolean selected = RtsClient.selectedIds.contains(unit.entityId());
        boolean blink = unit.incapacitated() && Util.getMillis() / 400L % 2L == 0L;
        int bgColor = unit.incapacitated()
                ? (blink ? UiTheme.HUD_WHEEL_LEAK : UiTheme.HUD_WHEEL_FLAT)
                : (unit.ally() ? (selected ? UiTheme.INK : UiTheme.CARD) : UiTheme.HUD_WHEEL_RIM);
        int fgColor = unit.incapacitated()
                ? UiTheme.INK
                : (unit.ally() ? (selected ? UiTheme.CARD : UiTheme.INK) : UiTheme.WHITE);

        UiTheme.fillRounded(g, x + 1, y + 2, BADGE_SIZE, BADGE_SIZE, 0x46000000);
        if (selected || hovered) {
            UiTheme.fillRounded(g, x - 2, y - 2, 17, 17, selected ? UiTheme.WHITE : UiTheme.PALE);
        }
        UiTheme.fillRounded(g, x, y, BADGE_SIZE, BADGE_SIZE, bgColor);
        UiTheme.drawBitmap(g, unit.incapacitated() ? DOWN_ICON : roleIcon(unit.role()), x + 2, y + 2, fgColor);

        for (int row = 0; row < 3; ++row) {
            g.fill(x + 4 + row, y + BADGE_SIZE + row, x + BADGE_SIZE - 4 - row, y + BADGE_SIZE + row + 1, bgColor);
        }

        float hpRatio = Math.max(0.0F, Math.min(1.0F, unit.health() / unit.maxHealth()));
        int hpColor = hpRatio > 0.6F
                ? (unit.ally() ? UiTheme.HUD_COMPASS : UiTheme.HUD_WHEEL_RIM)
                : (hpRatio > 0.3F ? UiTheme.HUD_WHEEL_LEAK : UiTheme.HUD_WHEEL_FLAT);

        if (!unit.incapacitated() && unit.stance() != Stances.Stance.STAND) {
            boolean prone = unit.stance() == Stances.Stance.PRONE;
            UiTheme.fillRounded(g, x + BADGE_SIZE - 2, y + BADGE_SIZE - 5, 9, 7, 0xE0101010);
            if (prone) {
                g.fill(x + BADGE_SIZE, y + BADGE_SIZE - 2, x + BADGE_SIZE + 5, y + BADGE_SIZE, UiTheme.WHITE);
            } else {
                g.fill(x + BADGE_SIZE, y + BADGE_SIZE - 3, x + BADGE_SIZE + 1, y + BADGE_SIZE - 2, UiTheme.WHITE);
                g.fill(x + BADGE_SIZE + 1, y + BADGE_SIZE - 2, x + BADGE_SIZE + 2, y + BADGE_SIZE - 1, UiTheme.WHITE);
                g.fill(x + BADGE_SIZE + 2, y + BADGE_SIZE - 1, x + BADGE_SIZE + 3, y + BADGE_SIZE, UiTheme.WHITE);
                g.fill(x + BADGE_SIZE + 3, y + BADGE_SIZE - 2, x + BADGE_SIZE + 4, y + BADGE_SIZE - 1, UiTheme.WHITE);
                g.fill(x + BADGE_SIZE + 4, y + BADGE_SIZE - 3, x + BADGE_SIZE + 5, y + BADGE_SIZE - 2, UiTheme.WHITE);
            }
        }

        if (!unit.incapacitated() && unit.ammoPercent() < 25 && (unit.ammoPercent() > 0 || Util.getMillis() / 400L % 2L == 0L)) {
            int ammoColor = unit.ammoPercent() == 0 ? UiTheme.HUD_WHEEL_FLAT : UiTheme.HUD_WHEEL_LEAK;
            UiTheme.fillRounded(g, x - 5, y + BADGE_SIZE - 6, 7, 9, 0xE0101010);
            g.fill(x - 2, y + BADGE_SIZE - 5, x - 1, y + BADGE_SIZE - 4, ammoColor);
            g.fill(x - 3, y + BADGE_SIZE - 4, x, y + BADGE_SIZE + 2, ammoColor);
        }

        g.fill(x - 1, y - 6, x + BADGE_SIZE + 1, y - 3, 0xC0000000);
        g.fill(x, y - 5, x + Math.max(1, Math.round(BADGE_SIZE * hpRatio)), y - 4, hpColor);
    }

    private static void drawSegmentWithShadow(GuiGraphics g, Vec3 a, Vec3 b, float width, int color) {
        float[] sa = RtsClient.camera.worldToScreen(a);
        float[] sb = RtsClient.camera.worldToScreen(b);
        if (sa != null && sb != null) {
            drawLineWithShadow(g, sa[0], sa[1], sb[0], sb[1], width, color);
        }
    }

    private static void drawLineWithShadow(
            GuiGraphics g, float x1, float y1, float x2, float y2, float width, int color) {
        UiTheme.drawLine(g, x1 + 1.0F, y1 + 1.0F, x2 + 1.0F, y2 + 1.0F, width, ((color >>> 24) * 90 / 255) << 24);
        UiTheme.drawLine(g, x1, y1, x2, y2, width, color);
    }

    private static void drawCircle(GuiGraphics g, Vec3 center, double radius, float width, int color, int gapInterval) {
        drawCircle(g, center, radius, width, color, gapInterval, 28);
    }

    private static void drawCircle(
            GuiGraphics g, Vec3 center, double radius, float width, int color, int gapInterval, int segments) {
        for (int i = 0; i < segments; ++i) {
            if (gapInterval > 0 && i % (gapInterval + 1) == gapInterval) {
                continue;
            }
            double a0 = i * Math.PI * 2.0 / segments;
            double a1 = (i + 1) * Math.PI * 2.0 / segments;
            drawSegmentWithShadow(
                    g,
                    center.add(Math.cos(a0) * radius, 0.0, Math.sin(a0) * radius),
                    center.add(Math.cos(a1) * radius, 0.0, Math.sin(a1) * radius),
                    width,
                    color);
        }
    }

    private static void drawDashedPath(GuiGraphics g, List<Vec3> path, int color, float width, float phase) {
        float dashOn = 5.0F;
        float dashPeriod = 8.0F;
        float cursor = dashPeriod - phase % dashPeriod;

        for (int i = 0; i + 1 < path.size(); ++i) {
            float[] p0 = RtsClient.camera.worldToScreen(path.get(i));
            float[] p1 = RtsClient.camera.worldToScreen(path.get(i + 1));
            if (p0 == null || p1 == null) {
                continue;
            }
            float dx = p1[0] - p0[0];
            float dy = p1[1] - p0[1];
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            if (len < 0.5F || len > 4 * Minecraft.getInstance().getWindow().getWidth()) {
                continue;
            }
            for (float pos = 0.0F; pos < len - 0.01F; ) {
                float mod = cursor % dashPeriod;
                boolean drawing = mod < dashOn;
                float step = Math.max(0.05F, Math.min(drawing ? dashOn - mod : dashPeriod - mod, len - pos));
                if (drawing) {
                    drawLineWithShadow(
                            g,
                            p0[0] + dx * pos / len,
                            p0[1] + dy * pos / len,
                            p0[0] + dx * (pos + step) / len,
                            p0[1] + dy * (pos + step) / len,
                            width,
                            color);
                }
                pos += step;
                cursor += step;
            }
        }
    }

    private record ClickPulse(Vec3 pos, boolean attack, long createdAtMs) {
    }
}
