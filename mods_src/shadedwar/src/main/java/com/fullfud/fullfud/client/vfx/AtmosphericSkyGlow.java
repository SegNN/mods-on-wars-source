package com.fullfud.fullfud.client.vfx;

import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.event.ViewportEvent.ComputeFogColor;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import org.joml.Matrix4f;

@OnlyIn(Dist.CLIENT)
public final class AtmosphericSkyGlow {
   private static final int MAX_FLASHES = 24;
   private static final List<AtmosphericSkyGlow.SkyFlash> FLASHES = new ArrayList<>();
   private static final BufferBuilder DOME_BUFFER = new BufferBuilder(4096);
   private static boolean initialized = false;

   private AtmosphericSkyGlow() {
   }

   public static void init() {
      if (!initialized) {
         initialized = true;
      }
   }

   public static void triggerFlash(double x, double y, double z, float power, int maxTicks) {
      if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z) && Float.isFinite(power)) {
         float p = Math.max(0.5F, power);
         int ticks = Math.max(20, maxTicks);
         synchronized (FLASHES) {
            if (FLASHES.size() >= 24) {
               FLASHES.remove(0);
            }

            FLASHES.add(new AtmosphericSkyGlow.SkyFlash(null, x, y, z, p, ticks));
         }
      }
   }

   public static void updateBooster(UUID id, Vec3 nozzle) {
      updateBooster(id, nozzle, 1.0F);
   }

   public static void updateBooster(UUID id, Vec3 nozzle, float exhaustScale) {
      if (id != null && nozzle != null && Double.isFinite(nozzle.x) && Double.isFinite(nozzle.y) && Double.isFinite(nozzle.z)) {
         synchronized (FLASHES) {
            for (AtmosphericSkyGlow.SkyFlash flash : FLASHES) {
               if (id.equals(flash.boosterId)) {
                  flash.x = nozzle.x;
                  flash.y = nozzle.y;
                  flash.z = nozzle.z;
                  flash.ageTicks = 0;
                  flash.burnTicks++;
                  return;
               }
            }

            if (FLASHES.size() >= 24) {
               FLASHES.remove(0);
            }

            FLASHES.add(new AtmosphericSkyGlow.SkyFlash(id, nozzle.x, nozzle.y, nozzle.z, exhaustScale, 5));
         }
      }
   }

   public static void removeBooster(UUID id) {
      if (id != null) {
         synchronized (FLASHES) {
            FLASHES.removeIf(flash -> id.equals(flash.boosterId));
         }
      }
   }

   public static void clear() {
      synchronized (FLASHES) {
         FLASHES.clear();
      }
   }

   private static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         synchronized (FLASHES) {
            FLASHES.removeIf(f -> {
               f.ageTicks++;
               return f.ageTicks >= f.maxTicks;
            });
         }
      }
   }

   private static void onComputeFogColor(ComputeFogColor event) {
      boolean hasFlashes;
      synchronized (FLASHES) {
         hasFlashes = !FLASHES.isEmpty();
      }

      if (hasFlashes) {
         Camera camera = event.getCamera();
         Vec3 camPos = camera.getPosition();
         Vec3 lookVec = new Vec3(camera.getLookVector());
         float partialTick = (float)event.getPartialTick();
         float totalInfluence = 0.0F;
         float flashR = 0.0F;
         float flashG = 0.0F;
         float flashB = 0.0F;
         synchronized (FLASHES) {
            for (AtmosphericSkyGlow.SkyFlash flash : FLASHES) {
               double dx = flash.x - camPos.x;
               double dy = flash.y - camPos.y;
               double dz = flash.z - camPos.z;
               double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
               double maxRange = flash.range();
               if (!(dist >= maxRange) && !(dist < 0.1)) {
                  Vec3 toExplosion = new Vec3(dx / dist, dy / dist, dz / dist);
                  double dot = lookVec.dot(toExplosion);
                  double coneDeg = flash.coneDegrees();
                  double minDot = Math.cos(Math.toRadians(coneDeg));
                  if (!(dot <= minDot)) {
                     double viewFactor = Math.pow((dot - minDot) / (1.0 - minDot), 1.2);
                     double distFactor = Math.pow(Math.max(0.0, 1.0 - dist / maxRange), 0.5);
                     float envelope = flash.envelope(partialTick);
                     float intensity = (float)(envelope * distFactor * viewFactor * flash.energy());
                     if (intensity > totalInfluence) {
                        totalInfluence = intensity;
                        flashR = 1.0F;
                        flashG = flash.boosterId != null ? 0.43F : 0.5F;
                        flashB = flash.boosterId != null ? 0.07F : 0.12F;
                     }
                  }
               }
            }
         }

         if (totalInfluence > 0.001F) {
            float blend = Mth.clamp(totalInfluence * 0.65F, 0.0F, 0.82F);
            event.setRed(Mth.lerp(blend, event.getRed(), flashR));
            event.setGreen(Mth.lerp(blend, event.getGreen(), flashG));
            event.setBlue(Mth.lerp(blend, event.getBlue(), flashB));
         }
      }
   }

   private static void onRenderLevelStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_SKY) {
         boolean hasFlashes;
         synchronized (FLASHES) {
            hasFlashes = !FLASHES.isEmpty();
         }

         if (hasFlashes) {
            Camera camera = event.getCamera();
            Vec3 camPos = camera.getPosition();
            float partialTick = event.getPartialTick();
            PoseStack poseStack = event.getPoseStack();
            List<AtmosphericSkyGlow.SkyDomeRenderData> toRender = new ArrayList<>();
            synchronized (FLASHES) {
               for (AtmosphericSkyGlow.SkyFlash flash : FLASHES) {
                  double dx = flash.x - camPos.x;
                  double dy = flash.y - camPos.y;
                  double dz = flash.z - camPos.z;
                  double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                  double maxRange = flash.range();
                  if (!(dist >= maxRange) && !(dist < 0.1)) {
                     double distFactor = Math.pow(Math.max(0.0, 1.0 - dist / maxRange), 0.5);
                     float intensity = (float)(flash.envelope(partialTick) * distFactor * flash.energy());
                     if (!(intensity <= 0.005F)) {
                        float coneDeg = flash.coneDegrees();
                        float flashR = 1.0F;
                        float flashG = flash.boosterId != null ? 0.43F : 0.5F;
                        float flashB = flash.boosterId != null ? 0.07F : 0.12F;
                        toRender.add(
                           new AtmosphericSkyGlow.SkyDomeRenderData(new Vec3(dx / dist, dy / dist, dz / dist), coneDeg, intensity, 1.0F, flashG, flashB)
                        );
                     }
                  }
               }
            }

            if (!toRender.isEmpty()) {
               RenderSystem.enableBlend();
               RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE);
               RenderSystem.depthMask(false);
               RenderSystem.disableDepthTest();
               RenderSystem.disableCull();
               RenderSystem.setShader(GameRenderer::getPositionColorShader);

               for (AtmosphericSkyGlow.SkyDomeRenderData dome : toRender) {
                  renderCircularSkyDisc(poseStack, dome);
               }

               RenderSystem.enableCull();
               RenderSystem.enableDepthTest();
               RenderSystem.depthMask(true);
               RenderSystem.defaultBlendFunc();
            }
         }
      }
   }

   private static void renderCircularSkyDisc(PoseStack poseStack, AtmosphericSkyGlow.SkyDomeRenderData dome) {
      Vec3 dir = dome.direction;
      float nx = (float)dir.x;
      float ny = (float)dir.y;
      float nz = (float)dir.z;
      float hx;
      float hy;
      float hz;
      if (Math.abs(ny) < 0.95F) {
         hx = 0.0F;
         hy = 1.0F;
         hz = 0.0F;
      } else {
         hx = 1.0F;
         hy = 0.0F;
         hz = 0.0F;
      }

      float rx = ny * hz - nz * hy;
      float ry = nz * hx - nx * hz;
      float rz = nx * hy - ny * hx;
      float rlen = Mth.sqrt(rx * rx + ry * ry + rz * rz);
      if (!(rlen < 1.0E-5F)) {
         rx /= rlen;
         ry /= rlen;
         rz /= rlen;
         float ux = ry * nz - rz * ny;
         float uy = rz * nx - rx * nz;
         float uz = rx * ny - ry * nx;
         int sectors = 24;
         int rings = 6;
         float coneRad = (float)Math.toRadians(dome.coneDegrees);
         BufferBuilder builder = ReusableVfxBuffer.prepare(DOME_BUFFER);
         builder.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
         poseStack.pushPose();
         Matrix4f pose = poseStack.last().pose();
         int ir = Mth.clamp((int)(dome.red * 255.0F), 0, 255);
         int ig = Mth.clamp((int)(dome.green * 255.0F), 0, 255);
         int ib = Mth.clamp((int)(dome.blue * 255.0F), 0, 255);
         float baseAlpha = Mth.clamp(dome.intensity * 0.47F, 0.0F, 0.78F);

         for (int ring = 0; ring < 6; ring++) {
            float frac0 = ring / 6.0F;
            float frac1 = (ring + 1) / 6.0F;
            float rad0 = (float)Math.tan(coneRad * frac0);
            float rad1 = (float)Math.tan(coneRad * frac1);
            float falloff0 = (float)Math.pow(Math.max(0.0F, 1.0F - frac0 * frac0), 2.0);
            float falloff1 = (float)Math.pow(Math.max(0.0F, 1.0F - frac1 * frac1), 2.0);
            int a0 = Mth.clamp((int)(baseAlpha * falloff0 * 255.0F), 0, 255);
            int a1 = Mth.clamp((int)(baseAlpha * falloff1 * 255.0F), 0, 255);

            for (int s = 0; s < 24; s++) {
               double aAngle0 = s / 24.0 * Math.PI * 2.0;
               double aAngle1 = (s + 1) / 24.0 * Math.PI * 2.0;
               float ca0 = (float)Math.cos(aAngle0);
               float sa0 = (float)Math.sin(aAngle0);
               float ca1 = (float)Math.cos(aAngle1);
               float sa1 = (float)Math.sin(aAngle1);
               Vec3 p00 = projectToSky(nx, ny, nz, rx, ry, rz, ux, uy, uz, rad0 * ca0, rad0 * sa0);
               Vec3 p10 = projectToSky(nx, ny, nz, rx, ry, rz, ux, uy, uz, rad1 * ca0, rad1 * sa0);
               Vec3 p11 = projectToSky(nx, ny, nz, rx, ry, rz, ux, uy, uz, rad1 * ca1, rad1 * sa1);
               Vec3 p01 = projectToSky(nx, ny, nz, rx, ry, rz, ux, uy, uz, rad0 * ca1, rad0 * sa1);
               builder.vertex(pose, (float)p00.x, (float)p00.y, (float)p00.z).color(ir, ig, ib, a0).endVertex();
               builder.vertex(pose, (float)p10.x, (float)p10.y, (float)p10.z).color(ir, ig, ib, a1).endVertex();
               builder.vertex(pose, (float)p11.x, (float)p11.y, (float)p11.z).color(ir, ig, ib, a1).endVertex();
               builder.vertex(pose, (float)p01.x, (float)p01.y, (float)p01.z).color(ir, ig, ib, a0).endVertex();
            }
         }

         BufferUploader.drawWithShader(builder.end());
         poseStack.popPose();
      }
   }

   private static Vec3 projectToSky(float nx, float ny, float nz, float rx, float ry, float rz, float ux, float uy, float uz, float ox, float oy) {
      float px = nx + rx * ox + ux * oy;
      float py = ny + ry * ox + uy * oy;
      float pz = nz + rz * ox + uz * oy;
      float len = Mth.sqrt(px * px + py * py + pz * pz);
      if (len < 1.0E-5F) {
         return new Vec3(0.0, 100.0, 0.0);
      } else {
         float inv = 100.0F / len;
         return new Vec3(px * inv, py * inv, pz * inv);
      }
   }

   private record SkyDomeRenderData(Vec3 direction, float coneDegrees, float intensity, float red, float green, float blue) {
   }

   private static class SkyFlash {
      final UUID boosterId;
      double x;
      double y;
      double z;
      final float power;
      final int maxTicks;
      int ageTicks;
      int burnTicks;

      SkyFlash(UUID boosterId, double x, double y, double z, float power, int maxTicks) {
         this.boosterId = boosterId;
         this.x = x;
         this.y = y;
         this.z = z;
         this.power = power;
         this.maxTicks = maxTicks;
         this.ageTicks = 0;
         this.burnTicks = boosterId == null ? 0 : 1;
      }

      float coneDegrees() {
         return this.boosterId != null ? 25.0F : Math.min(68.0F, 34.0F + 12.0F * Mth.sqrt(this.power));
      }

      double range() {
         return this.boosterId != null ? 1500.0 : Math.min(4200.0, 650.0 + this.power * 450.0);
      }

      float energy() {
         return this.boosterId != null ? 0.75F : Mth.clamp(0.65F + 0.2F * this.power, 0.75F, 2.1F);
      }

      float envelope(float partialTick) {
         if (this.boosterId != null) {
            float ignition = Mth.clamp((this.burnTicks + partialTick) / 7.0F, 0.0F, 1.0F);
            float burnout = Mth.clamp((this.maxTicks - this.ageTicks - partialTick) / 4.0F, 0.0F, 1.0F);
            return ignition * burnout;
         } else {
            float progress = Mth.clamp((this.ageTicks + partialTick) / this.maxTicks, 0.0F, 1.0F);
            float rise = Mth.clamp((progress + 0.035F) / 0.1F, 0.0F, 1.0F);
            return rise * (float)Math.pow(1.0F - progress, 1.35);
         }
      }
   }
}
