package dev.fieldlens.weapon;

import dev.fieldlens.FieldLens;
import dev.fieldlens.LensGeometry;
import dev.fieldlens.ScopePassBridge;
import dev.fieldlens.LensGeometry.Point;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class FollowZonesOverlay {
    private static final int[] COLORS = new int[]{-1336877968, -1327181241, -1326541268, -1327475371};

    private FollowZonesOverlay() {
    }

    public static void draw(GuiGraphics g) {
        if (ExperimentalAim.config.showFollowZones && ExperimentalAim.enabled() && !ScopePassBridge.secondary()) {
            WeaponCameraController c = ExperimentalAim.diagnostics();
            TrueCamSettings t = ExperimentalAim.config.trueCam;
            Minecraft mc = Minecraft.getInstance();
            double tan = Math.tan(Math.toRadians(FieldLens.RIG.opticalFov) * 0.5);
            double aspect = (double)g.guiWidth() / g.guiHeight();
            double k = FieldLens.settings().postProcessing ? FieldLens.profile().distortion * FieldLens.settings().optics : 0.0;

            for (int ring = 0; ring < 4; ring++) {
                double radius = ring == 0 ? t.green : (ring == 1 ? t.yellow : (ring == 2 ? t.orange : 1.0));
                int px = 0;
                int py = 0;

                for (int i = 0; i <= 96; i++) {
                    double a = i * Math.PI / 48.0;
                    double yaw = Math.atan(Math.tan(Math.toRadians(c.maxYaw)) * radius * Math.cos(a));
                    double pitch = Math.atan(Math.tan(Math.toRadians(c.maxPitch)) * radius * Math.sin(a) * Math.cos(yaw));
                    Point point = LensGeometry.display(Math.tan(yaw) / tan / aspect, -Math.tan(pitch) / Math.cos(yaw) / tan, k, aspect);
                    int x = (int)Math.round((point.x() + 1.0) * g.guiWidth() * 0.5);
                    int y = (int)Math.round((1.0 - point.y()) * g.guiHeight() * 0.5);
                    if (i > 0) {
                        line(g, px, py, x, y, COLORS[ring]);
                    }

                    px = x;
                    py = y;
                }
            }

            double yaw = Math.toRadians(c.yawOffset);
            double pitch = Math.toRadians(c.pitchOffset);
            Point point = LensGeometry.display(Math.tan(yaw) / tan / aspect, -Math.tan(pitch) / Math.cos(yaw) / tan, k, aspect);
            int x = (int)((point.x() + 1.0) * g.guiWidth() * 0.5);
            int y = (int)((1.0 - point.y()) * g.guiHeight() * 0.5);
            int cx = g.guiWidth() / 2;
            int cy = g.guiHeight() / 2;
            g.fill(cx - 2, cy, cx + 3, cy + 1, -1);
            g.fill(cx, cy - 2, cx + 1, cy + 3, -1);
            g.fill(x - 2, y - 2, x + 3, y + 3, -8064);
            String[] text = new String[]{
                String.format(Locale.ROOT, "TrueCam r %.3f  rate %.2f /s", c.radius, c.rate),
                String.format(Locale.ROOT, "yaw %.2f  pitch %.2f", c.yawOffset, c.pitchOffset),
                String.format(Locale.ROOT, "ADS %.2f  dt %.2f ms  %d FPS", c.adsProgress, c.deltaTime * 1000.0, mc.getFps())
            };
            g.fill(12, 22, Math.min(g.guiWidth() - 12, 270), 58, -1342177280);

            for (int i = 0; i < text.length; i++) {
                g.drawString(mc.font, text[i], 16, 25 + i * 10, 16777215, false);
            }
        }
    }

    private static void line(GuiGraphics g, int x, int y, int tx, int ty, int color) {
        int dx = Math.abs(tx - x);
        int dy = -Math.abs(ty - y);
        int sx = x < tx ? 1 : -1;
        int sy = y < ty ? 1 : -1;
        int error = dx + dy;

        for (int count = 0; count < 4096; count++) {
            if (x >= 0 && y >= 0 && x < g.guiWidth() && y < g.guiHeight()) {
                g.fill(x, y, x + 1, y + 1, color);
            }

            if (x == tx && y == ty) {
                break;
            }

            int e = 2 * error;
            if (e >= dy) {
                error += dy;
                x += sx;
            }

            if (e <= dx) {
                error += dx;
                y += sy;
            }
        }
    }
}
