package com.fullfud.fullfud.client;

import com.fullfud.fullfud.client.particle.Fp5ClientVfx;
import com.fullfud.fullfud.client.particle.Shahed136ClientVfx;
import com.fullfud.fullfud.client.particle.Shahed238ClientVfx;
import com.fullfud.fullfud.common.entity.Fp5FlamingoEntity;
import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.common.entity.RebEmitterEntity;
import com.fullfud.fullfud.common.entity.Rpg26RocketEntity;
import com.fullfud.fullfud.common.entity.Rpg26TubeEntity;
import com.fullfud.fullfud.common.entity.Shahed238DroneEntity;
import com.fullfud.fullfud.common.entity.ShahedDroneEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@OnlyIn(Dist.CLIENT)
public final class ThermalSignatures {
   private static final double MAX_DISTANCE = 600.0;
   private static final float MIN_ANGULAR_RADIUS = 0.0035F;
   private static final float WARM_UP_SECONDS = 3.0F;
   private static final float COOL_DOWN_SECONDS = 25.0F;
   private static final int SEGMENTS = 12;
   private static final float FPV_MOTOR_X = 0.5F;
   private static final float FPV_MOTOR_Y = 0.33125F;
   private static final float FPV_MOTOR_Z = 0.53125F;
   private static final float FPV_MODEL_SCALE = 0.6F;
   private static final float FPV_FRAME_OFFSET_Y = -0.05F;
   private static final float P1_MOTOR_XZ = 0.309375F;
   private static final float P1_MOTOR_Y = -0.31875F;
   private static final float P1_PIVOT_Y = 0.4375F;
   private static final float P1_MODEL_SCALE = 0.55F;
   private static final float TUBE_MODEL_SCALE = 0.6F;
   private static final float TUBE_AXIS_Y = 0.09375F;
   private static final float TUBE_FRONT_Z = -0.84375F;
   private static final float TUBE_BACK_Z = 0.53125F;
   private static final float TUBE_HEAT = 1.0F;
   private static final float TUBE_COOL_SECONDS = 90.0F;
   private static final float HEAT_RADIUS_BASE = 1.6F;
   private static final float HEAT_RADIUS_PER_POWER = 1.1F;
   private static final float HEAT_RADIUS_MAX = 6.0F;
   private static final float FACES_AFTER_SECONDS = 0.35F;
   private static final float HEAT_CORE = 0.35F;
   private static final float FACE_OFFSET = 0.02F;
   private static final Map<Entity, float[]> WARMTH = new WeakHashMap<>();
   private static final List<ThermalSignatures.Blast> BLASTS = new ArrayList<>();
   private static final float BLAST_SECONDS = 60.0F;
   private static long lastFrameMillis;
   private static final Matrix4f VIEW = new Matrix4f();
   private static final Matrix4f PROJECTION = new Matrix4f();
   private static boolean viewCaptured;

   private ThermalSignatures() {
   }

   public static void addExplosion(double x, double y, double z, float power) {
      synchronized (BLASTS) {
         BLASTS.add(new ThermalSignatures.Blast(new Vec3(x, y, z), power, System.currentTimeMillis()));
         if (BLASTS.size() > 64) {
            BLASTS.remove(0);
         }
      }
   }

   public static void clear() {
      synchronized (BLASTS) {
         BLASTS.clear();
      }

      WARMTH.clear();
   }

   static void captureView(RenderLevelStageEvent event) {
      VIEW.set(event.getPoseStack().last().pose());
      PROJECTION.set(event.getProjectionMatrix());
      viewCaptured = true;
   }

