package ivf.forge.client.light;

import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeVariant;
import ivf.humvee.light.BeamMath;
import ivf.humvee.light.BeamSpec;
import ivf.humvee.light.Lamp;
import ivf.humvee.light.LampLayout;
import ivf.humvee.light.LightBudget;
import ivf.humvee.light.LightMode;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

public final class LightScene {
   static final double RANGE = 200.0;
   static final int MAX_VEHICLES = 48;
   private static final int MAX_CANDIDATES = 96;
   private static final int STRIDE = 16;
   private static final Map<HumveeEntity, LightScene.Glow> GLOW = new WeakHashMap<>();
   private static final LightScene.Lit[] LIT = new LightScene.Lit[48];
   private static int litCount;
   private static final double[] CANDIDATES;
   private static final double[] SCORE;
   private static final boolean[] VISIBLE;
   private static final boolean[] TAKEN;
   private static final int[] CHOSEN;
   private static int candidateCount;
   private static int beamCount;
   public static final int OCC_X = 8;
   public static final int OCC_Y = 4;
   public static final int OCC_CELLS = 32;
   private static final float[] OCCLUSION;
   private static final Entity[] CAND_VEHICLE;
   private static final int[] CAND_LAMP;
   private static final boolean[] CAND_HIGH;
   private static final double[] CAND_ORIGIN;
   private static final Map<Entity, float[][]> OCC_CACHE;
   private static final Map<Entity, long[]> OCC_TICK;
   private static final Map<Entity, double[][]> OCC_POSE;
   static final int OCC_REFRESH_TICKS = 10;
   static float darkness;
   static float rain;
   static final Matrix4f VIEW;
   static final Matrix4f PROJECTION;
   private static long updatedFrame;
   private static long frame;

   private LightScene() {
   }

   static void nextFrame() {
      frame++;
   }

   static int litCount() {
      return litCount;
   }

   static LightScene.Lit lit(int i) {
      return LIT[i];
   }

   static int beamCount() {
      return beamCount;
   }

   static int beamOffset(int i) {
      return CHOSEN[i] * 16;
   }

   static double[] data() {
      return CANDIDATES;
   }

   static float[] occlusion() {
      return OCCLUSION;
   }

   static int candidateCount() {
      return candidateCount;
   }

   static void update(RenderLevelStageEvent event) {
      if (updatedFrame != frame) {
         updatedFrame = frame;
         VIEW.set(event.getPoseStack().last().pose());
         PROJECTION.set(event.getProjectionMatrix());
         litCount = 0;
         candidateCount = 0;
         beamCount = 0;
         Minecraft mc = Minecraft.getInstance();
         ClientLevel level = mc.level;
         if (level != null) {
            VehicleWorld world = VehicleWorld.find(level);
            Vec3 camera = event.getCamera().getPosition();
            float partial = event.getPartialTick();
            long now = System.nanoTime();
            float sky = (level.getSkyDarken(partial) - 0.2F) / 0.8F;
            int skyLight = level.getBrightness(LightLayer.SKY, BlockPos.containing(camera.x, camera.y, camera.z));
            float ambient = Math.max(0.0F, Math.min(1.0F, sky)) * skyLight / 15.0F;
            darkness = Math.max(0.0F, Math.min(1.0F, (0.75F - ambient) / 0.55F));
            rain = level.getRainLevel(partial);
            if (world != null) {
               Iterator j = level.entitiesForRendering().iterator();

               while (true) {
                  LightScene.Glow glow;
                  BodyState pose;
                  HumveeEntity h = null;
                  while (true) {
                     if (!j.hasNext()) {
                        ru.front.field.client.CometLamps.collect(event);
                        beamCount = LightBudget.select(SCORE, VISIBLE, candidateCount, 8, CHOSEN, TAKEN);

                        for (int jx = 0; jx < beamCount; jx++) {
                           occlude(level, jx, CHOSEN[jx]);
                        }

                        return;
                     }

                     Entity entity = (Entity)j.next();
                     if (entity instanceof HumveeEntity he && !he.isRemoved() && litCount < 48) {
                        double dx = he.getX() - camera.x;
                        double dy = he.getY() - camera.y;
                        double dz = he.getZ() - camera.z;
                        if (!(dx * dx + dy * dy + dz * dz > 40000.0)) {
                           glow = glow(he, now);
                           if (glow != null && world.contains(he) && he.poseBuffer.ready()) {
                              try {
                                 pose = world.rendered(he, partial).snapshot().bodies().get(he.rig().car().chassis().id());
                                 h = he;
                                 break;
                              } catch (RuntimeException var23) {
                              }
                           }
                        }
                     }
                  }

                  if (pose != null) {
                     LightScene.Lit lit = LIT[litCount++];
                     lit.vehicle = h;
                     lit.variant = h.variant();
                     lit.pose = pose;
                     lit.highBeam = glow.highBeam;
                     lit.head = glow.head;
                     lit.high = glow.high;
                     lit.tail = glow.tail;
                     lit.brake = glow.brake;
                     lit.reverse = glow.reverse;
                     lit.hazard = glow.hazard;
                     lit.visible = event.getFrustum() == null || event.getFrustum().isVisible(h.getBoundingBoxForCulling().inflate(1.5));
                     if (glow.head > 0.003F) {
                        beams(lit, camera.x, camera.y, camera.z, event);
                     }
                  }
               }
            }
         }
      }
   }

