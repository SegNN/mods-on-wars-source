package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.common.entity.drone.DronePreset;
import com.fullfud.fullfud.common.entity.drone.FpvDroneConfig;
import com.fullfud.fullfud.core.FullfudRegistries;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

final class FpvDroneSaveData {
   private static final String TAG_ARMED = "Armed";
   private static final String TAG_THRUST = "Thrust";
   private static final String TAG_ROLL = "Roll";
   private static final String TAG_VELOCITY = "Velocity";
   private static final String TAG_OWNER = "Owner";
   private static final String TAG_CONTROLLER = "Controller";
   private static final String TAG_BATTERY = "Battery";
   private static final String TAG_SESSION_DIM = "SessDim";
   private static final String TAG_SESSION_X = "SessX";
   private static final String TAG_SESSION_Y = "SessY";
   private static final String TAG_SESSION_Z = "SessZ";
   private static final String TAG_SESSION_YAW = "SessYaw";
   private static final String TAG_SESSION_PITCH = "SessPitch";
   private static final String TAG_SESSION_GAMEMODE = "SessGM";
   private static final String TAG_KEEP_CHUNKS = "KeepChunks";
   private static final String TAG_SIGNAL_RANGE_SCALE = "SignalRangeScale";
   private static final String TAG_SIGNAL_PENETRATION_SCALE = "SignalPenetrationScale";
   private static final String TAG_PRESET = "Preset";
   private static final String TAG_CONFIG = "DroneConfig";
   private static final String TAG_EVER_ARMED = "EverArmed";

   private FpvDroneSaveData() {
   }

   static void read(FpvDroneEntity drone, CompoundTag tag) {
      if (tag.contains("Preset")) {
         drone.setDronePreset(DronePreset.fromOrdinal(tag.getInt("Preset")));
      }

      if (tag.contains("DroneConfig", 10)) {
         drone.setDroneConfig(FpvDroneConfig.fromTag(tag.getCompound("DroneConfig")));
      } else {
         drone.setDroneConfig(FpvDroneConfig.fromPreset(drone.getDronePreset()));
      }

      drone.setArmed(tag.getBoolean("Armed"));
      drone.targetThrottle = tag.getFloat("Thrust");
      drone.throttleOutput = drone.targetThrottle;
      drone.droneRoll = tag.getDouble("Roll");
      drone.droneRollO = drone.droneRoll;
      if (tag.contains("Battery")) {
         drone.getEntityData().set(FpvDroneEntity.DATA_BATTERY, tag.getInt("Battery"));
      }

      drone.getEntityData().set(FpvDroneEntity.DATA_HAS_BATTERY, !tag.contains("HasBattery") || tag.getBoolean("HasBattery"));
      drone.setStatus((byte)4, tag.getBoolean("Thermal"));
      drone.setStatus((byte)8, tag.getBoolean("RpgSpent"));
      drone.applyLauncherMass();
      drone.everArmed = tag.getBoolean("EverArmed");
      drone.updateQuaternionFromEuler();
      drone.syncQuaternionToData();
      drone.physicsInitialized = true;
      if (tag.contains("Velocity", 9)) {
         ListTag list = tag.getList("Velocity", 6);
         if (list.size() == 3) {
            drone.setDeltaMovement(list.getDouble(0), list.getDouble(1), list.getDouble(2));
         }
      }

      drone.linearVelocity = drone.getDeltaMovement().scale(20.0);
      if (tag.hasUUID("Owner")) {
         drone.owner = tag.getUUID("Owner");
      }

      drone.getEntityData().set(FpvDroneEntity.DATA_CONTROLLER, Optional.empty());
      drone.session = null;
      drone.controlTimeoutTicks = 0;
      drone.syncRemoteActiveState();
      drone.keepChunksLoadedWithoutPlayer = tag.getBoolean("KeepChunks");
      if (tag.contains("SignalRangeScale", 6) || tag.contains("SignalPenetrationScale", 6)) {
         double rangeScale = tag.contains("SignalRangeScale", 6) ? tag.getDouble("SignalRangeScale") : drone.signalRangeScale;
         double penetrationScale = tag.contains("SignalPenetrationScale", 6) ? tag.getDouble("SignalPenetrationScale") : drone.signalPenetrationScale;
         drone.setSignalScales(rangeScale, penetrationScale);
      }
   }