   static void render(RenderLevelStageEvent event) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null && viewCaptured) {
         viewCaptured = false;
         long now = System.currentTimeMillis();
         float dt = lastFrameMillis == 0L ? 0.0F : Mth.clamp((float)(now - lastFrameMillis) / 1000.0F, 0.0F, 0.25F);
         lastFrameMillis = now;
         float partialTick = event.getPartialTick();
         Vec3 camera = event.getCamera().getPosition();
         List<ThermalSignatures.Spot> spots = new ArrayList<>();
         Entity viewer = minecraft.getCameraEntity();

         for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity != viewer && !entity.isRemoved() && !(entity.distanceToSqr(camera) > 360000.0)) {
               collect(entity, partialTick, dt, spots);
            }
         }

         List<ThermalSignatures.HotFace> faces = new ArrayList<>();
         List<Float> faceHeat = new ArrayList<>();
         collectBlasts(minecraft.level, now, spots, faces, faceHeat);
         if (!spots.isEmpty() || !faces.isEmpty()) {
            draw(minecraft, camera, spots, faces, faceHeat);
         }
      }
   }

   private static void collect(Entity entity, float partialTick, float dt, List<ThermalSignatures.Spot> spots) {
      if (entity instanceof FpvDroneEntity drone) {
         float heat = warm(drone, drone.isArmed() ? 0.6F + 0.4F * Mth.clamp(drone.getThrust(), 0.0F, 1.0F) : 0.0F, dt);
         if (heat > 0.02F) {
            addMotors(drone, partialTick, heat, spots);
         }
      } else if (entity instanceof Shahed238DroneEntity jet) {
         float heat = warm(jet, jet.getThrust() > 0.05F ? 0.8F + 0.2F * jet.getThrust() : 0.0F, dt);
         if (heat > 0.02F) {
            Vec3 centre = lerpPos(jet, partialTick);
            Vec3 nozzle = Shahed238ClientVfx.computeNozzleAnchor(jet, partialTick);
            addJet(centre, nozzle, 0.35F, heat, jet.getThrust(), spots);
         }
      } else if (entity instanceof ShahedDroneEntity shahed) {
         float heat = warm(shahed, shahed.getThrust() > 0.05F ? 0.75F + 0.25F * shahed.getThrust() : 0.0F, dt);
         if (heat > 0.02F) {
            Vec3 centre = lerpPos(shahed, partialTick);
            Vec3 exhaust = Shahed136ClientVfx.computeNozzleAnchor(shahed, partialTick);
            spots.add(new ThermalSignatures.Spot(centre.add(exhaust.subtract(centre).scale(0.82)), 0.29999998F, heat));
            spots.add(new ThermalSignatures.Spot(exhaust, 0.1625F, heat * 0.9F));
         }
      } else if (entity instanceof Fp5FlamingoEntity missile) {
         float heat = warm(missile, missile.isLaunched() ? 1.0F : 0.0F, dt);
         if (heat > 0.02F) {
            boolean booster = missile.isBoosterActive();
            Vec3 centre = lerpPos(missile, partialTick);
            Vec3 nozzle = Fp5ClientVfx.computeNozzleAnchor(missile, booster, partialTick);
            addJet(centre, nozzle, (booster ? 0.55F : 0.35F) * missile.getModelScale(), heat, missile.isLaunched() ? 1.0F : 0.0F, spots);
         }
      } else if (entity instanceof Rpg26RocketEntity rocket) {
         Vec3 pos = lerpPos(rocket, partialTick);
         Vec3 velocity = rocket.getDeltaMovement();
         spots.add(new ThermalSignatures.Spot(pos, 0.16F, 1.0F));
         if (velocity.lengthSqr() > 1.0E-4) {
            Vec3 back = velocity.normalize();
            spots.add(new ThermalSignatures.Spot(pos.subtract(back.scale(0.5)), 0.22F, 0.7F));
            spots.add(new ThermalSignatures.Spot(pos.subtract(back.scale(1.2)), 0.28F, 0.4F));
         }
      } else if (entity instanceof Rpg26TubeEntity tube) {
         addTube(tube, partialTick, spots);
      } else if (entity instanceof RebEmitterEntity emitter) {
         boolean working = emitter.hasBattery() && emitter.hasFinishedStartup() && emitter.getChargeTicks() > 0;
         float heat = warm(emitter, working ? 0.65F : 0.0F, dt);
         if (heat > 0.02F) {
            spots.add(new ThermalSignatures.Spot(lerpPos(emitter, partialTick).add(0.0, 0.45, 0.0), 0.35F, heat));
         }
      }
   }

   private static float warm(Entity entity, float target, float dt) {
      float[] state = WARMTH.computeIfAbsent(entity, e -> new float[]{target});
      float seconds = target > state[0] ? 3.0F : 25.0F;
      state[0] += (target - state[0]) * (1.0F - (float)Math.exp(-dt / seconds));
      return state[0];
   }

   private static void addMotors(FpvDroneEntity drone, float partialTick, float heat, List<ThermalSignatures.Spot> spots) {
      Vec3 pos = lerpPos(drone, partialTick);
      Quaternionf attitude = drone.getBodyQuaternion(partialTick);
      Vector3f point = new Vector3f();
      if (drone.isP1Sun()) {
         float s = 0.55F;

         for (int i = 0; i < 4; i++) {
            point.set((i & 1) == 0 ? 0.309375F : -0.309375F, -0.31875F, (i & 2) == 0 ? 0.309375F : -0.309375F).mul(0.55F);
            attitude.transform(point);
            spots.add(new ThermalSignatures.Spot(pos.add(point.x, point.y + 0.24062501F, point.z), 0.07F, heat));
         }
      } else {
         float s = 0.6F * drone.getModelScale();

         for (int i = 0; i < 4; i++) {
            point.set((i & 1) == 0 ? 0.5F : -0.5F, 0.24791668F, (i & 2) == 0 ? 0.53125F : -0.53125F).mul(s);
            attitude.transform(point);
            spots.add(new ThermalSignatures.Spot(pos.add(point.x, point.y, point.z), 0.075F * drone.getModelScale(), heat));
         }

         point.set(0.0F, 0.33125F * s, 0.0F);
         attitude.transform(point);
         spots.add(new ThermalSignatures.Spot(pos.add(point.x, point.y, point.z), 0.09F * drone.getModelScale(), heat * 0.55F));
      }
   }

   private static void addTube(Rpg26TubeEntity tube, float partialTick, List<ThermalSignatures.Spot> spots) {
      Entity viewer = Minecraft.getInstance().getCameraEntity();
      if (tube.tickCount >= 12 || !(viewer instanceof FpvDroneEntity) || !(viewer.distanceToSqr(tube) < 4.0)) {
         float heat = 1.0F * (float)Math.exp(-(tube.tickCount + partialTick) / 20.0F / 90.0F);
         if (!(heat <= 0.02F)) {
            Vec3 pos = lerpPos(tube, partialTick).add(0.0, 0.056250002F, 0.0);
            Quaternionf turn = new Quaternionf().rotateY((float)Math.toRadians(-tube.getHeading())).rotateX((float)Math.toRadians(tube.getTumble(partialTick)));
            Vector3f point = new Vector3f();

            for (int i = 0; i < 5; i++) {
               point.set(0.0F, 0.0F, -Mth.lerp(i / 4.0F, -0.84375F, 0.53125F) * 0.6F);
               turn.transform(point);
               spots.add(new ThermalSignatures.Spot(pos.add(point.x, point.y, point.z), 0.09F, heat));
            }
         }
      }
   }

   private static void addJet(Vec3 centre, Vec3 nozzle, float radius, float heat, float thrust, List<ThermalSignatures.Spot> spots) {
      spots.add(new ThermalSignatures.Spot(nozzle, radius, heat));
      Vec3 back = nozzle.subtract(centre);
      if (!(back.lengthSqr() < 1.0E-4) && !(thrust <= 0.05F)) {
         Vec3 dir = back.normalize();

         for (int i = 1; i <= 4; i++) {
            float k = i / 4.0F;
            spots.add(
               new ThermalSignatures.Spot(nozzle.add(dir.scale(radius * 2.2 * i)), radius * (1.0F + 0.5F * i), heat * thrust * (0.75F - 0.6F * k))
            );
         }
      }
   }

   private static void collectBlasts(
      ClientLevel level, long now, List<ThermalSignatures.Spot> spots, List<ThermalSignatures.HotFace> faces, List<Float> faceHeat
   ) {
      synchronized (BLASTS) {
         Iterator<ThermalSignatures.Blast> iterator = BLASTS.iterator();

         while (iterator.hasNext()) {
            ThermalSignatures.Blast blast = iterator.next();
            float age = (float)(now - blast.startMillis) / 1000.0F;
            if (age > 60.0F) {
               iterator.remove();
            } else {
               float size = Mth.sqrt(blast.power);
               if (age < 1.5F) {
                  float t = age / 1.5F;
                  spots.add(
                     new ThermalSignatures.Spot(blast.pos.add(0.0, 0.3 + 0.6 * size * t, 0.0), (1.2F + 1.1F * size) * (0.7F + 0.5F * t), 1.0F - t * t)
                  );
               }

               if (!(age < 0.35F)) {
                  if (blast.faces == null) {
                     blast.faces = findHotFaces(level, blast);
                  }

                  float ground = Math.min(1.0F, (age - 0.35F) / 0.4F) * (float)Math.exp(-age / 20.0F);
                  if (ground > 0.02F) {
                     for (ThermalSignatures.HotFace face : blast.faces) {
                        faces.add(face);
                        faceHeat.add(ground);
                     }
                  }
               }
            }
         }
      }
   }

   private static List<ThermalSignatures.HotFace> findHotFaces(ClientLevel level, ThermalSignatures.Blast blast) {
      List<ThermalSignatures.HotFace> faces = new ArrayList<>();
      float radius = Math.min(6.0F, 1.6F + 1.1F * Mth.sqrt(blast.power));
      int reach = Mth.ceil(radius);
      BlockPos centre = BlockPos.containing(blast.pos);
      MutableBlockPos pos = new MutableBlockPos();

      for (int dx = -reach; dx <= reach; dx++) {
         for (int dy = -reach; dy <= reach; dy++) {
            for (int dz = -reach; dz <= reach; dz++) {
               pos.set(centre.getX() + dx, centre.getY() + dy, centre.getZ() + dz);
               if (!(pos.distToCenterSqr(blast.pos) > (radius + 0.9) * (radius + 0.9)) && isSolid(level, pos)) {
                  for (Direction side : Direction.values()) {
                     if (!isSolid(level, pos.relative(side))) {
                        addFace(faces, pos, side, blast.pos, radius);
                     }
                  }
               }
            }
         }
      }

      return faces;
   }

   private static boolean isSolid(ClientLevel level, BlockPos pos) {
      return level.getBlockState(pos).canOcclude();
   }

   private static void addFace(List<ThermalSignatures.HotFace> faces, BlockPos pos, Direction side, Vec3 blast, float radius) {
      float[] corners = faceCorners(pos, side);
      float[] heat = new float[4];
      float hottest = 0.0F;

      for (int i = 0; i < 4; i++) {
         double dx = corners[i * 3] - blast.x;
         double dy = corners[i * 3 + 1] - blast.y;
         double dz = corners[i * 3 + 2] - blast.z;
         float t = (float)Math.sqrt(dx * dx + dy * dy + dz * dz) / radius;
         heat[i] = 1.0F - Mth.clamp((t - 0.35F) / 0.65F, 0.0F, 1.0F);
         heat[i] = heat[i] * heat[i] * (3.0F - 2.0F * heat[i]);
         hottest = Math.max(hottest, heat[i]);
      }

      if (hottest > 0.01F) {
         faces.add(new ThermalSignatures.HotFace(corners, heat));
      }
   }

   private static float[] faceCorners(BlockPos pos, Direction side) {
      float x = pos.getX();
      float y = pos.getY();
      float z = pos.getZ();
      float o = 0.02F;

      return switch (side) {
         case UP -> new float[]{x, y + 1.0F + 0.02F, z, x + 1.0F, y + 1.0F + 0.02F, z, x + 1.0F, y + 1.0F + 0.02F, z + 1.0F, x, y + 1.0F + 0.02F, z + 1.0F};
         case DOWN -> new float[]{x, y - 0.02F, z, x, y - 0.02F, z + 1.0F, x + 1.0F, y - 0.02F, z + 1.0F, x + 1.0F, y - 0.02F, z};
         case NORTH -> new float[]{x, y, z - 0.02F, x, y + 1.0F, z - 0.02F, x + 1.0F, y + 1.0F, z - 0.02F, x + 1.0F, y, z - 0.02F};
         case SOUTH -> new float[]{x, y, z + 1.0F + 0.02F, x + 1.0F, y, z + 1.0F + 0.02F, x + 1.0F, y + 1.0F, z + 1.0F + 0.02F, x, y + 1.0F, z + 1.0F + 0.02F};
         case WEST -> new float[]{x - 0.02F, y, z, x - 0.02F, y, z + 1.0F, x - 0.02F, y + 1.0F, z + 1.0F, x - 0.02F, y + 1.0F, z};
         case EAST -> new float[]{x + 1.0F + 0.02F, y, z, x + 1.0F + 0.02F, y + 1.0F, z, x + 1.0F + 0.02F, y + 1.0F, z + 1.0F, x + 1.0F + 0.02F, y, z + 1.0F};
         default -> throw new IncompatibleClassChangeError();
      };
   }

   private static Vec3 lerpPos(Entity entity, float partialTick) {
      return new Vec3(
         Mth.lerp(partialTick, entity.xo, entity.getX()),
         Mth.lerp(partialTick, entity.yo, entity.getY()),
         Mth.lerp(partialTick, entity.zo, entity.getZ())
      );
   }

   private static void draw(Minecraft minecraft, Vec3 camera, List<ThermalSignatures.Spot> spots, List<ThermalSignatures.HotFace> faces, List<Float> faceHeat) {
      Matrix4f view = VIEW;
      minecraft.getMainRenderTarget().bindWrite(false);
      RenderSystem.backupProjectionMatrix();
      RenderSystem.setProjectionMatrix(new Matrix4f(PROJECTION), VertexSorting.DISTANCE_TO_ORIGIN);
      PoseStack modelView = RenderSystem.getModelViewStack();
      modelView.pushPose();
      modelView.setIdentity();
      RenderSystem.applyModelViewMatrix();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.enableDepthTest();
      RenderSystem.depthMask(false);
      RenderSystem.disableCull();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);

      try {
         BufferBuilder buffer = Tesselator.getInstance().getBuilder();
         if (!faces.isEmpty()) {
            RenderSystem.enablePolygonOffset();
            RenderSystem.polygonOffset(-1.0F, -10.0F);
            buffer.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            Vector3f corner = new Vector3f();

            for (int f = 0; f < faces.size(); f++) {
               ThermalSignatures.HotFace face = faces.get(f);
               float heat = faceHeat.get(f);

               for (int i = 0; i < 4; i++) {
                  corner.set(
                     (float)(face.corners[i * 3] - camera.x),
                     (float)(face.corners[i * 3 + 1] - camera.y),
                     (float)(face.corners[i * 3 + 2] - camera.z)
                  );
                  view.transformPosition(corner);
                  vertex(buffer, corner.x, corner.y, corner.z, Math.min(1.0F, face.heat[i] * heat));
               }
            }

            BufferUploader.drawWithShader(buffer.end());
            RenderSystem.polygonOffset(0.0F, 0.0F);
            RenderSystem.disablePolygonOffset();
         }

         if (!spots.isEmpty()) {
            buffer.begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
            Vector3f centre = new Vector3f();

            for (ThermalSignatures.Spot spot : spots) {
               if (!(spot.intensity <= 0.01F)) {
                  centre.set(
                     (float)(spot.pos.x - camera.x), (float)(spot.pos.y - camera.y), (float)(spot.pos.z - camera.z)
                  );
                  view.transformPosition(centre);
                  if (!(centre.z > -0.05F)) {
                     float distance = centre.length();
                     float radius = Math.max(spot.radius, distance * 0.0035F);
                     if (distance > radius * 1.5F) {
                        centre.mul((distance - radius * 0.9F) / distance);
                     }

                     addGlow(buffer, centre, radius, Math.min(1.0F, spot.intensity));
                  }
               }
            }

            BufferUploader.drawWithShader(buffer.end());
            return;
         }
      } finally {
         RenderSystem.enableCull();
         RenderSystem.depthMask(true);
         RenderSystem.disableBlend();
         modelView.popPose();
         RenderSystem.applyModelViewMatrix();
         RenderSystem.restoreProjectionMatrix();
      }
   }

   private static void addGlow(BufferBuilder buffer, Vector3f c, float radius, float intensity) {
      float inner = radius * 0.45F;
      float core = intensity;
      float mid = intensity * 0.85F;

      for (int i = 0; i < 12; i++) {
         double a0 = (Math.PI * 2) * i / 12.0;
         double a1 = (Math.PI * 2) * (i + 1) / 12.0;
         float c0 = (float)Math.cos(a0);
         float s0 = (float)Math.sin(a0);
         float c1 = (float)Math.cos(a1);
         float s1 = (float)Math.sin(a1);
         vertex(buffer, c.x, c.y, c.z, core);
         vertex(buffer, c.x + c0 * inner, c.y + s0 * inner, c.z, mid);
         vertex(buffer, c.x + c1 * inner, c.y + s1 * inner, c.z, mid);
         vertex(buffer, c.x + c0 * inner, c.y + s0 * inner, c.z, mid);
         vertex(buffer, c.x + c0 * radius, c.y + s0 * radius, c.z, 0.0F);
         vertex(buffer, c.x + c1 * radius, c.y + s1 * radius, c.z, 0.0F);
         vertex(buffer, c.x + c0 * inner, c.y + s0 * inner, c.z, mid);
         vertex(buffer, c.x + c1 * radius, c.y + s1 * radius, c.z, 0.0F);
         vertex(buffer, c.x + c1 * inner, c.y + s1 * inner, c.z, mid);
      }
   }

   private static void vertex(BufferBuilder buffer, float x, float y, float z, float alpha) {
      buffer.vertex(x, y, z).color(1.0F, 1.0F, 1.0F, alpha).endVertex();
   }

   private static final class Blast {
      final Vec3 pos;
      final float power;
      final long startMillis;
      List<ThermalSignatures.HotFace> faces;

      Blast(Vec3 pos, float power, long startMillis) {
         this.pos = pos;
         this.power = power;
         this.startMillis = startMillis;
      }
   }

   private record HotFace(float[] corners, float[] heat) {
   }

   private record Spot(Vec3 pos, float radius, float intensity) {
   }
}
