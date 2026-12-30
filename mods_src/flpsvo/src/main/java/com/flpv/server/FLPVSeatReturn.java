package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.server.combat.FLPVFriendlyFire;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVSeatReturn {
   private static final String KEY = "IvfVehicleReturn";
   private static final long AWAY_MS = 180000L;
   private static final double NEAR = 45.0;
   private static final Map<UUID, CompoundTag> HELD = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> LEFT = new ConcurrentHashMap<>();
   private static Method ivfLogin;
   private static boolean noIvf;

   private FLPVSeatReturn() {
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         HELD.remove(var1.getUUID());
         CompoundTag var3 = var1.getPersistentData();
         if (var3.contains("IvfVehicleReturn", 10) && !FLPVAuthStorage.isAuthenticated(var1.getUUID())) {
            HELD.put(var1.getUUID(), var3.getCompound("IvfVehicleReturn").copy());
            var3.remove("IvfVehicleReturn");
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onLogout(PlayerLoggedOutEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         CompoundTag var5 = HELD.remove(var1.getUUID());
         if (var5 != null) {
            var1.getPersistentData().put("IvfVehicleReturn", var5);
         } else if (!var1.getPersistentData().contains("IvfVehicleReturn", 10)) {
            LEFT.remove(var1.getUUID());
         } else {
            long var3 = System.currentTimeMillis();
            if (LEFT.size() > 400) {
               LEFT.values().removeIf(var2 -> var3 - var2 > 180000L);
            }

            LEFT.put(var1.getUUID(), var3);
         }
      }
   }

   static void giveBack(ServerPlayer var0) {
      CompoundTag var1 = HELD.remove(var0.getUUID());
      Long var2 = LEFT.remove(var0.getUUID());
      if (var1 != null && !var0.isPassenger()) {
         Method var3 = ivfLogin();
         if (var3 != null && var1.hasUUID("Vehicle")) {
            ServerLevel var4 = var0.serverLevel();
            double var5 = var0.getX();
            double var7 = var0.getY();
            double var9 = var0.getZ();
            Entity var11 = var4.getEntity(var1.getUUID("Vehicle"));
            boolean var12 = var11 != null && !var11.isRemoved() && var11.distanceToSqr(var1.getDouble("X"), var1.getDouble("Y"), var1.getDouble("Z")) > 2025.0;
            if (var12) {
               if (var2 == null || System.currentTimeMillis() - var2 > 180000L || !ownPeople(var11, var0)) {
                  return;
               }

               var1.putDouble("X", var11.getX());
               var1.putDouble("Y", var11.getY());
               var1.putDouble("Z", var11.getZ());
               var0.teleportTo(var4, var11.getX(), var11.getY() + 1.0, var11.getZ(), var0.getYRot(), var0.getXRot());
            }

            try {
               var0.getPersistentData().put("IvfVehicleReturn", var1);
               var3.invoke(null, new PlayerLoggedInEvent(var0));
            } catch (RuntimeException | LinkageError | ReflectiveOperationException var14) {
               var0.getPersistentData().remove("IvfVehicleReturn");
               FLPV.LOGGER.warn("[SeatReturn] the seat of {} is not given back: {}", var0.getGameProfile().getName(), var14.toString());
            }

            if (var12 && var0.getVehicle() != var11) {
               var0.getPersistentData().remove("IvfVehicleReturn");
               var0.teleportTo(var4, var5, var7, var9, var0.getYRot(), var0.getXRot());
            }

            if (var0.isPassenger()) {
               FLPV.LOGGER.info("[SeatReturn] {} is back in his seat{}", var0.getGameProfile().getName(), var12 ? ", the vehicle had driven on" : "");
            }
         }
      }
   }

   private static boolean ownPeople(Entity var0, ServerPlayer var1) {
      for (Entity var3 : var0.getPassengers()) {
         if (var3 instanceof ServerPlayer var4 && var4 != var1 && var4.isAlive() && FLPVFriendlyFire.sameFaction(var1, var4)) {
            return true;
         }
      }

      return false;
   }

   private static Method ivfLogin() {
      if (ivfLogin == null && !noIvf) {
         try {
            ivfLogin = Class.forName("ivf.forge.vehicle.VehicleReconnect").getMethod("login", PlayerLoggedInEvent.class);
         } catch (LinkageError | ReflectiveOperationException var1) {
            noIvf = true;
         }
      }

      return ivfLogin;
   }
}