   private static void occlude(ClientLevel level, int j, int i) {
      Entity vehicle = CAND_VEHICLE[i];
      int lamp = CAND_LAMP[i];
      float[] out = OCCLUSION;
      int base = j * 32;
      float range = (float)CANDIDATES[i * 16 + 12];
      if (vehicle != null && lamp >= 0 && lamp < 4) {
         float[][] grids = OCC_CACHE.computeIfAbsent(vehicle, vx -> new float[4][32]);
         long[] ticks = OCC_TICK.computeIfAbsent(vehicle, vx -> new long[]{-1L, -1L, -1L, -1L});
         long tick = level.getGameTime();
         if (ticks[lamp] != tick && recast(vehicle, lamp, i, tick)) {
            ticks[lamp] = tick;
            int k = i * 16;
            int o = i * 3;
            ivf.physics.math.Vec3 axis = new ivf.physics.math.Vec3(CANDIDATES[k + 3], CANDIDATES[k + 4], CANDIDATES[k + 5]);
            ivf.physics.math.Vec3 up = new ivf.physics.math.Vec3(CANDIDATES[k + 6], CANDIDATES[k + 7], CANDIDATES[k + 8]);
            ivf.physics.math.Vec3 right = up.cross(axis);
            double tanH = CANDIDATES[k + 13];
            double tanV = CANDIDATES[k + 14];
            Vec3 from = new Vec3(CAND_ORIGIN[o], CAND_ORIGIN[o + 1], CAND_ORIGIN[o + 2]);
            LocalPlayer entity = Minecraft.getInstance().player;

            for (int ix = 0; ix < 8; ix++) {
               for (int iy = 0; iy < 4; iy++) {
                  double u = (ix + 0.5) / 8.0 * 2.0 - 1.0;
                  double v = (iy + 0.5) / 4.0 * 2.0 - 1.0;
                  ivf.physics.math.Vec3 d = axis.add(right.multiply(u * tanH)).add(up.multiply(v * tanV)).normalized();
                  Vec3 to = from.add(d.x() * range, d.y() * range, d.z() * range);
                  BlockHitResult hit = level.clip(new ClipContext(from, to, Block.VISUAL, Fluid.NONE, entity));
                  grids[lamp][ix * 4 + iy] = hit.getType() == Type.MISS ? range : (float)from.distanceTo(hit.getLocation());
               }
            }
         }

         System.arraycopy(grids[lamp], 0, out, base, 32);
      } else {
         Arrays.fill(out, base, base + 32, range);
      }
   }

