package ivf.forge.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexBuffer.Usage;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.logging.LogUtils;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.physics.tracks.TrackedSpec;
import java.io.IOException;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.slf4j.Logger;

public final class Bmp2Optics {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static ShaderInstance shader;
   private static TextureTarget target;
   private static VertexBuffer triangle;
   private static boolean broken;

   private Bmp2Optics() {
   }

   static int mode() {
      Minecraft mc = Minecraft.getInstance();
      if (Bmp2Client.optics && mc.player != null && mc.options.getCameraType() == CameraType.FIRST_PERSON && mc.player.getVehicle() instanceof Bmp2Entity e) {
         int seat = e.seat(mc.player);
         if (seat < 0) {
            return -1;
         } else {
            return e.spec().optics().periscopes().containsKey(seat)
               ? 0
               : (seat == e.gunnerSeat() ? 1 : (e.turretSeat(seat) && e.spec().seat(seat).role() == TrackedSpec.SeatRole.COMMANDER ? 2 : -1));
         }
      } else {
         return -1;
      }
   }

   private static void glass() {
      int mode = mode();
      if (mode >= 0 && (mode <= 0 || !GunScope.ENABLED) && !broken && shader != null && !IrisCompat.shaderPackInUse()) {
         Minecraft mc = Minecraft.getInstance();
         RenderTarget main = mc.getMainRenderTarget();

         try {
            ensure(main);
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableBlend();
            RenderSystem.disableCull();
            RenderSystem.colorMask(true, true, true, true);
            shader.safeGetUniform("ScreenSize").set((float)main.width, (float)main.height);
            shader.safeGetUniform("Time").set((float)(System.nanoTime() % 1000000000000L) / 1.0E9F);
            draw(main, target, -1);
            draw(target, main, mode);
            main.bindWrite(true);
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
         } catch (Error | RuntimeException var6) {
            broken = true;
            LOGGER.error("IVF BMP-2 optics pass failed; the optics are drawn without glass from now on", var6);

            try {
               main.bindWrite(true);
               RenderSystem.enableCull();
               RenderSystem.depthMask(true);
               RenderSystem.enableDepthTest();
            } catch (RuntimeException var5) {
            }
         }
      }
   }

   private static void draw(RenderTarget from, RenderTarget to, int mode) {
      to.bindWrite(true);
      shader.setSampler("SceneSampler", from.getColorTextureId());
      shader.safeGetUniform("Mode").set((float)mode);
      shader.apply();
      triangle.bind();
      triangle.draw();
      VertexBuffer.unbind();
      shader.clear();
   }

   private static void ensure(RenderTarget main) {
      if (target == null) {
         target = new TextureTarget(main.width, main.height, false, Minecraft.ON_OSX);
         target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
      } else if (target.width != main.width || target.height != main.height) {
         target.resize(main.width, main.height, Minecraft.ON_OSX);
      }

      if (triangle == null) {
         BufferBuilder builder = new BufferBuilder(64);
         builder.begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION);
         builder.vertex(-1.0, -1.0, 0.0).endVertex();
         builder.vertex(3.0, -1.0, 0.0).endVertex();
         builder.vertex(-1.0, 3.0, 0.0).endVertex();
         triangle = new VertexBuffer(Usage.STATIC);
         triangle.bind();
         triangle.upload(builder.end());
         VertexBuffer.unbind();
      }
   }

   static void reticle(GuiGraphics g, int width, int height) {
      if (mode() == 1 && !Bmp2Client.atgmScope()) {
         if (!GunScope.active()) {
            int cx = width / 2;
            int cy = height / 2;
            int ink = -535817200;

            for (int i = 0; i < 7; i++) {
               g.fill(cx - i - 1, cy + i, cx - i, cy + i + 1, ink);
               g.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, ink);
            }

            int span = Math.min(width, height) * 38 / 100;
            g.fill(cx - span, cy, cx - 12, cy + 1, ink);
            g.fill(cx + 12, cy, cx + span, cy + 1, ink);
            int step = Math.max(6, span / 6);

            for (int k = 1; k * step < span; k++) {
               int len = k % 2 == 0 ? 5 : 3;
               g.fill(cx - 12 - k * step, cy - len, cx - 11 - k * step, cy, ink);
               g.fill(cx + 11 + k * step, cy - len, cx + 12 + k * step, cy, ink);
            }

            g.fill(cx, cy + 10, cx + 1, cy + span * 2 / 3, ink);

            for (int k = 1; k <= 4; k++) {
               int y = cy + 10 + k * (span * 2 / 3 - 10) / 5;
               g.fill(cx - 4 + k / 2, y, cx + 5 - k / 2, y + 1, ink);
            }

            int sx = cx - span * 3 / 4;
            int sy = cy + span * 3 / 5;
            int sw = span * 2 / 5;

            for (int x = 0; x < sw; x++) {
               int y = (int)Math.round(span * 0.22 / (1.0 + x * 6.0 / span));
               g.fill(sx + x, sy - y, sx + x + 1, sy - y + 1, ink);
            }

            g.fill(sx, sy, sx + sw, sy + 1, ink);
         }
      }
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT}
   )
   static final class Events {
      @SubscribeEvent(
         priority = EventPriority.LOWEST
      )
      public static void level(RenderLevelStageEvent event) {
         if (event.getStage() == Stage.AFTER_LEVEL) {
            Bmp2Optics.glass();
         }
      }

      @SubscribeEvent
      public static void crosshair(Pre event) {
         VehicleAim.Station station = VehicleAim.station(Minecraft.getInstance());
         if (event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())
            && (Bmp2Optics.mode() >= 0 || station == VehicleAim.Station.TRACKED_GUNNER || station == VehicleAim.Station.TRACKED_ROOF)) {
            event.setCanceled(true);
         }
      }

      @SubscribeEvent
      public static void hud(net.minecraftforge.client.event.RenderGuiEvent.Pre event) {
         Minecraft mc = Minecraft.getInstance();
         if (!mc.options.hideGui) {
            int width = event.getWindow().getGuiScaledWidth();
            int height = event.getWindow().getGuiScaledHeight();
            Bmp2Optics.reticle(event.getGuiGraphics(), width, height);
            Bmp2Client.sight(event.getGuiGraphics(), width, height);
         }
      }
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   static final class Setup {
      @SubscribeEvent
      public static void shaders(RegisterShadersEvent event) throws IOException {
         event.registerShader(
            new ShaderInstance(event.getResourceProvider(), new ResourceLocation("ivf", "periscope"), DefaultVertexFormat.POSITION), s -> {
               Bmp2Optics.shader = s;
               Bmp2Optics.broken = false;
            }
         );
      }
   }
}
