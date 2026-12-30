package ivf.forge.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;

public final class AtgmScope {
   static final float LENS = 0.45F;
   static final float EDGE = 12.0F;
   private static final int HOUSING = -16777216;
   private static final int INK = -435154928;
   private static final int LIGHT = 1090519039;
   private static final int RIM = -14277082;
   public static final boolean ENABLED = !"false".equals(System.getProperty("ivf.atgmScope"));

   private AtgmScope() {
   }

   public static boolean shown() {
      return ENABLED && Minecraft.getInstance().options.getCameraType().isFirstPerson();
   }

   public static void draw(GuiGraphics g, int width, int height) {
      if (GunScope.ENABLED) {
         GunScope.film(g, "ATGM");
      } else {
         float cx = width / 2.0F;
         float cy = height / 2.0F;
         float r = Math.min(width, height) * 0.45F;
         float far = (float)Math.hypot(width, height);
         g.flush();
         RenderSystem.disableCull();
         annulus(g, cx, cy, r, far, -16777216, -16777216);
         annulus(g, cx, cy, r - 1.0F, r + 1.5F, -14277082, -14277082);
         annulus(g, cx, cy, r - 12.0F, r - 1.0F, 0, -1073741824);
         float gap = Math.max(7.0F, r * 0.09F);
         float post = r * 0.55F;
         float end = r - 2.0F;
         hbar(g, cx - end, cx - post, cy, 3.0F, -435154928);
         hbar(g, cx + post, cx + end, cy, 3.0F, -435154928);
         vbar(g, cx, cy + post, cy + end, 3.0F, -435154928);
         hbar(g, cx - post, cx - gap, cy + 1.0F, 1.0F, 1090519039);
         hbar(g, cx + gap, cx + post, cy + 1.0F, 1.0F, 1090519039);
         hbar(g, cx - post, cx - gap, cy, 1.0F, -435154928);
         hbar(g, cx + gap, cx + post, cy, 1.0F, -435154928);
         vbar(g, cx, cy + gap, cy + post, 1.0F, -435154928);
         vbar(g, cx, cy - r * 0.35F, cy - gap, 1.0F, -435154928);

         for (int k = 1; gap + k * r * 0.1F < post; k++) {
            float dx = gap + k * r * 0.1F;
            float h = k % 2 == 0 ? 5.0F : 3.0F;
            vbar(g, cx - dx, cy - h, cy, 1.0F, -435154928);
            vbar(g, cx + dx, cy - h, cy, 1.0F, -435154928);
         }

         annulus(g, cx, cy, gap * 0.7F - 0.5F, gap * 0.7F + 0.5F, -435154928, -435154928);
         quad(g, cx, cy, cx + 1.0F, cy + 1.0F, -435154928);
         g.flush();
         RenderSystem.enableCull();
      }
   }

   private static void hbar(GuiGraphics g, float x0, float x1, float y, float w, int color) {
      quad(g, x0, y - w / 2.0F + 0.5F, x1, y + w / 2.0F + 0.5F, color);
   }

   private static void vbar(GuiGraphics g, float x, float y0, float y1, float w, int color) {
      quad(g, x - w / 2.0F + 0.5F, y0, x + w / 2.0F + 0.5F, y1, color);
   }

   private static void quad(GuiGraphics g, float x0, float y0, float x1, float y1, int color) {
      VertexConsumer b = g.bufferSource().getBuffer(RenderType.gui());
      Matrix4f m = g.pose().last().pose();
      int a = color >>> 24;
      int red = color >> 16 & 0xFF;
      int green = color >> 8 & 0xFF;
      int blue = color & 0xFF;
      b.vertex(m, x0, y0, 0.0F).color(red, green, blue, a).endVertex();
      b.vertex(m, x0, y1, 0.0F).color(red, green, blue, a).endVertex();
      b.vertex(m, x1, y1, 0.0F).color(red, green, blue, a).endVertex();
      b.vertex(m, x1, y0, 0.0F).color(red, green, blue, a).endVertex();
   }

   private static void annulus(GuiGraphics g, float cx, float cy, float r0, float r1, int c0, int c1) {
      VertexConsumer b = g.bufferSource().getBuffer(RenderType.gui());
      Matrix4f m = g.pose().last().pose();
      int n = Math.max(64, Math.min(256, (int)(r1 / 3.0F)));

      for (int i = 0; i < n; i++) {
         double a0 = i * Math.PI * 2.0 / n;
         double a1 = (i + 1) * Math.PI * 2.0 / n;
         float cs0 = (float)Math.cos(a0);
         float sn0 = (float)Math.sin(a0);
         float cs1 = (float)Math.cos(a1);
         float sn1 = (float)Math.sin(a1);
         vertex(b, m, cx + cs0 * r0, cy + sn0 * r0, c0);
         vertex(b, m, cx + cs0 * r1, cy + sn0 * r1, c1);
         vertex(b, m, cx + cs1 * r1, cy + sn1 * r1, c1);
         vertex(b, m, cx + cs1 * r0, cy + sn1 * r0, c0);
      }
   }

   private static void vertex(VertexConsumer b, Matrix4f m, float x, float y, int color) {
      b.vertex(m, x, y, 0.0F).color(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, color >>> 24).endVertex();
   }
}
