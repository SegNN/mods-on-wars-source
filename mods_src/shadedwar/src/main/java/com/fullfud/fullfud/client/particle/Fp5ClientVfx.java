package com.fullfud.fullfud.client.particle;

import com.fullfud.fullfud.client.vfx.AtmosphericSkyGlow;
import com.fullfud.fullfud.client.vfx.VfxLightingRegistry;
import com.fullfud.fullfud.client.vfx.VfxRenderPipeline;
import com.fullfud.fullfud.client.vfx.VfxTrailManager;
import com.fullfud.fullfud.common.entity.AirframeGeometry;
import com.fullfud.fullfud.common.entity.Fp5FlamingoEntity;
import com.fullfud.fullfud.common.entity.Geran5Entity;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@OnlyIn(Dist.CLIENT)
public final class Fp5ClientVfx {
   private static final Map<UUID, Vec3> LAST_POSITIONS = new HashMap<>();
   private static final Map<UUID, Vec3> LAST_BOOSTER_ANCHORS = new HashMap<>();
   private static final Map<UUID, Vec3> LAST_JET_ANCHORS = new HashMap<>();
   private static final Map<UUID, Integer> BOOSTER_FADE_TICKS = new HashMap<>();
   private static final Map<UUID, Boolean> LAUNCH_CLOUD_SPAWNED = new HashMap<>();
   private static float cameraShakeIntensity = 0.0F;
   private static int cameraShakeTick = 0;

   public static Vec3 computeWingAnchor(Fp5FlamingoEntity flamingo, float partialTick, boolean isLeft) {
      return computeWingRoot(flamingo, partialTick, isLeft);
   }

   public static Vec3 computeWingRoot(Fp5FlamingoEntity flamingo, float partialTick, boolean isLeft) {
      if (flamingo == null) {
         return Vec3.ZERO;
      } else if (flamingo instanceof Geran5Entity) {
         return computeModelAnchor(flamingo, partialTick, flamingo.getWingModelPosition(isLeft, false));
      } else {
         float roll = flamingo.getVisualRoll(partialTick);
         float pitch = flamingo.isOnLauncher() ? flamingo.getXRot() : Mth.rotLerp(partialTick, flamingo.xRotO, flamingo.getXRot());
         float yaw = flamingo.isOnLauncher() ? flamingo.getYRot() : Mth.rotLerp(partialTick, flamingo.yRotO, flamingo.getYRot());
         float motionYaw = yaw + 180.0F;
         double posX = Mth.lerp(partialTick, flamingo.xo, flamingo.getX());
         double posY = Mth.lerp(partialTick, flamingo.yo, flamingo.getY());
         double posZ = Mth.lerp(partialTick, flamingo.zo, flamingo.getZ());
         Vec3 flamingoPos = new Vec3(posX, posY, posZ);
         Vec3 forward = Vec3.directionFromRotation(pitch, motionYaw).normalize();
         Vec3 unrolledUp = Vec3.directionFromRotation(pitch - 90.0F, motionYaw).normalize();
         Vec3 unrolledRight = forward.cross(unrolledUp).normalize();
         double rollRad = Math.toRadians(roll);
         double cosRoll = Math.cos(rollRad);
         double sinRoll = Math.sin(rollRad);
         Vec3 rolledRight = unrolledRight.scale(cosRoll).subtract(unrolledUp.scale(sinRoll)).normalize();
         double sideSign = isLeft ? -0.4 : 0.4;
         return flamingoPos.add(unrolledUp.scale(0.7875)).add(rolledRight.scale(sideSign * 2.25)).add(forward.scale(0.225));
      }
   }

