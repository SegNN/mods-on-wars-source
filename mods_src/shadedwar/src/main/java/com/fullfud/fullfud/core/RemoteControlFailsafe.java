package com.fullfud.fullfud.core;

import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.common.entity.ShahedDroneEntity;
import com.fullfud.fullfud.common.menu.ShahedMonitorMenu;
import dev.lazurite.lattice.impl.api.ChunkPosSupplierWrapper;
import dev.lazurite.lattice.impl.api.level.InternalLatticeServerLevel;
import dev.lazurite.lattice.impl.api.player.InternalLatticeServerPlayer;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "fullfud",
   bus = Bus.FORGE
)
public final class RemoteControlFailsafe {
   private static Method chunkUpdateMethod;
   private static Field chunkMapField;
   private static Method chunkMapUpdatePlayerStatusMethod;

   private RemoteControlFailsafe() {
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.player instanceof ServerPlayer player) {
            RemotePlayerProtection.tick(player);
            CompoundTag root = player.getPersistentData();
            if (root.contains("fullfud_fpv_remote", 10)) {
               CompoundTag tag = root.getCompound("fullfud_fpv_remote");
               if (FpvDroneEntity.isRemoteControlActive(player.getServer(), player.getUUID(), tag)) {
                  clearLegacyRemotePlayerFlags(player);
                  RemotePlayerProtection.touch(player);
                  if (player.tickCount % 20 == 0) {
                     forceChunkTracking(player);
                  }
               } else {
                  FpvDroneEntity.forceRestoreFromPersistentData(player, tag);
                  root.remove("fullfud_fpv_remote");
               }
            }

            if (root.contains("fullfud_shahed_remote", 10)) {
               CompoundTag tag = root.getCompound("fullfud_shahed_remote");
               boolean active = player.containerMenu instanceof ShahedMonitorMenu menu
                  && tag.hasUUID("Drone")
                  && menu.getDroneId() != null
                  && menu.getDroneId().equals(tag.getUUID("Drone"));
               if (active) {
                  clearLegacyRemotePlayerFlags(player);
                  RemotePlayerProtection.touch(player);
                  keepShahedOperatorAnchored(player, tag);
                  if (player.tickCount % 20 == 0) {
                     forceChunkTracking(player);
                  }
               } else {
                  ShahedDroneEntity.forceRestoreFromPersistentData(player, tag);
                  root.remove("fullfud_shahed_remote");
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerLoggedOut(PlayerLoggedOutEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         CompoundTag root = player.getPersistentData();
         if (root.contains("fullfud_fpv_remote", 10)) {
            CompoundTag tag = root.getCompound("fullfud_fpv_remote");
            RemotePlayerProtection.clear(player);
            FpvDroneEntity.forceReleaseFromPersistentData(player.getServer(), player.getUUID(), tag);
         }

         if (root.contains("fullfud_shahed_remote", 10)) {
            CompoundTag tag = root.getCompound("fullfud_shahed_remote");
            RemotePlayerProtection.clear(player);
            ShahedDroneEntity.forceReleaseFromPersistentData(player.getServer(), player.getUUID(), tag);
            releaseShahedOperatorChunk(player, tag);
         }
      }
   }

   public static void keepShahedOperatorAnchored(ServerPlayer player, CompoundTag tag) {
      ServerLevel originLevel = shahedOriginLevel(player, tag);
      if (originLevel != null && hasShahedOrigin(tag)) {
         double x = tag.getDouble("OriginX");
         double y = tag.getDouble("OriginY");
         double z = tag.getDouble("OriginZ");
         ChunkPos chunk = new ChunkPos(BlockPos.containing(x, y, z));
         ChunkLoadManager.ensureChunksLoaded(originLevel, -player.getId(), chunk, 2);
         if (player.serverLevel() == originLevel) {
            player.setNoGravity(true);
            player.setDeltaMovement(Vec3.ZERO);
            if (player.position().distanceToSqr(x, y, z) > 0.01) {
               player.setPos(x, y, z);
            }

            player.fallDistance = 0.0F;
         }
      }
   }

   public static void releaseShahedOperatorChunk(ServerPlayer player, CompoundTag tag) {
      ServerLevel originLevel = shahedOriginLevel(player, tag);
      if (originLevel != null) {
         ChunkLoadManager.releaseChunks(originLevel, -player.getId());
      }
   }

   private static boolean hasShahedOrigin(CompoundTag tag) {
      return tag != null
         && tag.contains("OriginX", 6)
         && tag.contains("OriginY", 6)
         && tag.contains("OriginZ", 6)
         && Double.isFinite(tag.getDouble("OriginX"))
         && Double.isFinite(tag.getDouble("OriginY"))
         && Double.isFinite(tag.getDouble("OriginZ"));
   }

   private static ServerLevel shahedOriginLevel(ServerPlayer player, CompoundTag tag) {
      if (player != null && tag != null && tag.contains("OriginDim", 8)) {
         MinecraftServer server = player.getServer();
         ResourceLocation dimension = ResourceLocation.tryParse(tag.getString("OriginDim"));
         return server != null && dimension != null ? server.getLevel(ResourceKey.create(Registries.DIMENSION, dimension)) : null;
      } else {
         return null;
      }
   }

   public static void forceChunkTracking(ServerPlayer player) {
      if (player != null && player.level() instanceof ServerLevel serverLevel) {
         ServerChunkCache var5 = serverLevel.getChunkSource();

         try {
            if (chunkUpdateMethod == null) {
               chunkUpdateMethod = resolveChunkUpdateMethod(var5.getClass());
            }

            if (chunkUpdateMethod != null) {
               chunkUpdateMethod.invoke(var5, player);
            }
         } catch (Throwable var4) {
         }
      }
   }

   public static void forceChunkRefresh(ServerPlayer player) {
      if (player != null && player.level() instanceof ServerLevel serverLevel) {
         ServerChunkCache var5 = serverLevel.getChunkSource();

         try {
            Object chunkMap = resolveChunkMap(var5);
            if (chunkMap == null) {
               return;
            }

            if (chunkMapUpdatePlayerStatusMethod == null) {
               chunkMapUpdatePlayerStatusMethod = resolveChunkMapUpdatePlayerStatusMethod(chunkMap.getClass());
            }

            if (chunkMapUpdatePlayerStatusMethod != null) {
               chunkMapUpdatePlayerStatusMethod.invoke(chunkMap, player, true);
            }
         } catch (Throwable var4) {
         }
      }
   }

   public static void resetViewpointChunksToPlayer(ServerPlayer player) {
      if (player instanceof InternalLatticeServerPlayer lattice) {
         ChunkPos pos = player.chunkPosition();
         ChunkPosSupplierWrapper viewWrapper = lattice.getViewpointChunkPosSupplierWrapper();
         if (viewWrapper != null) {
            viewWrapper.setLastChunkPos(pos);
            viewWrapper.setLastLastChunkPos(pos);
         }

         ChunkPosSupplierWrapper playerWrapper = lattice.getChunkPosSupplierWrapper();
         if (playerWrapper != null) {
            playerWrapper.setLastChunkPos(pos);
            playerWrapper.setLastLastChunkPos(pos);
         }
      }
   }

   public static void ensureLatticePlayerRegistered(ServerPlayer player) {
      if (player != null && player.level() instanceof InternalLatticeServerLevel latticeLevel) {
         latticeLevel.registerPlayer(player);
         latticeLevel.unbind(player);
      }
   }

   public static void restoreLegacyRemotePlayerState(ServerPlayer player) {
      restoreLegacyRemotePlayerState(player, true);
   }

   public static void clearLegacyRemotePlayerFlags(ServerPlayer player) {
      restoreLegacyRemotePlayerState(player, false);
   }

   private static void restoreLegacyRemotePlayerState(ServerPlayer player, boolean syncToViewers) {
      if (player != null) {
         if (syncToViewers && !player.isInvisible()) {
            player.setInvisible(true);
         }

         player.setInvisible(false);
         player.setSilent(false);
         player.setNoGravity(false);
         player.noPhysics = false;
         player.fallDistance = 0.0F;
      }
   }

   private static Method resolveChunkUpdateMethod(Class<?> chunkSourceClass) {
      for (Method method : chunkSourceClass.getDeclaredMethods()) {
         Class<?>[] params = method.getParameterTypes();
         if (params.length == 1 && params[0] == ServerPlayer.class && method.getReturnType() == void.class) {
            method.setAccessible(true);
            return method;
         }
      }

      return null;
   }

   private static Object resolveChunkMap(ServerChunkCache chunkSource) throws IllegalAccessException {
      if (chunkMapField == null) {
         for (Field field : chunkSource.getClass().getDeclaredFields()) {
            if (ChunkMap.class.isAssignableFrom(field.getType())) {
               field.setAccessible(true);
               chunkMapField = field;
               break;
            }
         }
      }

      return chunkMapField == null ? null : chunkMapField.get(chunkSource);
   }

   private static Method resolveChunkMapUpdatePlayerStatusMethod(Class<?> chunkMapClass) {
      for (Method method : chunkMapClass.getDeclaredMethods()) {
         Class<?>[] params = method.getParameterTypes();
         if (params.length == 2 && params[0] == ServerPlayer.class && params[1] == boolean.class && method.getReturnType() == void.class) {
            method.setAccessible(true);
            return method;
         }
      }

      return null;
   }
}
