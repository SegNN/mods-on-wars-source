package com.flpv.convoy;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class ConvoyRuntime {
   private static final Map<UUID, ConvoyRuntime.Active> BY_ID = new LinkedHashMap<>();
   private static ConvoyRuntime.Active[] snapshot = new ConvoyRuntime.Active[0];
   private static final Map<UUID, ConvoySide> VEHICLE_SIDE = new ConcurrentHashMap<>();
   private static final Set<UUID> MEMBERS = ConcurrentHashMap.newKeySet();
   private static volatile boolean spawning;

   private ConvoyRuntime() {
   }

   public static String shortId(UUID var0) {
      return var0.toString().substring(0, 8);
   }

   static boolean spawning() {
      return spawning;
   }

   static void spawning(boolean var0) {
      spawning = var0;
   }

   static ConvoyRuntime.Active[] snapshot() {
      return snapshot;
   }

   static boolean isEmpty() {
      return snapshot.length == 0;
   }

   public static int activeCount() {
      return snapshot.length;
   }

   private static void rebuild() {
      snapshot = BY_ID.values().toArray(new ConvoyRuntime.Active[0]);
   }

   static void add(ConvoyRuntime.Active var0) {
      BY_ID.put(var0.id, var0);

      for (UUID var2 : var0.vehicleIds) {
         VEHICLE_SIDE.put(var2, var0.side);
         MEMBERS.add(var2);
      }

      MEMBERS.addAll(var0.botIds);
      rebuild();
   }

   static void attach(ConvoyRuntime.Active var0) {
      for (UUID var2 : var0.vehicleIds) {
         VEHICLE_SIDE.put(var2, var0.side);
         MEMBERS.add(var2);
      }

      MEMBERS.addAll(var0.botIds);
   }

   static void attachOne(ConvoyRuntime.Active var0, UUID var1, List<UUID> var2) {
      VEHICLE_SIDE.put(var1, var0.side);
      MEMBERS.add(var1);
      MEMBERS.addAll(var2);
   }

   static void detach(ConvoyRuntime.Active var0) {
      for (UUID var2 : var0.vehicleIds) {
         VEHICLE_SIDE.remove(var2);
         MEMBERS.remove(var2);
      }

      var0.botIds.forEach(MEMBERS::remove);
   }

   static void remove(ConvoyRuntime.Active var0) {
      var0.dead = true;
      BY_ID.remove(var0.id);

      for (UUID var2 : var0.vehicleIds) {
         VEHICLE_SIDE.remove(var2);
         MEMBERS.remove(var2);
      }

      var0.botIds.forEach(MEMBERS::remove);
      rebuild();
   }

   static void clear() {
      BY_ID.clear();
      VEHICLE_SIDE.clear();
      MEMBERS.clear();
      rebuild();
   }

   static ConvoyRuntime.Active ofVehicle(UUID var0) {
      for (ConvoyRuntime.Active var4 : snapshot) {
         if (var4.vehicleIds.contains(var0)) {
            return var4;
         }
      }

      return null;
   }

   static boolean rebindVehicle(Entity var0) {
      ConvoyRuntime.Active var1 = ofVehicle(var0.getUUID());
      if (var1 == null) {
         return false;
      } else {
         var1.rebind(var0);
         return true;
      }
   }

   static ConvoyRuntime.Active aliveOf(ConvoySide var0, String var1) {
      for (ConvoyRuntime.Active var5 : snapshot) {
         if (var5.side == var0 && var5.spawnName.equalsIgnoreCase(var1)) {
            return var5;
         }
      }

      return null;
   }

   static int aliveOfSide(ConvoySide var0) {
      int var1 = 0;

      for (ConvoyRuntime.Active var5 : snapshot) {
         if (var5.side == var0) {
            var1++;
         }
      }

      return var1;
   }

   static boolean hasConvoy(UUID var0) {
      return spawning || BY_ID.containsKey(var0);
   }

   static ConvoyRuntime.Active byId(String var0) {
      if (var0 == null) {
         return null;
      } else {
         String var1 = var0.trim().toLowerCase(Locale.ROOT);
         if (var1.length() < 4) {
            return null;
         } else {
            for (ConvoyRuntime.Active var5 : snapshot) {
               if (var5.id.toString().startsWith(var1)) {
                  return var5;
               }
            }

            return null;
         }
      }
   }

   static List<ConvoyRuntime.Active> list() {
      return new ArrayList<>(List.of(snapshot));
   }

   public static ConvoySide sideOfVehicle(Entity var0) {
      return var0 != null && !VEHICLE_SIDE.isEmpty() ? VEHICLE_SIDE.get(var0.getUUID()) : null;
   }

   public static boolean knows(UUID var0) {
      return var0 != null && MEMBERS.contains(var0);
   }

   static final class Active {
      final UUID id;
      final ConvoySide side;
      final String className;
      final String spawnName;
      final ResourceKey<Level> dim;
      final long bornTick;
      final long bornMs;
      final List<Entity> vehicles;
      final List<UUID> vehicleIds = new ArrayList<>();
      final List<UUID> botIds;
      List<Vec3> route;
      boolean virtual;
      ConvoyVirtual.State virt;
      ConvoyLinks.Drive drive;
      boolean stalled;
      long stalledTick;
      boolean near = true;
      int idleSeconds;
      int deadBotSeconds;
      boolean dead;
      int vehiclesAlive;
      int botsAlive;
      final Set<UUID> destroyedHandled = new HashSet<>();
      Entity crateCarrier;
      List<ItemStack> crateGoods;
      boolean crateOut;
      int crateOrder;
      boolean waiting;
      boolean guarding;
      long guardTick;
      int crateGoneSeconds;
      Vec3 crateLast;
      String crateNote = "";
      int errors;

      Active(
         UUID var1,
         ConvoySide var2,
         String var3,
         String var4,
         ResourceKey<Level> var5,
         long var6,
         long var8,
         List<Entity> var10,
         List<UUID> var11,
         List<Vec3> var12
      ) {
         this.id = var1;
         this.side = var2;
         this.className = var3;
         this.spawnName = var4;
         this.dim = var5;
         this.bornTick = var6;
         this.bornMs = var8;
         this.vehicles = var10;

         for (Entity var14 : var10) {
            this.vehicleIds.add(var14.getUUID());
         }

         this.botIds = var11;
         this.route = var12;
         this.vehiclesAlive = var10.size();
         this.botsAlive = var11.size();
      }

      String shortId() {
         return ConvoyRuntime.shortId(this.id);
      }

      int vehicleTotal() {
         return this.virt != null ? this.virt.slots.size() : this.vehicles.size();
      }

      boolean crateAwaitsVehicle() {
         return this.virt != null && !this.virtual && this.crateGoods != null && !this.crateOut && this.virt.crateSlot >= this.virt.joined;
      }

      int botTotal() {
         if (this.virtual && this.virt != null) {
            int var1 = 0;

            for (ConvoyVirtual.Slot var3 : this.virt.slots) {
               var1 += var3.botHp.length;
            }

            return var1;
         } else {
            return this.botIds.size();
         }
      }

      Vec3 headPosition() {
         if (this.virtual && this.virt != null) {
            double[] var4 = this.virt.head();
            return new Vec3(var4[0], var4[1], var4[2]);
         } else {
            for (Entity var2 : this.vehicles) {
               if (!var2.isRemoved()) {
                  return var2.position();
               }
            }

            for (Entity var5 : this.vehicles) {
               if (!ConvoyScheduler.isGone(var5)) {
                  return var5.position();
               }
            }

            return null;
         }
      }

      boolean rebind(Entity var1) {
         boolean var2 = false;

         for (int var3 = 0; var3 < this.vehicleIds.size(); var3++) {
            if (this.vehicleIds.get(var3).equals(var1.getUUID())) {
               Entity var4 = this.vehicles.get(var3);
               if (var4 != var1) {
                  this.vehicles.set(var3, var1);
                  if (this.drive != null) {
                     this.drive.rebind(var1.getUUID(), var1);
                  }

                  if (this.crateCarrier == var4) {
                     this.crateCarrier = var1;
                  }

                  var2 = true;
               }
            }
         }

         return var2;
      }

      void refresh(ServerLevel var1) {
         for (int var2 = 0; var2 < this.vehicleIds.size(); var2++) {
            Entity var3 = var1.getEntity(this.vehicleIds.get(var2));
            if (var3 != null && !var3.isRemoved() && var3 != this.vehicles.get(var2)) {
               this.rebind(var3);
            }
         }
      }
   }
}