   public static Vec3 computeWingDebrisAnchor(Fp5FlamingoEntity flamingo, float partialTick, boolean isLeft) {
      if (flamingo == null) {
         return Vec3.ZERO;
      } else if (flamingo instanceof Geran5Entity) {
         return computeModelAnchor(flamingo, partialTick, flamingo.getWingModelPosition(isLeft, true));
      } else {
         float roll = flamingo.getVisualRoll(partialTick);
         float pitch = flamingo.isOnLauncher() ? flamingo.getXRot() : Mth.rotLerp(partialTick, flamingo.xRotO, flamingo.getXRot());
         float yaw = flamingo.isOnLauncher() ? flamingo.getYRot() : Mth.rotLerp(partialTick, flamingo.yRotO, flamingo.getYRot());
         float motionYaw = yaw + 180.0F;
         double posX = Mth.lerp(partialTick, flamingo.xo, flamingo.getX());
         double posY = Mth.lerp(partialTick, flamingo.yo, flamingo.getY());
         double posZ = Mth.lerp(partialTick, flamingo.zo, flamingo.getZ());
         Vec3 flamingoPos = new Vec3(posX, posY, posZ);
         Vec3 forward = Vec3.directionFromRotation(pitch, motionYaw).normalize();
         Vec3 unrolledUp = Vec3.directionFromRotation(pitch - 90.0F, motionYaw).normalize();
         Vec3 unrolledRight = forward.cross(unrolledUp).normalize();
         double rollRad = Math.toRadians(roll);
         double cosRoll = Math.cos(rollRad);
         double sinRoll = Math.sin(rollRad);
         Vec3 rolledRight = unrolledRight.scale(cosRoll).subtract(unrolledUp.scale(sinRoll)).normalize();
         double sideSign = isLeft ? -1.05 : 1.05;
         return flamingoPos.add(unrolledUp.scale(0.7875)).add(rolledRight.scale(sideSign * 2.25)).add(forward.scale(0.15));
      }
   }

   public static Vec3 computeWingAnchor(Fp5FlamingoEntity flamingo, boolean isLeft) {
      return computeWingRoot(flamingo, 1.0F, isLeft);
   }

   private Fp5ClientVfx() {
   }

   public static void init(FMLClientSetupEvent event) {
      VfxRenderPipeline.init();
      AtmosphericSkyGlow.init();
      MinecraftForge.EVENT_BUS.addListener(Fp5ClientVfx::onComputeCameraAngles);
      MinecraftForge.EVENT_BUS.addListener(Fp5ClientVfx::onClientTick);
   }

   public static float getCameraShakeIntensity() {
      return cameraShakeIntensity;
   }

   public static int getCameraShakeTick() {
      return cameraShakeTick;
   }

   public static void triggerCameraShake(double distance, double speed) {
      if (!(distance > 32.0) && !(speed < 0.8)) {
         float distFactor = (float)Math.max(0.0, 1.0 - distance / 32.0);
         float speedFactor = (float)Math.min(1.5, speed / 1.2);
         float impulse = distFactor * distFactor * speedFactor;
         if (impulse > cameraShakeIntensity) {
            cameraShakeIntensity = impulse;
         }
      }
   }

   public static void triggerExplosionShake(float impulse) {
      if (Float.isFinite(impulse)) {
         cameraShakeIntensity = Math.max(cameraShakeIntensity, Mth.clamp(impulse, 0.0F, 1.0F));
      }
   }

   public static void updateDecay() {
      if (cameraShakeIntensity > 0.001F) {
         cameraShakeTick++;
         cameraShakeIntensity *= 0.85F;
         if (cameraShakeIntensity < 0.001F) {
            cameraShakeIntensity = 0.0F;
            cameraShakeTick = 0;
         }
      }
   }