   private static boolean recast(Entity vehicle, int lamp, int i, long tick) {
      double[] last = OCC_POSE.computeIfAbsent(vehicle, v -> new double[4][12])[lamp];
      int k = i * 16;
      int o = i * 3;
      double dx = CAND_ORIGIN[o] - last[0];
      double dy = CAND_ORIGIN[o + 1] - last[1];
      double dz = CAND_ORIGIN[o + 2] - last[2];
      double axisDot = CANDIDATES[k + 3] * last[3] + CANDIDATES[k + 4] * last[4] + CANDIDATES[k + 5] * last[5];
      double upDot = CANDIDATES[k + 6] * last[6] + CANDIDATES[k + 7] * last[7] + CANDIDATES[k + 8] * last[8];
      long age = tick - (long)last[11];
      boolean due = Math.floorMod(tick + vehicle.getId() * 4L + lamp, 10L) == 0L || age >= 20L;
      boolean same = last[11] > 0.0
         && age >= 0L
         && !due
         && dx * dx + dy * dy + dz * dz < 4.0E-4
         && axisDot > 0.99998
         && upDot > 0.99998
         && last[9] == CANDIDATES[k + 12]
         && last[10] == CANDIDATES[k + 13];
      if (same) {
         return false;
      } else {
         last[0] = CAND_ORIGIN[o];
         last[1] = CAND_ORIGIN[o + 1];
         last[2] = CAND_ORIGIN[o + 2];

         for (int c = 0; c < 6; c++) {
            last[3 + c] = CANDIDATES[k + 3 + c];
         }

         last[9] = CANDIDATES[k + 12];
         last[10] = CANDIDATES[k + 13];
         last[11] = Math.max(1L, tick);
         return true;
      }
   }

   private static LightScene.Glow glow(HumveeEntity h, long now) {
      LightMode mode = h.lightMode();
      VehicleNetwork.State telemetry = h.telemetry;
      boolean running = telemetry != null && telemetry.running();
      float headTarget = mode.on() ? 1.0F : 0.0F;
      float highTarget = mode == LightMode.HIGH ? 1.0F : 0.0F;
      float brakeTarget = running && telemetry.brake() > 0.05F ? 1.0F : 0.0F;
      float reverseTarget = !running || (h.ownGearbox() ? !h.rig().engine().reverse() : !telemetry.reverse()) ? 0.0F : 1.0F;
      float hazardTarget = h.hazardLit() ? 1.0F : 0.0F;
      LightScene.Glow g = GLOW.get(h);
      if (g == null) {
         if (headTarget == 0.0F && brakeTarget == 0.0F && reverseTarget == 0.0F && hazardTarget == 0.0F && !h.alarmOn()) {
            return null;
         }

         g = new LightScene.Glow();
         g.nanos = now;
         GLOW.put(h, g);
      }

      float dt = Math.max(0.0F, Math.min(0.25F, (float)(now - g.nanos) / 1.0E9F));
      g.nanos = now;
      g.head = approach(g.head, headTarget, dt, 9.0F, 4.0F);
      g.high = approach(g.high, highTarget, dt, 9.0F, 4.0F);
      g.tail = g.head;
      g.brake = approach(g.brake, brakeTarget, dt, 16.0F, 6.0F);
      g.reverse = approach(g.reverse, reverseTarget, dt, 12.0F, 5.0F);
      g.hazard = approach(g.hazard, hazardTarget, dt, 30.0F, 12.0F);
      if (mode.on()) {
         g.highBeam = mode == LightMode.HIGH;
      }

      if (g.head < 0.002F
         && g.brake < 0.002F
         && g.reverse < 0.002F
         && g.hazard < 0.002F
         && headTarget == 0.0F
         && brakeTarget == 0.0F
         && reverseTarget == 0.0F
         && !h.alarmOn()) {
         GLOW.remove(h);
         return null;
      } else {
         return g;
      }
   }

   private static float approach(float value, float target, float dt, float rise, float fall) {
      return target > value ? Math.min(target, value + dt * rise) : Math.max(target, value - dt * fall);
   }

   private static void beams(LightScene.Lit lit, double cx, double cy, double cz, RenderLevelStageEvent event) {
      external(lit.vehicle,lit.pose,LampLayout.beamOrigins(lit.variant),lit.highBeam,lit.head,cx,cy,cz,event);
   }

