package dev.mcsrts.client;

import dev.mcsrts.fort.FortTemplates;
import dev.mcsrts.fort.FortType;
import dev.mcsrts.fort.LineRasterizer;
import dev.mcsrts.net.FortPlanView;
import dev.mcsrts.net.RtsNetwork;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

final class FortPlanRenderer {
    private FortPlanRenderer() {
    }

    static void drawActivePlans(GuiGraphics g) {
        for (FortPlanView plan : RtsNetwork.plans) {
            if (plan.isComplete()) {
                continue;
            }
            drawCellsOverlay(g, plan.footprints(), UiTheme.GREEN_ACCENT);
            BlockPos mid = plan.footprints().get(plan.footprints().size() / 2);
            float[] proj = RtsClient.camera.worldToScreen(Vec3.atBottomCenterOf(mid).add(0.0, 0.6, 0.0));
            if (proj != null) {
                String label = I18n.get("mcsrts.fort." + plan.type().key)
                        + "  "
                        + (plan.builtCount() * 100 / Math.max(1, plan.totalCount()))
                        + "%";
                int cardW = UiTheme.textWidth(label) + 10;
                int cardX = Math.round(proj[0]) - cardW / 2;
                int cardY = Math.round(proj[1]) - 16;
                UiTheme.drawCard(g, cardX, cardY, cardW, 14);
                UiTheme.drawText(g, label, cardX + 5, cardY + 3, UiTheme.INK);
                g.fill(
                        cardX + 3,
                        cardY + 11,
                        cardX + 3 + (cardW - 6) * plan.builtCount() / Math.max(1, plan.totalCount()),
                        cardY + 12,
                        UiTheme.GREEN_ACCENT);
            }
        }
    }

    static List<LineRasterizer.Cell> previewCells(FortType type, List<Vec3> points) {
        return type == FortType.TRENCH ? LineRasterizer.traceTrench(points) : LineRasterizer.traceLine(points);
    }

    static void drawLinePreview(GuiGraphics g, FortType type, List<Vec3> points) {
        List<BlockPos> blocks = new ArrayList<>();
        for (LineRasterizer.Cell cell : previewCells(type, points)) {
            blocks.add(surfacePos(cell));
        }
        drawCellsOverlay(g, blocks, UiTheme.GREEN_ACCENT);
    }

    static void drawPointPreview(GuiGraphics g, FortType type, Vec3 origin, int rotation) {
        int ox = (int) Math.floor(origin.x);
        int oz = (int) Math.floor(origin.z);
        int baseY = surfacePos(new LineRasterizer.Cell(ox, oz)).getY();
        List<BlockPos> footprintBlocks = new ArrayList<>();
        boolean flat = true;

        for (LineRasterizer.Cell cell : FortTemplates.footprints(type, ox, oz, rotation)) {
            BlockPos pos = surfacePos(cell);
            flat &= pos.getY() == baseY;
            footprintBlocks.add(pos);
        }
        drawCellsOverlay(g, footprintBlocks, flat ? UiTheme.GREEN_ACCENT : UiTheme.HUD_WHEEL_RIM);

        FortTemplates.GridOffset arrowDir = FortTemplates.template(type).origin();
        int[] tipOff = FortTemplates.rotateOffset(rotation, arrowDir.right(), arrowDir.forward());
        int[] baseOff = FortTemplates.rotateOffset(rotation, 0, 0);
        Vec3 fromWorld = new Vec3(ox + tipOff[0] + 0.5, baseY + 0.1, oz + tipOff[1] + 0.5);
        Vec3 toWorld = new Vec3(ox + baseOff[0] + 0.5, baseY + 0.1, oz + baseOff[1] + 0.5);
        float[] p0 = RtsClient.camera.worldToScreen(fromWorld);
        float[] p1 = RtsClient.camera.worldToScreen(toWorld);
        if (p0 != null && p1 != null) {
            UiTheme.drawLine(g, p0[0], p0[1], p1[0], p1[1], 2.5F, UiTheme.WHITE);
            double angle = Math.atan2(p1[1] - p0[1], p1[0] - p0[0]);
            for (double barb : new double[]{2.5, -2.5}) {
                UiTheme.drawLine(
                        g,
                        p1[0],
                        p1[1],
                        p1[0] + (float) Math.cos(angle + barb) * 8.0F,
                        p1[1] + (float) Math.sin(angle + barb) * 8.0F,
                        2.5F,
                        UiTheme.WHITE);
            }
        }
    }

    private static BlockPos surfacePos(LineRasterizer.Cell cell) {
        int y = Minecraft.getInstance().level.getHeight(Heightmap.Types.MOTION_BLOCKING, cell.x(), cell.z());
        return new BlockPos(cell.x(), y, cell.z());
    }

    private static void drawCellsOverlay(GuiGraphics g, List<BlockPos> cells, int color) {
        Set<Long> occupied = new HashSet<>();
        for (BlockPos pos : cells) {
            occupied.add(BlockPos.asLong(pos.getX(), 0, pos.getZ()));
        }
        int fillColor = UiTheme.withAlpha(color, 60);
        for (BlockPos pos : cells) {
            Vec3 corner = new Vec3(pos.getX(), pos.getY() + 0.04, pos.getZ());
            float[] p00 = RtsClient.camera.worldToScreen(corner);
            float[] p10 = RtsClient.camera.worldToScreen(corner.add(1.0, 0.0, 0.0));
            float[] p11 = RtsClient.camera.worldToScreen(corner.add(1.0, 0.0, 1.0));
            float[] p01 = RtsClient.camera.worldToScreen(corner.add(0.0, 0.0, 1.0));
            if (p00 != null && p10 != null && p11 != null && p01 != null) {
                UiTheme.drawQuad(g, p00, p01, p11, p10, fillColor);
            }
        }
        for (BlockPos pos : cells) {
            Vec3 corner = new Vec3(pos.getX(), pos.getY() + 0.05, pos.getZ());
            if (!occupied.contains(BlockPos.asLong(pos.getX(), 0, pos.getZ() - 1))) {
                drawEdge(g, corner, corner.add(1.0, 0.0, 0.0), color);
            }
            if (!occupied.contains(BlockPos.asLong(pos.getX(), 0, pos.getZ() + 1))) {
                drawEdge(g, corner.add(0.0, 0.0, 1.0), corner.add(1.0, 0.0, 1.0), color);
            }
            if (!occupied.contains(BlockPos.asLong(pos.getX() - 1, 0, pos.getZ()))) {
                drawEdge(g, corner, corner.add(0.0, 0.0, 1.0), color);
            }
            if (!occupied.contains(BlockPos.asLong(pos.getX() + 1, 0, pos.getZ()))) {
                drawEdge(g, corner.add(1.0, 0.0, 0.0), corner.add(1.0, 0.0, 1.0), color);
            }
        }
    }

    private static void drawEdge(GuiGraphics g, Vec3 a, Vec3 b, int color) {
        float[] sa = RtsClient.camera.worldToScreen(a);
        float[] sb = RtsClient.camera.worldToScreen(b);
        if (sa != null && sb != null) {
            UiTheme.drawLine(g, sa[0], sa[1], sb[0], sb[1], 2.0F, color);
        }
    }
}
