package com.flpv.inbound.strike;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.entity.StrikeProjectile;
import com.flpv.inbound.util.Terrain;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

public final class VirtualFlights extends SavedData {
   private static final String NAME = "inbound_virtual_flights";
   private final List<StrikeProjectile> flights = new ArrayList<>();
   private final List<CompoundTag> pending = new ArrayList<>();

   public static VirtualFlights get(ServerLevel var0) {
      return (VirtualFlights)var0.getDataStorage().computeIfAbsent(VirtualFlights::load, VirtualFlights::new, "inbound_virtual_flights");
   }

   public static StrikeProjectile park(ServerLevel var0, StrikeProjectile var1) {
      StrikeProjectile var2 = null;

      Object var4;
      try {
         CompoundTag var3 = new CompoundTag();
         boolean var11 = var1.save(var3);
         var2 = var11 ? create(var0, var3) : null;
         if (var2 != null) {
            var1.handOverTargetArea(var2);
            get(var0).add(var2);
         } else {
            Inbound.LOG
               .warn(
                  "Projectile {} {} at {} could not switch to off-world flight ({}), removed",
                  new Object[]{var1.getType().getDescriptionId(), var1.getUUID(), var1.blockPosition(), var11 ? "copy not created" : "save failed"}
               );
         }

         return var2;
      } catch (RuntimeException var9) {
         if (var2 != null) {
            var2.discard();
         }

         Inbound.LOG
            .error(
               "Projectile {} {} at {} failed to switch to off-world flight and was removed",
               new Object[]{var1.getType().getDescriptionId(), var1.getUUID(), var1.blockPosition(), var9}
            );
         var4 = null;
      } finally {
         var1.discard();
      }

      return (StrikeProjectile)var4;
   }

   public static void launch(ServerLevel var0, StrikeProjectile var1) {
      get(var0).add(var1);
   }

   private void add(StrikeProjectile var1) {
      var1.markVirtual();
      this.flights.add(var1);
      this.setDirty();
   }

   public List<StrikeProjectile> flights() {
      return this.flights;
   }

   public int size() {
      return this.flights.size() + this.pending.size();
   }

   public List<UUID> clear(ServerLevel var1, Predicate<StrikeProjectile> var2) {
      this.createPending(var1);
      ArrayList var3 = new ArrayList();
      Iterator var4 = this.flights.iterator();

      while (var4.hasNext()) {
         StrikeProjectile var5 = (StrikeProjectile)var4.next();
         if (var2.test(var5)) {
            var5.discard();
            var4.remove();
            var3.add(var5.getUUID());
         }
      }

      if (!var3.isEmpty()) {
         this.setDirty();
      }

      return var3;
   }

   private void createPending(ServerLevel var1) {
      if (!this.pending.isEmpty()) {
         for (CompoundTag var3 : this.pending) {
            StrikeProjectile var4 = create(var1, var3);
            if (var4 != null) {
               var4.markVirtual();
               this.flights.add(var4);
            }
         }

         this.pending.clear();
      }
   }

   void tick(ServerLevel var1) {
      this.createPending(var1);
      if (!this.flights.isEmpty()) {
         ArrayList var2 = new ArrayList<>(this.flights);
         this.flights.clear();
         Iterator var3 = var2.iterator();

         while (true) {
            StrikeProjectile var4;
            while (true) {
               if (!var3.hasNext()) {
                  this.setDirty();
                  return;
               }

               var4 = (StrikeProjectile)var3.next();
               var4.virtualTick(var1);
               if (!var4.isRemoved()) {
                  if (var4.canMaterialize(var1)) {
                     try {
                        var4.materialize(var1);
                        if (!var1.addFreshEntity(var4)) {
                           Inbound.LOG
                              .warn(
                                 "Projectile {} {} could not return to the world at {}",
                                 new Object[]{var4.getType().getDescriptionId(), var4.getUUID(), var4.blockPosition()}
                              );
                           break;
                        }
                     } catch (RuntimeException var6) {
                        Inbound.LOG
                           .error(
                              "Projectile {} {} failed to return to the world at {} with an exception and was removed",
                              new Object[]{var4.getType().getDescriptionId(), var4.getUUID(), var4.blockPosition(), var6}
                           );
                        break;
                     }
                  } else {
                     this.flights.add(var4);
                  }
               }
            }

            var4.discard();
         }
      }
   }

   public static boolean clearAhead(Vec3 var0, Vec3 var1, double var2, Terrain.ChunkReady var4) {
      Vec3 var5 = var0.add(var1.multiply(1.0, 0.0, 1.0).scale(Math.max(16.0, var2 * 3.0)));
      return Terrain.readyFraction(var0.x, var0.z, var5.x, var5.z, var4) >= 1.0;
   }

   private static StrikeProjectile create(ServerLevel var0, CompoundTag var1) {
      return EntityType.create(var1, var0).filter(var0x -> var0x instanceof StrikeProjectile).map(var0x -> (StrikeProjectile)var0x).orElse(null);
   }

   private static VirtualFlights load(CompoundTag var0) {
      VirtualFlights var1 = new VirtualFlights();

      for (Tag var3 : var0.getList("flights", 10)) {
         var1.pending.add((CompoundTag)var3);
      }

      return var1;
   }

   public CompoundTag save(CompoundTag var1) {
      ListTag var2 = new ListTag();

      for (StrikeProjectile var4 : this.flights) {
         CompoundTag var5 = new CompoundTag();
         if (var4.save(var5)) {
            var2.add(var5);
         }
      }

      var2.addAll(this.pending);
      var1.put("flights", var2);
      return var1;
   }
}
