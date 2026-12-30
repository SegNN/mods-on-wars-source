package ivf.forge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import ivf.forge.client.particle.GunClass;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.Bmp2Weapons;
import ivf.forge.vehicle.MountedWeapons;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.TrackedSpec;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class BarrelHeat {
   private static final double COOL = 9.0;
   private static final double TANK_SHOT = 0.22;
   private static final double CANNON_SHOT = 0.03;
   private static final double RANGE = 128.0;
   private static final Map<UUID, BarrelHeat.Heat> HEAT = new HashMap<>();
   private static long lastNanos;
   private static final ResourceLocation WHITE = new ResourceLocation("minecraft:textures/misc/white.png");
   private static double span = 1.0;

   private BarrelHeat() {
   }

   public static void shot(MountedWeapons.Effect e) {
      if (e != null && !e.impact() && !e.flight() && e.vehicle() != null) {
         HumveeWeaponSystem.Weapon w = HumveeWeaponSystem.Weapon.byId(e.weapon());
         if (w != HumveeWeaponSystem.Weapon.M2
            && w != HumveeWeaponSystem.Weapon.SMOKE
            && w != HumveeWeaponSystem.Weapon.TOW
            && w != HumveeWeaponSystem.Weapon.TOS
            && w != HumveeWeaponSystem.Weapon.GRAD
            && w != HumveeWeaponSystem.Weapon.TURNTABLE
            && w != HumveeWeaponSystem.Weapon.NONE) {
            if (GunClass.shooter(e.vehicle()) instanceof Bmp2Entity b) {
               String family = b.spec().model().sounds();
               boolean tank = family.equals("t72") || family.equals("abrams");
               if (HEAT.size() < 64 || HEAT.containsKey(e.vehicle())) {
                  BarrelHeat.Heat h = HEAT.computeIfAbsent(e.vehicle(), k -> new BarrelHeat.Heat());
                  h.value = Math.min(1.2, h.value + (tank ? 0.22 : 0.03));
                  h.lastShot = Util.getMillis();
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END && !HEAT.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            HEAT.clear();
         } else if (!mc.isPaused()) {
            double k = Math.exp(-0.006111111111111111);
            long now = Util.getMillis();
            HEAT.entrySet()
               .removeIf(
                  en -> {
                     BarrelHeat.Heat h = en.getValue();
                     h.value = h.value * (GunClass.shooter(en.getKey()) instanceof Bmp2Entity jammed && jammed.weapons().jam() != 0 ? Bmp2Weapons.JAM_KEEP : k);
                     if (h.value < 0.02) {
                        return true;
                     } else {
                        if (h.value > 0.3
                           && now - h.lastShot > 400L
                           && mc.level.random.nextFloat() < h.value * 0.45
                           && GunClass.shooter(en.getKey()) instanceof Bmp2Entity b
                           && b.distanceToSqr(mc.gameRenderer.getMainCamera().getPosition()) < 16384.0) {
                           double[] g = gun(b, 1.0F);
                           if (g != null) {
                              mc.level
                                 .addParticle(
                                    h.value > 0.7 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE,
                                    g[3] + g[6] * 0.05,
                                    g[4] + g[7] * 0.05 + 0.05,
                                    g[5] + g[8] * 0.05,
                                    0.0,
                                    0.03 + 0.03 * h.value,
                                    0.0
                                 );
                           }
                        }

                        return false;
                     }
                  }
               );
         }
      }
   }

   private static double[] gun(Bmp2Entity e, float partial) {
      try {
         TrackedSpec.Turret t = e.spec().turret();
         if (t != null && t.muzzle() != null) {
            Map<String, BodyState> bodies = e.assembly().binding().renderFrame(partial).snapshot().bodies();
            BodyState gun = bodies.get(e.rig().gun().id());
            if (gun == null) {
               return null;
            } else {
               Vec3 root = gun.worldPoint(Vec3.ZERO);
               Vec3 muzzle = gun.worldPoint(t.muzzle().subtract(t.pivot()));
               Vec3 dir = gun.rotation().rotate(Vec3.Z);
               return new double[]{root.x(), root.y(), root.z(), muzzle.x(), muzzle.y(), muzzle.z(), dir.x(), dir.y(), dir.z()};
            }
         } else {
            return null;
         }
      } catch (RuntimeException var8) {
         return null;
      }
   }

   @SubscribeEvent
   public static void render(RenderLevelStageEvent event) {
      if (!HEAT.isEmpty()) {
         boolean pack = IrisCompat.shaderPackInUse();
         if (event.getStage() == (pack ? Stage.AFTER_ENTITIES : Stage.AFTER_TRANSLUCENT_BLOCKS)) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
               net.minecraft.world.phys.Vec3 cam = event.getCamera().getPosition();
               float partial = event.getPartialTick();
               BufferSource buffers = mc.renderBuffers().bufferSource();
               RenderType type = pack ? ProjectileRenderTypes.packGlow(WHITE, Mode.QUADS) : RenderType.lightning();
               VertexConsumer vc = null;
               PoseStack stack = event.getPoseStack();

               for (Entry<UUID, BarrelHeat.Heat> en : HEAT.entrySet()) {
                  double heat = en.getValue().value;
                  if (!(heat < 0.08) && GunClass.shooter(en.getKey()) instanceof Bmp2Entity b && !(b.distanceToSqr(cam) > 16384.0)) {
                     double[] g = gun(b, partial);
                     if (g != null) {
                        if (vc == null) {
                           vc = buffers.getBuffer(type);
                        }

                        draw(vc, stack.last().pose(), g, heat, cam.x, cam.y, cam.z, b.spec().model().sounds(), pack);
                     }
                  }
               }

               if (vc != null) {
                  buffers.endBatch(type);
               }
            }
         }
      }
   }

   private static void draw(VertexConsumer vc, Matrix4f pose, double[] g, double heat, double cx, double cy, double cz, String family, boolean pack) {
      double rx = g[0];
      double ry = g[1];
      double rz = g[2];
      double mx = g[3];
      double my = g[4];
      double mz = g[5];
      double ax = mx - rx;
      double ay = my - ry;
      double az = mz - rz;
      double len = Math.sqrt(ax * ax + ay * ay + az * az);
      if (!(len < 0.3)) {
         ax /= len;
         ay /= len;
         az /= len;
         double vx = cx - (rx + mx) / 2.0;
         double vy = cy - (ry + my) / 2.0;
         double vz = cz - (rz + mz) / 2.0;
         double sx = ay * vz - az * vy;
         double sy = az * vx - ax * vz;
         double sz = ax * vy - ay * vx;
         double sl = Math.sqrt(sx * sx + sy * sy + sz * sz);
         if (!(sl < 1.0E-6)) {
            sx /= sl;
            sy /= sl;
            sz /= sl;
            double vl = Math.sqrt(vx * vx + vy * vy + vz * vz);
            vx /= vl;
            vy /= vl;
            vz /= vl;
            boolean tank = family.equals("t72") || family.equals("abrams");
            double radius = tank ? 0.1 : 0.06;
            double lift = radius + 0.012;
            double reach = Math.min(1.0, heat) * len * 0.92;
            int n = 10;
            if (pack) {
               double end = 1.0;

               while (end > 0.0 && !glows(colour(heat, end))) {
                  end -= 0.05;
               }

               if (end <= 0.0) {
                  return;
               }

               reach *= end;
               span = end;
            } else {
               span = 1.0;
            }

            for (int i = 0; i < n; i++) {
               double t0 = (double)i / n;
               double t1 = (double)(i + 1) / n;
               float[] c0 = colour(heat, t0 * span);
               float[] c1 = colour(heat, t1 * span);
               double d0 = len - reach * t0;
               double d1 = len - reach * t1;
               double p0x = rx + ax * d0 + vx * lift - cx;
               double p0y = ry + ay * d0 + vy * lift - cy;
               double p0z = rz + az * d0 + vz * lift - cz;
               double p1x = rx + ax * d1 + vx * lift - cx;
               double p1y = ry + ay * d1 + vy * lift - cy;
               double p1z = rz + az * d1 + vz * lift - cz;
               v(vc, pose, p0x + sx * radius, p0y + sy * radius, p0z + sz * radius, c0, pack);
               v(vc, pose, p0x - sx * radius, p0y - sy * radius, p0z - sz * radius, c0, pack);
               v(vc, pose, p1x - sx * radius, p1y - sy * radius, p1z - sz * radius, c1, pack);
               v(vc, pose, p1x + sx * radius, p1y + sy * radius, p1z + sz * radius, c1, pack);
            }
         }
      }
   }

   private static boolean glows(float[] c) {
      return c[0] * c[3] > 0.42F;
   }

   private static float[] colour(double heat, double t) {
      double h = Math.min(1.0, heat) * (1.0 - t * 0.85);
      float r;
      float g;
      float b;
      if (h > 0.75) {
         double k = (h - 0.75) / 0.25;
         r = 1.0F;
         g = (float)(0.55 + 0.4 * k);
         b = (float)(0.15 + 0.45 * k);
      } else if (h > 0.4) {
         double k = (h - 0.4) / 0.35;
         r = (float)(0.75 + 0.25 * k);
         g = (float)(0.18 + 0.37 * k);
         b = 0.05F;
      } else {
         double k = h / 0.4;
         r = (float)(0.35 + 0.4 * k);
         g = (float)(0.03 + 0.15 * k);
         b = 0.02F;
      }

      float a = (float)Math.min(1.0, Math.max(0.0, (heat - 0.06) * 2.2) * (1.0 - t * t));
      return new float[]{r, g, b, a};
   }

   private static void v(VertexConsumer vc, Matrix4f pose, double x, double y, double z, float[] c, boolean pack) {
      if (pack) {
         vc.vertex(pose, (float)x, (float)y, (float)z)
            .color(c[0] * c[3], c[1] * c[3], c[2] * c[3], 1.0F)
            .uv(0.5F, 0.5F)
            .overlayCoords(OverlayTexture.NO_OVERLAY)
            .uv2(15728880)
            .normal(0.0F, 1.0F, 0.0F)
            .endVertex();
      } else {
         vc.vertex(pose, (float)x, (float)y, (float)z).color(c[0], c[1], c[2], c[3]).endVertex();
      }
   }

   private static final class Heat {
      double value;
      long lastShot;
   }
}