   public static void external(Entity vehicle,BodyState pose,java.util.List<ivf.physics.math.Vec3> origins,
       boolean highBeam,float head,double cx,double cy,double cz,RenderLevelStageEvent event) {
      BeamSpec spec = highBeam ? BeamSpec.HIGH : BeamSpec.LOW;
      Quat q = pose.rotation();
      ivf.physics.math.Vec3 axis = BeamMath.worldAxis(q, spec);
      ivf.physics.math.Vec3 up = BeamMath.worldUp(q, spec);
      float r = Lamp.Kind.HEAD.red;
      float g = Lamp.Kind.HEAD.green;
      float b = Lamp.Kind.HEAD.blue;
      double intensity = spec.intensity() * head;
      double radius = BeamMath.boundsRadius(spec);
      int lampIndex = 0;

      for (ivf.physics.math.Vec3 local : origins) {
         if (candidateCount >= 96) {
            return;
         }

         ivf.physics.math.Vec3 o = pose.worldPoint(local);
         int i = candidateCount++;
         int k = i * 16;
         CAND_VEHICLE[i] = vehicle;
         CAND_LAMP[i] = lampIndex++;
         CAND_HIGH[i] = highBeam;
         CAND_ORIGIN[i * 3] = o.x();
         CAND_ORIGIN[i * 3 + 1] = o.y();
         CAND_ORIGIN[i * 3 + 2] = o.z();
         double ox = o.x() - cx;
         double oy = o.y() - cy;
         double oz = o.z() - cz;
         CANDIDATES[k] = ox;
         CANDIDATES[k + 1] = oy;
         CANDIDATES[k + 2] = oz;
         CANDIDATES[k + 3] = axis.x();
         CANDIDATES[k + 4] = axis.y();
         CANDIDATES[k + 5] = axis.z();
         CANDIDATES[k + 6] = up.x();
         CANDIDATES[k + 7] = up.y();
         CANDIDATES[k + 8] = up.z();
         CANDIDATES[k + 9] = r * intensity;
         CANDIDATES[k + 10] = g * intensity;
         CANDIDATES[k + 11] = b * intensity;
         CANDIDATES[k + 12] = spec.range();
         CANDIDATES[k + 13] = spec.tanH();
         CANDIDATES[k + 14] = spec.tanV();
         CANDIDATES[k + 15] = spec.falloff();
         double half = spec.range() * 0.5;
         double t = Math.max(0.0, Math.min(half, -(ox * axis.x() + oy * axis.y() + oz * axis.z())));
         double px = ox + axis.x() * t;
         double py = oy + axis.y() * t;
         double pz = oz + axis.z() * t;
         SCORE[i] = Math.sqrt(px * px + py * py + pz * pz);
         double mx = o.x() + axis.x() * half;
         double my = o.y() + axis.y() * half;
         double mz = o.z() + axis.z() * half;
         Frustum frustum = event.getFrustum();
         VISIBLE[i] = frustum == null
            || SCORE[i] < radius && Math.sqrt((mx - cx) * (mx - cx) + (my - cy) * (my - cy) + (mz - cz) * (mz - cz)) < radius
            || frustum.isVisible(new AABB(mx - radius, my - radius, mz - radius, mx + radius, my + radius, mz + radius));
      }
   }

   static {
      for (int i = 0; i < LIT.length; i++) {
         LIT[i] = new LightScene.Lit();
      }

      CANDIDATES = new double[1536];
      SCORE = new double[96];
      VISIBLE = new boolean[96];
      TAKEN = new boolean[96];
      CHOSEN = new int[8];
      OCCLUSION = new float[256];
      CAND_VEHICLE = new Entity[96];
      CAND_LAMP = new int[96];
      CAND_HIGH = new boolean[96];
      CAND_ORIGIN = new double[288];
      OCC_CACHE = new WeakHashMap<>();
      OCC_TICK = new WeakHashMap<>();
      OCC_POSE = new WeakHashMap<>();
      VIEW = new Matrix4f();
      PROJECTION = new Matrix4f();
      updatedFrame = -1L;
   }

   private static final class Glow {
      float head;
      float high;
      float tail;
      float brake;
      float reverse;
      float hazard;
      boolean highBeam;
      long nanos;
   }

   static final class Lit {
      HumveeEntity vehicle;
      HumveeVariant variant;
      BodyState pose;
      boolean highBeam;
      float head;
      float high;
      float tail;
      float brake;
      float reverse;
      float hazard;
      boolean visible;
   }
}