   static void write(FpvDroneEntity drone, CompoundTag tag) {
      tag.putInt("Preset", drone.getDronePreset().ordinal());
      tag.put("DroneConfig", drone.droneConfig.save());
      tag.putBoolean("Armed", drone.isArmed());
      tag.putFloat("Thrust", drone.targetThrottle);
      tag.putDouble("Roll", drone.droneRoll);
      tag.putInt("Battery", drone.getBatteryTicks());
      tag.putBoolean("HasBattery", drone.hasBattery());
      tag.putBoolean("Thermal", drone.hasThermalCamera());
      tag.putBoolean("RpgSpent", ((Byte)drone.getEntityData().get(FpvDroneEntity.DATA_STATUS) & 8) != 0);
      tag.putBoolean("EverArmed", drone.everArmed);
      Vec3 vel = drone.getDeltaMovement();
      ListTag velocityList = new ListTag();
      velocityList.add(DoubleTag.valueOf(vel.x));
      velocityList.add(DoubleTag.valueOf(vel.y));
      velocityList.add(DoubleTag.valueOf(vel.z));
      tag.put("Velocity", velocityList);
      if (drone.owner != null) {
         tag.putUUID("Owner", drone.owner);
      }

      tag.putBoolean("KeepChunks", drone.keepChunksLoadedWithoutPlayer);
      tag.putDouble("SignalRangeScale", drone.getSignalRangeScale());
      tag.putDouble("SignalPenetrationScale", drone.getSignalPenetrationScale());
   }

   static ItemStack createDropStack(FpvDroneEntity drone) {
      ItemStack stack = new ItemStack(resolveDropItem(drone));
      CompoundTag tag = stack.getOrCreateTag();
      tag.putBoolean("HasBattery", drone.hasBattery());
      tag.putInt("Battery", drone.getBatteryTicks());
      if (drone.hasThermalCamera()) {
         tag.putBoolean("Thermal", true);
      }

      if (drone.carriesLauncher() && !drone.isRpgLoaded()) {
         tag.putBoolean("RpgSpent", true);
      }

      return stack;
   }

   static void applyItemState(FpvDroneEntity drone, ItemStack stack) {
      CompoundTag tag = stack.getTag();
      if (tag != null) {
         if (tag.contains("HasBattery")) {
            drone.getEntityData().set(FpvDroneEntity.DATA_HAS_BATTERY, tag.getBoolean("HasBattery"));
         }

         if (tag.contains("Battery")) {
            drone.getEntityData().set(FpvDroneEntity.DATA_BATTERY, Mth.clamp(tag.getInt("Battery"), 0, 12000));
         }

         drone.setStatus((byte)4, tag.getBoolean("Thermal"));
         drone.setStatus((byte)8, tag.getBoolean("RpgSpent"));
         drone.applyLauncherMass();
      }
   }

   private static int resolveSignalMultiplier(FpvDroneEntity drone) {
      double rangeScale = drone.getSignalRangeScale();
      if (rangeScale >= 3.0) {
         return 4;
      } else {
         return rangeScale >= 1.5 ? 2 : 1;
      }
   }

   private static Item resolveDropItem(FpvDroneEntity drone) {
      int signalMultiplier = resolveSignalMultiplier(drone);

      return switch (drone.getDronePreset()) {
         case P1_SUN -> (Item)FullfudRegistries.P1_SUN_ITEM.get();
         case RPG26_10INCH -> (Item)FullfudRegistries.FPV_DRONE_RPG26_ITEM.get();
         case TINY_WHOOP -> {
            switch (signalMultiplier) {
               case 2:
                  yield (Item)FullfudRegistries.FPV_DRONE_WHOOP_ITEM_X2.get();
               case 4:
                  yield (Item)FullfudRegistries.FPV_DRONE_WHOOP_ITEM_X4.get();
               default:
                  yield (Item)FullfudRegistries.FPV_DRONE_WHOOP_ITEM.get();
            }
         }
         case STRIKE_7INCH -> {
            switch (signalMultiplier) {
               case 2:
                  yield (Item)FullfudRegistries.FPV_DRONE_STRIKE_ITEM_X2.get();
               case 4:
                  yield (Item)FullfudRegistries.FPV_DRONE_STRIKE_ITEM_X4.get();
               default:
                  yield (Item)FullfudRegistries.FPV_DRONE_STRIKE_ITEM.get();
            }
         }
         case STANDARD_STRIKE -> {
            switch (signalMultiplier) {
               case 2:
                  yield (Item)FullfudRegistries.FPV_DRONE_ITEM_X2.get();
               case 4:
                  yield (Item)FullfudRegistries.FPV_DRONE_ITEM_X4.get();
               default:
                  yield (Item)FullfudRegistries.FPV_DRONE_ITEM.get();
            }
         }
      };
   }
}