   private static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         updateDecay();
      }
   }

   private static void onComputeCameraAngles(ComputeCameraAngles event) {
      if (!(cameraShakeIntensity <= 0.001F)) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null && !minecraft.isPaused() && minecraft.player != null) {
            float time = cameraShakeTick + (float)event.getPartialTick();
            float yawShake = (float)Math.sin(time * 2.1F) * cameraShakeIntensity * 3.2F;
            float pitchShake = (float)Math.cos(time * 2.7F) * cameraShakeIntensity * 2.8F;
            float rollShake = (float)Math.sin(time * 1.8F) * cameraShakeIntensity * 4.0F;
            event.setYaw(event.getYaw() + yawShake);
            event.setPitch(event.getPitch() + pitchShake);
            event.setRoll(event.getRoll() + rollShake);
         }
      }
   }

   public static Vec3 computeNozzleAnchor(Fp5FlamingoEntity flamingo, boolean booster, float partialTick) {
      return computeModelAnchor(flamingo, partialTick, flamingo.getNozzleModelPosition(booster));
   }

   public static Vec3 computeExhaustDirection(Fp5FlamingoEntity flamingo, float partialTick) {
      return computeExhaustDirection(flamingo, flamingo.isBoosterActive(), partialTick);
   }

   public static Vec3 computeExhaustDirection(Fp5FlamingoEntity flamingo, boolean booster, float partialTick) {
      float roll = flamingo.isOnLauncher() ? 0.0F : flamingo.getVisualRoll(partialTick);
      float pitch = flamingo.isOnLauncher() ? flamingo.getXRot() : Mth.rotLerp(partialTick, flamingo.xRotO, flamingo.getXRot());
      float yaw = flamingo.isOnLauncher() ? flamingo.getYRot() : Mth.rotLerp(partialTick, flamingo.yRotO, flamingo.getYRot());
      return AirframeGeometry.rotate(flamingo.getNozzleModelForward(booster), 1.0F, yaw, pitch, roll).normalize();
   }

   private static Vec3 computeModelAnchor(Fp5FlamingoEntity flamingo, float partialTick, Vec3 local) {
      float roll = flamingo.isOnLauncher() ? 0.0F : flamingo.getVisualRoll(partialTick);
      float pitch = flamingo.isOnLauncher() ? flamingo.getXRot() : Mth.rotLerp(partialTick, flamingo.xRotO, flamingo.getXRot());
      float yaw = flamingo.isOnLauncher() ? flamingo.getYRot() : Mth.rotLerp(partialTick, flamingo.yRotO, flamingo.getYRot());
      Vec3 offset = AirframeGeometry.rotate(local, flamingo.getModelScale(), yaw, pitch, roll);
      double t = Mth.clamp(partialTick, 0.0F, 1.0F);
      return new Vec3(
         Mth.lerp(t, flamingo.xo, flamingo.getX()) + offset.x,
         Mth.lerp(t, flamingo.yo, flamingo.getY()) + offset.y,
         Mth.lerp(t, flamingo.zo, flamingo.getZ()) + offset.z
      );
   }

   public static void tick(Fp5FlamingoEntity flamingo) {
      tick(flamingo, true);
   }

   public static void tick(Fp5FlamingoEntity flamingo, boolean allowLaunchCloud) {
      if (flamingo != null && flamingo.isAlive() && flamingo.isLaunched()) {
         UUID id = flamingo.getUUID();
         Vec3 currPos = flamingo.position();
         Vec3 forward = computeExhaustDirection(flamingo, 1.0F);
         boolean boosterActive = flamingo.isBoosterActive();
         Vec3 boosterAnchor = computeNozzleAnchor(flamingo, true, 1.0F);
         Vec3 jetAnchor = computeNozzleAnchor(flamingo, false, 1.0F);
         Vec3 activeAnchor = boosterActive ? boosterAnchor : jetAnchor;
         if (!flamingo.isDamaged()) {
            VfxTrailManager.sampleEntity(flamingo, activeAnchor);
         }

         if (boosterActive) {
            AtmosphericSkyGlow.updateBooster(id, boosterAnchor, flamingo.getExhaustScale(true));
         }

         Vec3 prevPos = LAST_POSITIONS.getOrDefault(id, currPos);
         LAST_POSITIONS.put(id, currPos);
         Vec3 prevBoosterAnchor = LAST_BOOSTER_ANCHORS.getOrDefault(id, boosterAnchor);
         LAST_BOOSTER_ANCHORS.put(id, boosterAnchor);
         Vec3 prevJetAnchor = LAST_JET_ANCHORS.getOrDefault(id, jetAnchor);
         LAST_JET_ANCHORS.put(id, jetAnchor);
         if (flamingo.isDamaged()) {
            VfxTrailManager.detach(id);
            AtmosphericSkyGlow.removeBooster(id);
            BOOSTER_FADE_TICKS.remove(id);
            LAUNCH_CLOUD_SPAWNED.put(id, true);
            Vec3 movement = currPos.subtract(prevPos);
            int samples = Mth.clamp((int)Math.ceil(jetAnchor.distanceTo(prevJetAnchor)), 1, 4);

            for (int i = 1; i <= samples; i++) {
               Vec3 anchor = prevJetAnchor.lerp(jetAnchor, (double)i / samples);
               DroneParticleManager.spawnDamageFireAndSmoke(anchor, movement, flamingo.getDamageHits() >= 2, flamingo.getExhaustScale(false));
            }
         } else {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft != null && minecraft.player != null) {
               Vec3 playerPos = minecraft.player.position();
               double distance = currPos.distanceTo(playerPos);
               if (distance <= 32.0) {
                  double speed = currPos.distanceTo(prevPos) > 0.001 ? currPos.distanceTo(prevPos) : flamingo.getDeltaMovement().length();
                  triggerCameraShake(distance, speed);
               }
            }

            if (boosterActive && !LAUNCH_CLOUD_SPAWNED.getOrDefault(id, false)) {
               LAUNCH_CLOUD_SPAWNED.put(id, true);
               if (allowLaunchCloud) {
                  Vec3 ignition = flamingo instanceof Geran5Entity ? boosterAnchor : currPos;
                  DroneParticleManager.spawnFlamingoLaunchPadCloud(
                     ignition.x, ignition.y, ignition.z, forward, flamingo.getExhaustScale(true)
                  );
                  if (!(flamingo instanceof Geran5Entity)) {
                     VfxRenderPipeline.addShaderpackLaunchFlash(currPos.add(0.0, 0.5, 0.0));
                     AtmosphericSkyGlow.triggerFlash(currPos.x, currPos.y, currPos.z, 2.0F, 65);
                     VfxLightingRegistry.addLaunchPadLight(boosterAnchor.add(0.0, 0.8, 0.0));
                  }
               }
            }

            double travelled = currPos.distanceTo(prevPos);
            double speed = flamingo.isTestHover() ? 2.95 : (travelled > 0.001 ? travelled : flamingo.getDeltaMovement().length());
            if (boosterActive) {
               BOOSTER_FADE_TICKS.put(id, 10);
               DroneParticleManager.spawnFlamingoExhaustFromNozzle(
                  prevBoosterAnchor, boosterAnchor, forward, true, (float)speed, flamingo.getExhaustScale(true)
               );
            } else {
               DroneParticleManager.spawnFlamingoExhaustFromNozzle(prevJetAnchor, jetAnchor, forward, false, (float)speed, flamingo.getExhaustScale(false));
               int remainingFade = BOOSTER_FADE_TICKS.getOrDefault(id, 0);
               if (remainingFade > 0) {
                  BOOSTER_FADE_TICKS.put(id, remainingFade - 1);
                  float fadeFactor = remainingFade / 10.0F;
                  DroneParticleManager.spawnFlamingoBurnoutPuff(prevBoosterAnchor, boosterAnchor, forward, fadeFactor, (float)speed);
               }
            }
         }
      }
   }

   public static void remove(UUID id) {
      if (id != null) {
         LAST_POSITIONS.remove(id);
         LAST_BOOSTER_ANCHORS.remove(id);
         LAST_JET_ANCHORS.remove(id);
         BOOSTER_FADE_TICKS.remove(id);
         LAUNCH_CLOUD_SPAWNED.remove(id);
         VfxTrailManager.detach(id);
         VfxLightingRegistry.removeRocket(id);
         AtmosphericSkyGlow.removeBooster(id);
      }
   }

   public static void clear() {
      LAST_POSITIONS.clear();
      LAST_BOOSTER_ANCHORS.clear();
      LAST_JET_ANCHORS.clear();
      BOOSTER_FADE_TICKS.clear();
      LAUNCH_CLOUD_SPAWNED.clear();
      AtmosphericSkyGlow.clear();
      VfxRenderPipeline.clear();
      cameraShakeIntensity = 0.0F;
      cameraShakeTick = 0;
   }
}
