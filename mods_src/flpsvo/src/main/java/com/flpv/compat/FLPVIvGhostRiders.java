package com.flpv.compat;

import com.flpv.FLPV;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import mcinterface1201.BuilderEntityLinkedSeat;
import mcinterface1201.WrapperWorld;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.entities.instances.PartSeat;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVIvGhostRiders {
   private static final String LINKED_SEAT = "mcinterface1201.BuilderEntityLinkedSeat";
   private static final List<Entity> PENDING = new ArrayList<>();
   public static int cleared;

   private FLPVIvGhostRiders() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST,
      receiveCanceled = true
   )
   public static void onMount(EntityMountEvent var0) {
      if (var0.isCanceled() && var0.isMounting() && !var0.getLevel().isClientSide()) {
         Entity var1 = var0.getEntityBeingMounted();
         if (var1 != null && "mcinterface1201.BuilderEntityLinkedSeat".equals(var1.getClass().getName())) {
            synchronized (PENDING) {
               PENDING.add(var1);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         List<Entity> var1;
         synchronized (PENDING) {
            var1 = PENDING.isEmpty() ? List.of() : new ArrayList<>(PENDING);
            PENDING.clear();
         }

         for (Entity var3 : var1) {
            try {
               if (var3.getPassengers().isEmpty()) {
                  if (empty((ServerLevel)var3.level(), ((BuilderEntityLinkedSeat)var3).entity)) {
                     cleared++;
                  }

                  var3.discard();
               }
            } catch (Throwable var5) {
               FLPV.LOGGER.debug("IV ghost rider: {}", var5.toString());
            }
         }

         MinecraftServer var9 = var0.getServer();
         if (var9 != null && var9.getTickCount() % 20 == 0) {
            try {
               for (ServerLevel var4 : var9.getAllLevels()) {
                  sweep(var4);
               }
            } catch (Throwable var7) {
               FLPV.LOGGER.debug("IV ghost sweep: {}", var7.toString());
            }
         }
      }
   }

   public static int sweep(ServerLevel var0) {
      int var1 = 0;
      WrapperWorld var2 = WrapperWorld.getWrapperFor(var0);

      for (EntityVehicleF_Physics var4 : var2.getEntitiesOfType(EntityVehicleF_Physics.class)) {
         for (APart var6 : var4.allParts) {
            if (var6 instanceof PartSeat var7 && var7.rider != null && empty(var0, var7)) {
               var1++;
            }
         }
      }

      cleared += var1;
      return var1;
   }

   private static boolean ridesSeat(Entity var0) {
      Entity var1 = var0.getVehicle();
      return var1 != null && "mcinterface1201.BuilderEntityLinkedSeat".equals(var1.getClass().getName()) && !var1.isRemoved();
   }

   private static boolean empty(ServerLevel var0, Object var1) {
      if (var1 instanceof PartSeat var2 && var2.rider != null) {
         UUID var3 = var2.rider.getID();
         Object var4 = var3 == null ? null : var0.getServer().getPlayerList().getPlayer(var3);
         if (var4 == null && var3 != null) {
            var4 = var0.getEntity(var3);
         }

         if (var4 != null && ridesSeat((Entity)var4)) {
            return false;
         } else {
            var2.removeRider();
            return true;
         }
      } else {
         return false;
      }
   }
}
