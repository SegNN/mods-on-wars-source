package com.fullfud.fullfud.common.entity;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

final class ShahedSaveData {
   private static final String TAG_THRUST = "Thrust";
   private static final String TAG_MOTION = "Motion";
   private static final String TAG_OWNER = "Owner";
   private static final String TAG_OWNER_VIEW = "OwnerView";
   private static final String TAG_ARMED = "Armed";
   private static final String TAG_LAUNCH_Y = "LaunchY";
   private static final String TAG_BODY_YAW = "BodyYaw";
   private static final String TAG_BODY_PITCH = "BodyPitch";
   private static final String TAG_BODY_ROLL = "BodyRoll";
   private static final String TAG_SERVER_YAW = "ServerYaw";
   private static final String TAG_SERVER_PITCH = "ServerPitch";
   private static final String TAG_REMOTE_INIT = "RemoteInit";
   private static final String TAG_BOOSTER = "Booster";
   private static final String TAG_LAUNCH_TICKS = "LaunchTicks";
   private static final String TAG_RAIL_LEFT = "RailLeft";
   private static final String TAG_MISSION = "Mission";
   private static final String TAG_COLOR = "Color";
   private static final String TAG_ON_LAUNCHER = "OnLauncher";
   private static final String TAG_LAUNCHER_UUID = "LauncherUUID";
   private static final String TAG_PROJECTILE_HITS = "ProjectileHits";
   private static final String TAG_DAMAGE_TARGET_SPEED = "DamageTargetSpeed";
   private static final String TAG_WING_DAMAGE_START_PITCH = "WingDamageStartPitch";
   private static final String TAG_WING_DAMAGE_START_Y = "WingDamageStartY";
   private static final String TAG_WING_DAMAGE_GROUND_Y = "WingDamageGroundY";
   private static final String TAG_LINEAR_VELOCITY = "LinearVelocity";
   private static final String TAG_FUEL = "FuelMass";
   private static final String TAG_SPEED_SCALE = "SpeedScale";
   private static final String TAG_SESS_X = "SessX";
   private static final String TAG_SESS_Y = "SessY";
   private static final String TAG_SESS_Z = "SessZ";
   private static final String TAG_SESS_YAW = "SessYaw";
   private static final String TAG_SESS_PITCH = "SessPitch";
   private static final String TAG_SESS_DIM = "SessDim";
   private static final String TAG_SESS_GM = "SessGM";
   private static final String TAG_CONTROLLER = "ControllerUUID";
   private static final String TAG_KEEP_CHUNKS = "KeepChunks";

   private ShahedSaveData() {
   }

