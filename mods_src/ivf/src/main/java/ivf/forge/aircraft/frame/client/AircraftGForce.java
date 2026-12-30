package ivf.forge.aircraft.frame.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import ivf.forge.aircraft.frame.AircraftEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class AircraftGForce {
   private static final double EASE = 0.1;
   private static final float TUNNEL = 0.65F;
   private static final float TUNNEL_RADIUS = 0.16F;
   private static final float SOFT_EDGE = 0.45F;
   private static final int SEGMENTS = 64;
   private static float vision;
   private static float red;
   private static long lastNanos;
   private static int shownAircraft = -1;
   private static int shownStation = -1;
   private static long drawn;

   private AircraftGForce() {
   }

   private static AircraftEntity seated(Minecraft mc) {
      return mc.level != null && mc.player != null && mc.player.getVehicle() instanceof AircraftEntity e && e.crewStation(mc.player) >= 0 ? e : null;
   }

   public static boolean hidesHud(AircraftEntity e) {
      Minecraft mc = Minecraft.getInstance();
      int station = mc.player == null ? -1 : e.crewStation(mc.player);
      return station >= 0 && (e.crewUnconscious(station) || vision > 0.85F);
   }

   public static float vision() {
      return vision;
   }

   public static long drawn() {
      return drawn;
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         long now = System.nanoTime();
         double dt = lastNanos == 0L ? 0.0 : Math.min(0.1, (now - lastNanos) / 1.0E9);
         lastNanos = now;
         AircraftEntity e = seated(mc);
         int station = e == null ? -1 : e.crewStation(mc.player);
         if (e == null || e.getId() != shownAircraft || station != shownStation) {
            red = 0.0F;
            vision = 0.0F;
            shownAircraft = e == null ? -1 : e.getId();
            shownStation = station;
            if (e == null) {
               return;
            }
         }

         float k = (float)(1.0 - Math.exp(-dt / 0.1));
         vision = vision + ((e.crewUnconscious(station) ? 1.0F : e.crewVision(station)) - vision) * k;
         red = red + (e.crewRedout(station) - red) * k;
         if (mc.screen == null && mc.options.getCameraType().isFirstPerson() && (!(vision < 0.003F) || !(red < 0.003F))) {
            draw(mc.getWindow().getWidth(), mc.getWindow().getHeight(), vision, red);
            drawn++;
         }
      }
   }

   public static void draw(float w, float h, float v, float r) {
      RenderSystem.backupProjectionMatrix();
      RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0.0F, w, h, 0.0F, -1000.0F, 1000.0F), VertexSorting.ORTHOGRAPHIC_Z);
      PoseStack stack = RenderSystem.getModelViewStack();
      stack.pushPose();
      stack.setIdentity();
      RenderSystem.applyModelViewMatrix();
      RenderSystem.disableCull();
      RenderSystem.disableDepthTest();
      RenderSystem.depthMask(false);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);

      try {
         Matrix4f m = new Matrix4f();
         float cx = w / 2.0F;
         float cy = h / 2.0F;
         float half = (float)Math.hypot(w, h) / 2.0F;
         float far = half * 1.5F;
         if (v > 0.0F) {
            float field = 1.0F - Math.min(1.0F, v / 0.65F);
            float inner = half * (0.16F + 0.94000006F * field);
            float edge = Math.min(1.0F, v / 0.15F) * 0.97F;
            float dim = Math.max(0.0F, Math.min(1.0F, (v - 0.55F) / 0.45F));
            fill(m, w, h, 8026746, 0.35F * Math.min(1.0F, v / 0.5F) * (1.0F - dim));
            ring(m, cx, cy, inner, inner + half * 0.45F, 657930, 0.0F, edge);
            ring(m, cx, cy, inner + half * 0.45F, far, 657930, edge, edge);
            if (dim > 0.0F) {
               fill(m, w, h, 0, dim);
            }
         }

         if (r > 0.0F) {
            fill(m, w, h, 11010048, 0.72F * r);
            ring(m, cx, cy, half * 0.45F, half, 3145728, 0.0F, 0.6F * r);
            ring(m, cx, cy, half, far, 3145728, 0.6F * r, 0.6F * r);
         }
      } finally {
         RenderSystem.depthMask(true);
         RenderSystem.enableDepthTest();
         RenderSystem.disableBlend();
         RenderSystem.enableCull();
         stack.popPose();
         RenderSystem.applyModelViewMatrix();
         RenderSystem.restoreProjectionMatrix();
      }
   }

   private static void fill(Matrix4f m, float w, float h, int rgb, float a) {
      if (!(a <= 0.0F)) {
         BufferBuilder b = Tesselator.getInstance().getBuilder();
         b.begin(Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
         float R = (rgb >> 16 & 0xFF) / 255.0F;
         float G = (rgb >> 8 & 0xFF) / 255.0F;
         float B = (rgb & 0xFF) / 255.0F;
         b.vertex(m, 0.0F, 0.0F, 0.0F).color(R, G, B, a).endVertex();
         b.vertex(m, 0.0F, h, 0.0F).color(R, G, B, a).endVertex();
         b.vertex(m, w, 0.0F, 0.0F).color(R, G, B, a).endVertex();
         b.vertex(m, w, h, 0.0F).color(R, G, B, a).endVertex();
         BufferUploader.drawWithShader(b.end());
      }
   }

   private static void ring(Matrix4f m, float cx, float cy, float r0, float r1, int rgb, float a0, float a1) {
      if ((!(a0 <= 0.0F) || !(a1 <= 0.0F)) && !(r1 <= r0)) {
         BufferBuilder b = Tesselator.getInstance().getBuilder();
         b.begin(Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
         float R = (rgb >> 16 & 0xFF) / 255.0F;
         float G = (rgb >> 8 & 0xFF) / 255.0F;
         float B = (rgb & 0xFF) / 255.0F;

         for (int i = 0; i <= 64; i++) {
            double t = (Math.PI * 2) * i / 64.0;
            float c = (float)Math.cos(t);
            float s = (float)Math.sin(t);
            b.vertex(m, cx + c * r0, cy + s * r0, 0.0F).color(R, G, B, a0).endVertex();
            b.vertex(m, cx + c * r1, cy + s * r1, 0.0F).color(R, G, B, a1).endVertex();
         }

         BufferUploader.drawWithShader(b.end());
      }
   }
}
