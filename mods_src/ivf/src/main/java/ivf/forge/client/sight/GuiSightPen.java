package ivf.forge.client.sight;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

public final class GuiSightPen extends SightPen {
   private static final RenderType[] PICTURES = new RenderType[]{
      RenderType.text(new ResourceLocation("ivf", "textures/gui/sight/letters.png")),
      RenderType.text(new ResourceLocation("ivf", "textures/gui/sight/rounds.png"))
   };
   private static final float[][] SIZES = new float[][]{{160.0F, 120.0F}, {176.0F, 39.0F}};
   private static final GuiSightPen PEN = new GuiSightPen();
   private GuiGraphics g;
   private Matrix4f pose;
   private RenderType batch;
   private VertexConsumer to;

   private GuiSightPen() {
   }

   public static GuiSightPen begin(GuiGraphics g) {
      g.flush();
      RenderSystem.disableCull();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      float k = (float)(1.0 / Minecraft.getInstance().getWindow().getGuiScale());
      g.pose().pushPose();
      g.pose().scale(k, k, 1.0F);
      PEN.g = g;
      PEN.pose = g.pose().last().pose();
      PEN.batch = null;
      return PEN;
   }

   public void end() {
      this.g.flush();
      this.g.pose().popPose();
      RenderSystem.enableCull();
      this.g = null;
      this.pose = null;
      this.batch = null;
      this.to = null;
   }

   private VertexConsumer batch(RenderType type) {
      if (type != this.batch) {
         this.to = this.g.bufferSource().getBuffer(type);
         this.batch = type;
         RenderSystem.disableCull();
      }

      return this.to;
   }

   @Override
   public void quad(float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3, int c0, int c1, int c2, int c3) {
      VertexConsumer b = this.batch(RenderType.gui());
      this.vertex(b, x0, y0, c0);
      this.vertex(b, x1, y1, c1);
      this.vertex(b, x2, y2, c2);
      this.vertex(b, x3, y3, c3);
   }

   private void vertex(VertexConsumer b, float x, float y, int c) {
      b.vertex(this.pose, x, y, 0.0F).color(c >> 16 & 0xFF, c >> 8 & 0xFF, c & 0xFF, c >>> 24).endVertex();
   }

   @Override
   public void image(int picture, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, int color) {
      VertexConsumer b = this.batch(PICTURES[picture]);
      float w = SIZES[picture][0];
      float h = SIZES[picture][1];
      this.corner(b, x0, y0, u0 / w, v0 / h, color);
      this.corner(b, x0, y1, u0 / w, v1 / h, color);
      this.corner(b, x1, y1, u1 / w, v1 / h, color);
      this.corner(b, x1, y0, u1 / w, v0 / h, color);
   }

   private void corner(VertexConsumer b, float x, float y, float u, float v, int c) {
      b.vertex(this.pose, x, y, 0.0F).color(c >> 16 & 0xFF, c >> 8 & 0xFF, c & 0xFF, c >>> 24).uv(u, v).uv2(15728880).endVertex();
   }
}