   static void read(ShahedDroneEntity drone, CompoundTag tag) {
      drone.setThrust(tag.getFloat("Thrust"));
      if (tag.contains("LinearVelocity", 9)) {
         ListTag list = tag.getList("LinearVelocity", 6);
         drone.linearVelocity = new Vec3(list.getDouble(0), list.getDouble(1), list.getDouble(2));
      } else if (tag.contains("Motion", 9)) {
         ListTag legacy = tag.getList("Motion", 6);
         drone.linearVelocity = new Vec3(legacy.getDouble(0) * 20.0, legacy.getDouble(1) * 20.0, legacy.getDouble(2) * 20.0);
      } else {
         drone.linearVelocity = Vec3.ZERO;
      }

      if (tag.hasUUID("Owner")) {
         drone.ownerUUID = tag.getUUID("Owner");
      }

      drone.ownerViewDistance = Math.max(2, tag.getInt("OwnerView"));
      drone.armed = tag.getBoolean("Armed");
      drone.launchBaselineY = tag.contains("LaunchY") ? tag.getDouble("LaunchY") : drone.getY();
      drone.fuelMass = tag.contains("FuelMass") ? tag.getDouble("FuelMass") : 45.0;
      drone.speedScale = tag.contains("SpeedScale", 6) ? tag.getDouble("SpeedScale") : 1.0;
      drone.bodyYaw = tag.contains("BodyYaw") ? tag.getDouble("BodyYaw") : drone.getYRot();
      drone.bodyPitch = tag.contains("BodyPitch") ? tag.getDouble("BodyPitch") : drone.getXRot();
      drone.bodyRoll = tag.contains("BodyRoll") ? tag.getDouble("BodyRoll") : 0.0;
      drone.getEntityData().set(ShahedDroneEntity.DATA_SERVER_YAW, tag.contains("ServerYaw") ? tag.getFloat("ServerYaw") : drone.getYRot());
      drone.getEntityData().set(ShahedDroneEntity.DATA_SERVER_PITCH, tag.contains("ServerPitch") ? tag.getFloat("ServerPitch") : drone.getXRot());
      drone.bodyPitchO = drone.bodyPitch;
      drone.bodyRollO = drone.bodyRoll;
      drone.remoteInitialized = tag.getBoolean("RemoteInit");
      drone.boosterTicks = tag.getInt("Booster");
      drone.launchTicks = tag.getInt("LaunchTicks");
      drone.railLeft = tag.getDouble("RailLeft");
      drone.mission = tag.contains("Mission", 10) ? ShahedMission.load(tag.getCompound("Mission")) : null;
      if (tag.contains("Color")) {
         drone.setColor(ShahedColor.byId(tag.getInt("Color")));
      }

      boolean onLauncher = tag.getBoolean("OnLauncher");
      drone.getEntityData().set(ShahedDroneEntity.DATA_ON_LAUNCHER, onLauncher);
      if (onLauncher && tag.hasUUID("LauncherUUID")) {
         drone.mountedLauncherUuid = tag.getUUID("LauncherUUID");
         drone.mountedLauncherId = -1;
      } else {
         drone.mountedLauncherUuid = null;
         drone.mountedLauncherId = -1;
      }

      drone.projectileHitCount = tag.getInt("ProjectileHits");
      drone.crippledHorizontalTargetSpeed = tag.contains("DamageTargetSpeed") ? tag.getDouble("DamageTargetSpeed") : -1.0;
      if (drone.projectileHitCount <= 0) {
         drone.crippledHorizontalTargetSpeed = -1.0;
      }

      drone.damageSmokeAccumulator = 0.0;
      if (tag.contains("DamageFlags")) {
         drone.getEntityData().set(ShahedDroneEntity.DATA_DAMAGE_FLAGS, tag.getByte("DamageFlags"));
      }

      drone.wingDamageStartPitch = drone.isWingBroken() && tag.contains("WingDamageStartPitch")
         ? Mth.clamp(tag.getDouble("WingDamageStartPitch"), -85.0, 85.0)
         : drone.bodyPitch;
      drone.wingDamageStartY = drone.isWingBroken() && tag.contains("WingDamageStartY") ? tag.getDouble("WingDamageStartY") : drone.getY();
      drone.wingDamageGroundY = drone.isWingBroken() && tag.contains("WingDamageGroundY") ? tag.getDouble("WingDamageGroundY") : drone.getY() - 32.0;
      drone.integratedBrokenWings = ShahedDroneEntity.brokenWingCount(drone.getDamageFlags());
      if (tag.contains("TargetSpinRate")) {
         drone.targetSpinRate = tag.getDouble("TargetSpinRate");
      }

      if (tag.contains("BurnTicks")) {
         drone.burnTicks = tag.getInt("BurnTicks");
      }

      if (tag.hasUUID("ControllerUUID")) {
         drone.controllingPlayer = tag.getUUID("ControllerUUID");
         if (tag.contains("SessX")) {
            Vec3 origin = new Vec3(tag.getDouble("SessX"), tag.getDouble("SessY"), tag.getDouble("SessZ"));
            float yaw = tag.getFloat("SessYaw");
            float pitch = tag.getFloat("SessPitch");
            ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(tag.getString("SessDim")));
            GameType gm = GameType.byId(tag.getInt("SessGM"));
            drone.controlSession = new ShahedRemoteControl.ControlSession(dim, origin, yaw, pitch, gm);
         }
      }

