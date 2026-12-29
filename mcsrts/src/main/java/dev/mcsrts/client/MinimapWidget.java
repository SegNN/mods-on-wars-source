package dev.mcsrts.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.math.Axis;
import dev.mcsrts.net.FortPlanView;
import dev.mcsrts.net.RtsNetwork;
import dev.mcsrts.net.UnitView;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;

final class MinimapWidget {
    private static final int MAP_TEX_SIZE = 128;
    private static final int DISPLAY_DIAMETER = 92;
    private static final float ISO_Y_SQUASH = 0.56F;
    static final int WIDTH = 140;
    static final int HEIGHT = 80;

    private static DynamicTexture texture;
    private static ResourceLocation textureId;
    private static Level lastLevel;
    private static int centerX;
    private static int centerZ;
    private static long lastRebuildMs;

    private int widgetCenterX;
    private int widgetCenterY;
    private double rotRad;

    private void refreshTerrainTexture() {
        Minecraft mc = Minecraft.getInstance();
        Vec3 camPos = RtsClient.camera.pos();
        long now = Util.getMillis();
        if (texture != null
                && lastLevel == mc.level
                && now - lastRebuildMs < 1000L
                && Math.abs(camPos.x - centerX) < 4.0
                && Math.abs(camPos.z - centerZ) < 4.0) {
            return;
        }
        if (texture == null) {
            texture = new DynamicTexture(MAP_TEX_SIZE, MAP_TEX_SIZE, false);
            textureId = mc.getTextureManager().register("mcsrts_minimap", texture);
        }

        lastLevel = mc.level;
        lastRebuildMs = now;
        centerX = Mth.floor(camPos.x);
        centerZ = Mth.floor(camPos.z);

        NativeImage pixels = texture.getPixels();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int px = 0; px < MAP_TEX_SIZE; ++px) {
            int wx = centerX - 64 + px;
            int prevHeight = Integer.MIN_VALUE;
            for (int pz = -1; pz < MAP_TEX_SIZE; ++pz) {
                int wz = centerZ - 64 + pz;
                boolean loaded = mc.level.hasChunk(wx >> 4, wz >> 4);
                int surfaceY = loaded ? mc.level.getHeight(Types.WORLD_SURFACE, wx, wz) - 1 : 0;
                if (pz >= 0) {
                    int abgr = -14146528;
                    if (loaded) {
                        MapColor color = mc.level.getBlockState(cursor.set(wx, surfaceY, wz))
                                .getMapColor(mc.level, cursor);
                        float shade = prevHeight != Integer.MIN_VALUE && surfaceY != prevHeight
                                ? (surfaceY > prevHeight ? 0.88F : 0.55F)
                                : 0.72F;
                        int r = (int) ((color.col >> 16 & 0xFF) * shade);
                        int g = (int) ((color.col >> 8 & 0xFF) * shade);
                        int b = (int) ((color.col & 0xFF) * shade);
                        abgr = 0xFF000000 | (b << 16) | (g << 8) | r;
                    }
                    pixels.setPixelRGBA(px, pz, abgr);
                }
                prevHeight = loaded ? surfaceY : Integer.MIN_VALUE;
            }
        }
        texture.upload();
    }

    void draw(GuiGraphics g, int x, int y, int screenW, int screenH) {
        UiTheme.drawCard(g, x, y, WIDTH, HEIGHT);
        this.widgetCenterX = x + WIDTH / 2;
        this.widgetCenterY = y + HEIGHT / 2;
        this.rotRad = Math.toRadians(180.0F - RtsClient.camera.smoothYaw());
        this.refreshTerrainTexture();

        g.flush();
        g.pose().pushPose();
        g.pose().translate((float) this.widgetCenterX, (float) this.widgetCenterY, 0.0F);
        g.pose().scale(1.0F, ISO_Y_SQUASH, 1.0F);
        g.pose().mulPose(Axis.ZP.rotation((float) this.rotRad));
        g.blit(
                textureId,
                -DISPLAY_DIAMETER / 2,
                -DISPLAY_DIAMETER / 2,
                DISPLAY_DIAMETER,
                DISPLAY_DIAMETER,
                0.0F,
                0.0F,
                MAP_TEX_SIZE,
                MAP_TEX_SIZE,
                MAP_TEX_SIZE,
                MAP_TEX_SIZE);
        g.pose().popPose();

        for (FortPlanView plan : RtsNetwork.plans) {
            for (BlockPos pos : plan.footprints()) {
                this.drawDot(
                        g, pos.getX() + 0.5, pos.getZ() + 0.5, 1, plan.isComplete() ? -9745877 : UiTheme.GREEN_ACCENT);
            }
        }

        for (RtsNetwork.PvePointView point : RtsNetwork.pveState.points()) {
            this.drawDot(g, point.pos().getX() + 0.5, point.pos().getZ() + 0.5, 7, UiTheme.WHITE);
            this.drawDot(g, point.pos().getX() + 0.5, point.pos().getZ() + 0.5, 5, PveHud.teamColor(point.owner()));
        }

        for (UnitView unit : RtsClient.allUnits()) {
            int color = unit.incapacitated()
                    ? UiTheme.HUD_WHEEL_FLAT
                    : (unit.ally()
                    ? (RtsClient.selectedIds.contains(unit.entityId()) ? UiTheme.WHITE : UiTheme.HUD_COMPASS)
                    : UiTheme.HUD_WHEEL_RIM);
            this.drawDot(g, unit.pos().x, unit.pos().z, 3, color);
        }

        float[][] cornersScreen = new float[4][];
        double[][] screenRect = {{0.0, 0.0}, {screenW, 0.0}, {screenW, screenH}, {0.0, screenH}};
        for (int i = 0; i < 4; ++i) {
            Vec3 ground = RtsClient.camera.screenToGround(screenRect[i][0], screenRect[i][1]);
            if (ground == null) {
                return;
            }
            cornersScreen[i] = this.worldToMap(
                    Mth.clamp(ground.x, centerX - 64.0, centerX + 64.0),
                    Mth.clamp(ground.z, centerZ - 64.0, centerZ + 64.0));
        }
        for (int i = 0; i < 4; ++i) {
            float[] a = cornersScreen[i];
            float[] b = cornersScreen[(i + 1) % 4];
            UiTheme.drawLine(g, a[0], a[1], b[0], b[1], 1.0F, UiTheme.WHITE);
        }

        float[] northPos = this.worldToMap(centerX, centerZ - 79.36);
        UiTheme.drawText(g, "N", Math.round(northPos[0]) - 2, Math.round(northPos[1]) - 4, UiTheme.GREY);
    }

    private float[] worldToMap(double wx, double wz) {
        double scale = (double) DISPLAY_DIAMETER / MAP_TEX_SIZE;
        double dx = (wx - centerX) * scale;
        double dz = (wz - centerZ) * scale;
        return new float[]{
                (float) (this.widgetCenterX + dx * Math.cos(this.rotRad) - dz * Math.sin(this.rotRad)),
                (float) (this.widgetCenterY + (dx * Math.sin(this.rotRad) + dz * Math.cos(this.rotRad)) * ISO_Y_SQUASH)
        };
    }

    private void drawDot(GuiGraphics g, double wx, double wz, int size, int color) {
        if (Math.abs(wx - centerX) > 64.0 || Math.abs(wz - centerZ) > 64.0) {
            return;
        }
        float[] pt = this.worldToMap(wx, wz);
        int left = Math.round(pt[0] - size / 2.0F);
        int top = Math.round(pt[1] - size / 2.0F);
        g.fill(left, top, left + size, top + size, color);
    }

    Vec3 screenToWorld(double mx, double my) {
        double scale = (double) DISPLAY_DIAMETER / MAP_TEX_SIZE;
        double rx = mx - this.widgetCenterX;
        double ry = (my - this.widgetCenterY) / ISO_Y_SQUASH;
        double dx = (rx * Math.cos(this.rotRad) + ry * Math.sin(this.rotRad)) / scale;
        double dz = (-rx * Math.sin(this.rotRad) + ry * Math.cos(this.rotRad)) / scale;
        if (Math.abs(dx) > 64.0 || Math.abs(dz) > 64.0) {
            return null;
        }
        return new Vec3(centerX + dx, RtsClient.camera.pos().y, centerZ + dz);
    }
}
