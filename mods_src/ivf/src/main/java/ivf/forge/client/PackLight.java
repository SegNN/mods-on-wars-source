package ivf.forge.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

public final class PackLight {
   private static BufferBuilder builder;
   private static int light;
   private static float gain;

   private PackLight() {
   }

   public static void begin(ResourceLocation texture) {
      if (builder == null) {
         builder = new BufferBuilder(32768);
      }

      boolean mark = IrisCompat.additiveMark();
      light = 15728880 | (mark ? 256 : 0);
      gain = mark ? 0.6F : 0.45F;
      Minecraft.getInstance().gameRenderer.lightTexture().turnOnLightLayer();
      RenderSystem.setShader(IrisCompat::particleShader);
      RenderSystem.setShaderTexture(0, texture);
      RenderSystem.enableDepthTest();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.depthMask(false);
      RenderSystem.disableCull();
      builder.begin(Mode.QUADS, DefaultVertexFormat.PARTICLE);
   }

   public static void vertex(Matrix4f pose, float x, float y, float z, float u, float v, float r, float g, float b) {
      float a = Math.max(r, Math.max(g, b));
      if (a > 0.0F) {
         r /= a;
         g /= a;
         b /= a;
      }

      builder.vertex(pose, x, y, z).uv(u, v).color(r, g, b, Math.min(1.0F, a * gain)).uv2(light).endVertex();
   }

   public static void end() {
      try {
         if (builder != null && builder.building()) {
            BufferUploader.drawWithShader(builder.end());
         }
      } finally {
         if (builder != null && builder.building()) {
            builder.discard();
         }

         RenderSystem.enableCull();
         RenderSystem.depthMask(true);
         RenderSystem.disableBlend();
         Minecraft.getInstance().gameRenderer.lightTexture().turnOffLightLayer();
      }
   }
}