      drone.keepChunksLoadedWithoutPlayer = tag.getBoolean("KeepChunks");
      drone.updateBoundingBox();
   }

   static void write(ShahedDroneEntity drone, CompoundTag tag) {
      tag.putFloat("Thrust", drone.getThrust());
      ListTag list = new ListTag();
      list.add(DoubleTag.valueOf(drone.linearVelocity.x));
      list.add(DoubleTag.valueOf(drone.linearVelocity.y));
      list.add(DoubleTag.valueOf(drone.linearVelocity.z));
      tag.put("LinearVelocity", list);
      if (drone.ownerUUID != null) {
         tag.putUUID("Owner", drone.ownerUUID);
         tag.putInt("OwnerView", drone.ownerViewDistance);
      }

      tag.putBoolean("Armed", drone.armed);
      tag.putDouble("LaunchY", drone.launchBaselineY);
      tag.putDouble("FuelMass", drone.fuelMass);
      tag.putDouble("SpeedScale", drone.speedScale);
      tag.putDouble("BodyYaw", drone.bodyYaw);
      tag.putDouble("BodyPitch", drone.bodyPitch);
      tag.putDouble("BodyRoll", drone.bodyRoll);
      tag.putFloat("ServerYaw", (Float)drone.getEntityData().get(ShahedDroneEntity.DATA_SERVER_YAW));
      tag.putFloat("ServerPitch", (Float)drone.getEntityData().get(ShahedDroneEntity.DATA_SERVER_PITCH));
      tag.putBoolean("RemoteInit", drone.remoteInitialized);
      tag.putInt("Booster", drone.boosterTicks);
      tag.putInt("LaunchTicks", drone.launchTicks);
      tag.putDouble("RailLeft", drone.railLeft);
      if (drone.mission != null) {
         tag.put("Mission", drone.mission.save());
      }

      tag.putInt("Color", drone.getColor().getId());
      if (drone.isOnLauncher() && drone.mountedLauncherUuid != null) {
         tag.putBoolean("OnLauncher", true);
         tag.putUUID("LauncherUUID", drone.mountedLauncherUuid);
      }

      if (drone.projectileHitCount > 0) {
         tag.putInt("ProjectileHits", drone.projectileHitCount);
         tag.putDouble("DamageTargetSpeed", Math.max(0.0, drone.crippledHorizontalTargetSpeed));
      }

      tag.putByte("DamageFlags", drone.getDamageFlags());
      if (drone.isWingBroken()) {
         tag.putDouble("WingDamageStartPitch", drone.wingDamageStartPitch);
         tag.putDouble("WingDamageStartY", drone.wingDamageStartY);
         tag.putDouble("WingDamageGroundY", drone.wingDamageGroundY);
      }

      tag.putDouble("TargetSpinRate", drone.targetSpinRate);
      tag.putInt("BurnTicks", drone.burnTicks);
      if (drone.controllingPlayer != null) {
         tag.putUUID("ControllerUUID", drone.controllingPlayer);
      }

      ShahedRemoteControl.ControlSession controlSession = drone.controlSession;
      if (controlSession != null) {
         tag.putDouble("SessX", controlSession.originPos.x);
         tag.putDouble("SessY", controlSession.originPos.y);
         tag.putDouble("SessZ", controlSession.originPos.z);
         tag.putFloat("SessYaw", controlSession.originYaw);
         tag.putFloat("SessPitch", controlSession.originPitch);
         tag.putString("SessDim", controlSession.originDimension.location().toString());
         tag.putInt("SessGM", controlSession.originalGameType.getId());
      }

      tag.putBoolean("KeepChunks", drone.keepChunksLoadedWithoutPlayer);
   }
}
