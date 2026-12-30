package com.flpv.vehicledmg;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import mcinterface1201.BuilderEntityExisting;
import mcinterface1201.InterfaceInterface;
import mcinterface1201.WrapperWorld;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.mcinterface.AWrapperWorld;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public final class VehicleState {
   public static final String ROOT = "flpv_vd";
   private static final Map<EntityVehicleF_Physics, VehicleState> CACHE = Collections.synchronizedMap(new WeakHashMap<>());
   public final EntityVehicleF_Physics vehicle;
   private CompoundTag tag;
   public int syncSignature = Integer.MIN_VALUE;
   public long lastSyncTick = -1000L;
   public long lastHitTick = -1000L;
   public String lastHitSummary = "";
   public volatile double cachedPower = 1.0;
   public long blastTick = -1L;
   public double blastApplied;
   private WeakReference<Entity> builderRef;
   private long nextLookupNanos;
   private static volatile long lookups;

   private VehicleState(EntityVehicleF_Physics var1) {
      this.vehicle = var1;
      this.tag = new CompoundTag();
      this.bind();
   }

   public static VehicleState of(EntityVehicleF_Physics var0) {
      VehicleState var1 = CACHE.get(var0);
      if (var1 == null) {
         var1 = new VehicleState(var0);
         CACHE.put(var0, var1);
      } else if (var1.tag == null) {
         var1.bind();
      }

      return var1;
   }

   public static void forget(EntityVehicleF_Physics var0) {
      CACHE.remove(var0);
   }

   private void bind() {
      Entity var1 = this.builder();
      if (var1 != null) {
         CompoundTag var2 = var1.getPersistentData();
         if (!var2.contains("flpv_vd", 10)) {
            var2.put("flpv_vd", this.tag);
         } else {
            this.tag = var2.getCompound("flpv_vd");
         }
      }
   }

   public void rebind() {
      Entity var1 = this.builder();
      if (var1 != null) {
         CompoundTag var2 = var1.getPersistentData();
         CompoundTag var3 = var2.contains("flpv_vd", 10) ? var2.getCompound("flpv_vd") : null;
         if (var3 == null) {
            var2.put("flpv_vd", this.tag);
         } else if (var3 != this.tag) {
            for (String var5 : this.tag.getAllKeys()) {
               if (!var3.contains(var5)) {
                  var3.put(var5, this.tag.get(var5).copy());
               }
            }

            this.tag = var3;
         }
      }
   }

   public Entity builder() {
      Entity var1 = this.builderRef != null ? this.builderRef.get() : null;
      if (var1 != null && !var1.isRemoved()) {
         return var1;
      } else {
         long var2 = System.nanoTime();
         if (var2 < this.nextLookupNanos) {
            return null;
         } else {
            Entity var4 = this.lookupBuilder();
            this.builderRef = var4 != null ? new WeakReference<>(var4) : null;
            if (var4 == null) {
               this.nextLookupNanos = var2 + 1000000000L;
            }

            return var4;
         }
      }
   }

   public static long builderLookups() {
      return lookups;
   }

   private Entity lookupBuilder() {
      lookups++;

      try {
         AWrapperWorld var1 = this.vehicle.world;
         if (!(var1 instanceof WrapperWorld)) {
            return null;
         }

         Level var2 = InterfaceInterface.toExternal((WrapperWorld)var1);
         if (var2 == null) {
            return null;
         }

         AABB var3 = new AABB(
            this.vehicle.position.x - 8.0,
            this.vehicle.position.y - 8.0,
            this.vehicle.position.z - 8.0,
            this.vehicle.position.x + 8.0,
            this.vehicle.position.y + 8.0,
            this.vehicle.position.z + 8.0
         );

         for (BuilderEntityExisting var5 : var2.getEntitiesOfClass(BuilderEntityExisting.class, var3)) {
            if (InterfaceInterface.toInternal(var5) == this.vehicle) {
               return var5;
            }
         }
      } catch (Throwable var6) {
      }

      return null;
   }

   public void setBuilder(Entity var1) {
      this.nextLookupNanos = 0L;
      this.builderRef = var1 != null ? new WeakReference<>(var1) : null;
      this.rebind();
   }

   public boolean isDestroyed() {
      return this.tag.getBoolean("dead");
   }

   public long destroyedAt() {
      return this.tag.getLong("deadAt");
   }

   public void setDestroyed(long var1) {
      this.tag.putBoolean("dead", true);
      this.tag.putLong("deadAt", var1);
   }

   public void setDestroyedAt(long var1) {
      this.tag.putLong("deadAt", var1);
   }

   public boolean explosionDone() {
      return this.tag.getBoolean("boom");
   }

   public void setExplosionDone() {
      this.tag.putBoolean("boom", true);
   }

   public float group(String var1) {
      return this.tag.getFloat("g" + var1);
   }

   public void addGroup(String var1, double var2) {
      if (var2 > 0.0) {
         this.tag.putFloat("g" + var1, (float)(this.group(var1) + var2));
      }
   }

   public float tire(String var1) {
      return this.tag.getFloat("t" + var1);
   }

   public void setTire(String var1, double var2) {
      this.tag.putFloat("t" + var1, (float)var2);
   }

   public float mount(String var1) {
      return this.tag.getFloat("m" + var1);
   }

   public void setMount(String var1, double var2) {
      this.tag.putFloat("m" + var1, (float)var2);
   }

   public float weapon(String var1) {
      return this.tag.getFloat("w" + var1);
   }

   public void setWeapon(String var1, double var2) {
      this.tag.putFloat("w" + var1, (float)var2);
   }

   public boolean weaponDisabled(String var1) {
      return this.tag.getBoolean("x" + var1);
   }

   public void setWeaponDisabled(String var1, boolean var2) {
      if (var2) {
         this.tag.putBoolean("x" + var1, true);
      } else {
         this.tag.remove("x" + var1);
      }
   }

   public boolean anyWeaponDisabled() {
      for (String var2 : this.tag.getAllKeys()) {
         if (var2.startsWith("x")) {
            return true;
         }
      }

      return false;
   }

   public int stageId() {
      return this.tag.getInt("stage");
   }

   public void setStageId(int var1) {
      this.tag.putInt("stage", var1);
   }

   public void clearComponents() {
      for (String var2 : new ArrayList<>(this.tag.getAllKeys())) {
         if (var2.length() > 0 && "gtmwx".indexOf(var2.charAt(0)) >= 0) {
            this.tag.remove(var2);
         }
      }
   }

   public CompoundTag raw() {
      return this.tag;
   }

   public static String slotKey(APart var0) {
      if (var0 == null) {
         return "v";
      } else {
         String var1 = Integer.toString(var0.placementSlot);
         return var0.partOn != null ? slotKey(var0.partOn) + "_" + var1 : var1;
      }
   }

   public static String ownerKey(APart var0) {
      return var0 == null ? "v" : "p" + slotKey(var0);
   }
}
