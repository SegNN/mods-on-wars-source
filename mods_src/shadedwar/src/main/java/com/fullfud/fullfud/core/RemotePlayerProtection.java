package com.fullfud.fullfud.core;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "fullfud",
   bus = Bus.FORGE
)
public final class RemotePlayerProtection {
   private static final String ROOT_TAG = "fullfud_remote_protection";
   private static final String TAG_EXPIRES_AT = "ExpiresAt";
   private static final String TAG_DRONE_UUID = "Drone";
   private static final String TAG_DRONE_DIM = "DroneDim";
   private static final String TAG_HAZARD_DRONE_UUID = "fullfud_protected_drone";
   private static final String TAG_HAZARD_DRONE_DIM = "fullfud_protected_drone_dim";
   private static final long DURATION_TICKS = 20L;

   private RemotePlayerProtection() {
   }

   public static void touch(ServerPlayer player) {
      touch(player, null, 0.0);
   }

   public static void touch(ServerPlayer player, Entity drone, double radius) {
      if (player != null) {
         CompoundTag root = player.getPersistentData();
         CompoundTag protectionTag = root.contains("fullfud_remote_protection", 10) ? root.getCompound("fullfud_remote_protection") : new CompoundTag();
         protectionTag.putLong("ExpiresAt", currentTick(player) + 20L);
         if (drone != null) {
            protectionTag.putUUID("Drone", drone.getUUID());
            protectionTag.putString("DroneDim", drone.level().dimension().location().toString());
         }

         root.put("fullfud_remote_protection", protectionTag);
         player.fallDistance = 0.0F;
      }
   }

   public static void markHazard(Entity hazard, Entity drone) {
      if (hazard != null && drone != null) {
         CompoundTag root = hazard.getPersistentData();
         root.putUUID("fullfud_protected_drone", drone.getUUID());
         root.putString("fullfud_protected_drone_dim", drone.level().dimension().location().toString());
      }
   }

   public static void copyHazardTag(Entity target, Entity source) {
      if (target != null && source != null) {
         CompoundTag sourceTag = source.getPersistentData();
         if (sourceTag.hasUUID("fullfud_protected_drone") && sourceTag.contains("fullfud_protected_drone_dim", 8)) {
            CompoundTag targetTag = target.getPersistentData();
            targetTag.putUUID("fullfud_protected_drone", sourceTag.getUUID("fullfud_protected_drone"));
            targetTag.putString("fullfud_protected_drone_dim", sourceTag.getString("fullfud_protected_drone_dim"));
         }
      }
   }

   public static void tick(ServerPlayer player) {
      if (player != null) {
         CompoundTag root = player.getPersistentData();
         if (root.contains("fullfud_remote_protection", 10)) {
            CompoundTag protectionTag = root.getCompound("fullfud_remote_protection");
            if (currentTick(player) > protectionTag.getLong("ExpiresAt")) {
               clear(player);
            } else {
               player.fallDistance = 0.0F;
            }
         }
      }
   }

   public static void clear(ServerPlayer player) {
      if (player != null) {
         player.fallDistance = 0.0F;
         player.getPersistentData().remove("fullfud_remote_protection");
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onLivingAttack(LivingAttackEvent event) {
      if (event != null && event.getEntity() instanceof ServerPlayer player) {
         if (shouldCancelDamage(player, event.getSource())) {
            event.setCanceled(true);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onLivingHurt(LivingHurtEvent event) {
      if (event != null && event.getEntity() instanceof ServerPlayer player) {
         if (shouldCancelDamage(player, event.getSource())) {
            event.setCanceled(true);
            event.setAmount(0.0F);
         }
      }
   }

   private static boolean shouldCancelDamage(ServerPlayer player, DamageSource source) {
      if (player == null || source == null) {
         return false;
      } else if (source.is(DamageTypes.GENERIC_KILL)) {
         return false;
      } else {
         RemotePlayerProtection.ProtectedDrone protectedDrone = resolveProtectedDrone(player);
         return protectedDrone == null
            ? false
            : matchesProtectedDrone(protectedDrone, source.getDirectEntity()) || matchesProtectedDrone(protectedDrone, source.getEntity());
      }
   }

   private static RemotePlayerProtection.ProtectedDrone resolveProtectedDrone(ServerPlayer player) {
      CompoundTag root = player.getPersistentData();
      if (!root.contains("fullfud_remote_protection", 10)) {
         return null;
      } else {
         CompoundTag protectionTag = root.getCompound("fullfud_remote_protection");
         if (currentTick(player) > protectionTag.getLong("ExpiresAt")) {
            clear(player);
            return null;
         } else if (protectionTag.hasUUID("Drone") && protectionTag.contains("DroneDim", 8)) {
            ResourceLocation dimensionId = ResourceLocation.tryParse(protectionTag.getString("DroneDim"));
            return dimensionId == null ? null : new RemotePlayerProtection.ProtectedDrone(protectionTag.getUUID("Drone"), dimensionId);
         } else {
            return null;
         }
      }
   }

   private static boolean matchesProtectedDrone(RemotePlayerProtection.ProtectedDrone protectedDrone, Entity sourceEntity) {
      if (protectedDrone != null && sourceEntity != null) {
         if (sourceEntity.getUUID().equals(protectedDrone.droneId) && sourceEntity.level().dimension().location().equals(protectedDrone.dimensionId)) {
            return true;
         } else {
            CompoundTag root = sourceEntity.getPersistentData();
            return root.hasUUID("fullfud_protected_drone")
               && root.getUUID("fullfud_protected_drone").equals(protectedDrone.droneId)
               && root.contains("fullfud_protected_drone_dim", 8)
               && protectedDrone.dimensionId.toString().equals(root.getString("fullfud_protected_drone_dim"));
         }
      } else {
         return false;
      }
   }

   private static long currentTick(ServerPlayer player) {
      return player.serverLevel().getGameTime();
   }

   private record ProtectedDrone(UUID droneId, ResourceLocation dimensionId) {
   }
}
