package com.flpv.vehicledmg;

import com.flpv.FLPV;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVUnitPerks;
import com.flpv.hangar.FLPVHangarIv;
import com.flpv.network.FLPVNetwork;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVStats;
import com.flpv.server.FLPVTeams;
import com.flpv.vehicledmg.model.ClassProfile;
import com.flpv.vehicledmg.model.ExplosionSpec;
import com.flpv.vehicledmg.model.HealthStage;
import com.flpv.vehicledmg.model.WreckTimer;
import com.flpv.vehicledmg.net.VehicleStateS2CPacket;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import mcinterface1201.WrapperWorld;
import minecrafttransportsimulator.baseclasses.Damage;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.entities.instances.PartEngine;
import minecrafttransportsimulator.entities.instances.PartGun;
import minecrafttransportsimulator.jsondefs.JSONPart;
import minecrafttransportsimulator.mcinterface.IWrapperEntity;
import minecrafttransportsimulator.systems.LanguageSystem;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.PacketDistributor;

public final class VehicleLifecycle {
   private static final ThreadLocal<ArrayDeque<VehicleLifecycle.WreckBlast>> BLAST = ThreadLocal.withInitial(ArrayDeque::new);
   private static final VehicleLifecycle.WreckBlast NO_CONTEXT = new VehicleLifecycle.WreckBlast(null, new ExplosionSpec());
   private static int passCounter;

   private VehicleLifecycle() {
   }

   public static VehicleLifecycle.WreckBlast currentWreckBlast() {
      VehicleLifecycle.WreckBlast var0 = BLAST.get().peek();
      return var0 == NO_CONTEXT ? null : var0;
   }

   public static boolean inVehicleBlast() {
      return !BLAST.get().isEmpty();
   }

   static void pushBlast(VehicleLifecycle.WreckBlast var0) {
      BLAST.get().push(var0 == null ? NO_CONTEXT : var0);
   }

   static void popBlast() {
      ArrayDeque var0 = BLAST.get();
      if (!var0.isEmpty()) {
         var0.pop();
      }
   }

   public static double healthLeft(EntityVehicleF_Physics var0) {
      double var1 = VehicleProfiles.maxHealth(var0);
      return var1 <= 0.0 ? 1.0 : Math.max(0.0, Math.min(1.0, 1.0 - var0.damageVar.currentValue / var1));
   }

   public static boolean reachedZero(EntityVehicleF_Physics var0) {
      double var1 = VehicleProfiles.maxHealth(var0);
      return var1 > 0.0 && var0.damageVar.currentValue >= var1 - 1.0E-6;
   }

   public static HealthStage stageOf(EntityVehicleF_Physics var0) {
      ClassProfile var1 = VehicleProfiles.profile(var0);
      return var1.stage.stage(healthLeft(var0), VehicleState.of(var0).isDestroyed());
   }

   public static long now() {
      return System.currentTimeMillis();
   }

   public static void afterDamage(EntityVehicleF_Physics var0, Entity var1) {
      if (var0 != null && var0.isValid) {
         VehicleState var2 = VehicleState.of(var0);
         var2.lastHitTick = VehicleDamageService.tick(var0);
         if (!var2.isDestroyed() && reachedZero(var0)) {
            destroy(var0, var1, "здоровье 0");
         } else {
            sendState(var0, var2, false);
         }
      }
   }

   public static boolean destroy(EntityVehicleF_Physics var0, Entity var1, String var2) {
      VehicleState var3 = VehicleState.of(var0);
      synchronized (var3) {
         if (var3.isDestroyed()) {
            return false;
         }

         var3.setDestroyed(now());
      }

      ClassProfile var4 = VehicleProfiles.profile(var0);
      double var5 = VehicleProfiles.maxHealth(var0);

      try (VehicleDamageGuard.Scope var7 = VehicleDamageGuard.enter()) {
         if (var5 > 0.0 && var0.damageVar.currentValue < var5) {
            var0.damageVar.setTo(var5, true);
         }

         var0.outOfHealth = true;
         stopControls(var0);
      } catch (Throwable var13) {
         FLPV.LOGGER.warn("[VehicleDamage] stopping the vehicle failed", var13);
      }

      ejectRiders(var0, var4.explosion);
      Entity var15 = var3.builder();
      if (var4.explosion.enabled && !var3.explosionDone() && var15 != null && var15.level() instanceof ServerLevel var8) {
         var3.setExplosionDone();
         explode(var8, var0, var4.explosion);
      } else {
         var3.setExplosionDone();
      }

      var3.setStageId(HealthStage.DESTROYED.id());
      credit(var1, var0);
      sendState(var0, var3, true);
      HitReport var16 = new HitReport();
      var16.source = "WRECK";
      var16.vehicle = VehicleProfiles.modelId(var0);
      var16.vehicleClass = VehicleProfiles.classOf(var0).name();
      var16.result = HitReport.Result.IGNORED;
      var16.healthLeftPercent = 0.0;
      var16.stage = HealthStage.DESTROYED.name();
      var16.x = var0.position.x;
      var16.y = var0.position.y;
      var16.z = var0.position.z;
      var16.lines
         .add(
            "уничтожена: "
               + var2
               + "; взрыв мощностью "
               + String.format(Locale.ROOT, "%.1f", var4.explosion.power)
               + (var4.explosion.enabled ? "" : " (отключён)")
               + "; остов удалится через "
               + VehicleDamageSettings.get().wreck.lifetimeSeconds / 60.0
               + " мин"
         );
      VehicleDiagnostics.emit(var16, var15 != null && var15.level() instanceof ServerLevel var17 ? var17 : null);
      return true;
   }

   private static void stopControls(EntityVehicleF_Physics var0) {
      try {
         var0.throttleVar.setTo(0.0, true);
         var0.parkingBrakeVar.setTo(1.0, true);

         for (PartEngine var2 : new ArrayList<>(var0.engines)) {
            var2.magnetoVar.setTo(0.0, true);
            var2.electricStarterVar.setTo(0.0, true);
         }
      } catch (Throwable var3) {
         FLPV.LOGGER.debug("[VehicleDamage] stopControls: {}", var3.toString());
      }
   }

   private static void ejectRiders(EntityVehicleF_Physics var0, ExplosionSpec var1) {
      ArrayList<IWrapperEntity> var2 = new ArrayList<>();

      try {
         if (var0.rider != null) {
            var2.add(var0.rider);
            var0.removeRider();
         }

         for (APart var4 : new ArrayList<>(var0.allParts)) {
            if (var4 != null && var4.rider != null) {
               var2.add(var4.rider);
               var4.removeRider();
            }
         }
      } catch (Throwable var7) {
         FLPV.LOGGER.debug("[VehicleDamage] ejecting riders: {}", var7.toString());
      }

      for (IWrapperEntity var9 : var2) {
         try {
            var9.setVelocity(new Point3D((Math.random() - 0.5) * 0.8, 0.45 + Math.random() * 0.4, (Math.random() - 0.5) * 0.8));
            if (var1.riderDamage > 0.0) {
               var9.attack(new Damage(var1.riderDamage, null, var0, null, LanguageSystem.DEATH_BULLET_NULL).ignoreArmor().ignoreCooldown());
            }
         } catch (Throwable var6) {
         }
      }
   }

   private static void explode(ServerLevel var0, EntityVehicleF_Physics var1, ExplosionSpec var2) {
      try {
         VehicleBlast.perform(
            var0, var1.position.x, var1.position.y + 1.0, var1.position.z, (float)var2.power, var2.fire, new VehicleLifecycle.WreckBlast(var1, var2), false
         );
      } catch (Throwable var4) {
         FLPV.LOGGER.warn("[VehicleDamage] wreck explosion failed", var4);
      }
   }

   private static void credit(Entity var0, EntityVehicleF_Physics var1) {
      if (var0 instanceof ServerPlayer var2) {
         try {
            FLPVTeam var3 = FLPVTeams.teamOf(var2);
            FLPVTeam var4 = FLPVServerEvents.VEHICLE_TEAMS.get(var1.uniqueUUID);
            if (var4 == null || !var4.isPlayable() || var4 == var3) {
               return;
            }

            FLPVStats.recordVehicleKill(var2.getUUID(), var2.getGameProfile().getName(), var3);
            int var5 = FLPVLevels.getXpVehicleDestroy();
            FLPVLevels.addLevel(var0.getUUID(), var5, "Уничтожение Техники");
            FLPVUnitPerks.onVehicleDestroyed(var2, var1);
         } catch (Throwable var6) {
            FLPV.LOGGER.debug("[VehicleDamage] kill credit failed: {}", var6.toString());
         }
      }
   }

   public static void removeWreck(EntityVehicleF_Physics var0) {
      VehicleState var1 = VehicleState.of(var0);
      Entity var2 = var1.builder();

      try {
         var0.remove();
      } catch (Throwable var6) {
         FLPV.LOGGER.warn("[VehicleDamage] removing a wreck failed", var6);
      }

      try {
         var0.world.removeEntity(var0);
      } catch (Throwable var5) {
      }

      if (var2 != null && !var2.isRemoved()) {
         try {
            var2.discard();
         } catch (Throwable var4) {
         }
      }

      VehicleState.forget(var0);
   }

   public static void tick(MinecraftServer var0) {
      if (var0 != null && VehicleDamageSettings.enabled()) {
         long var1 = var0.getTickCount();
         if (var1 % 10L == 0L) {
            passCounter++;
            if (var1 % 20L == 0L) {
               VehicleDamageGuard.prune(var1);
            }

            long var3 = now();

            for (ServerLevel var6 : var0.getAllLevels()) {
               WrapperWorld var7;
               try {
                  var7 = WrapperWorld.getWrapperFor(var6);
               } catch (Throwable var14) {
                  continue;
               }

               if (var7 != null) {
                  ArrayList<EntityVehicleF_Physics> var8;
                  try {
                     var8 = new ArrayList<>(var7.getEntitiesOfType(EntityVehicleF_Physics.class));
                  } catch (Throwable var13) {
                     continue;
                  }

                  for (EntityVehicleF_Physics var10 : var8) {
                     if (var10 != null && var10.isValid && var10.definition != null) {
                        try {
                           processVehicle(var10, var3);
                        } catch (Throwable var12) {
                           FLPV.LOGGER.warn("[VehicleDamage] tick failed for a vehicle", var12);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static void processVehicle(EntityVehicleF_Physics var0, long var1) {
      VehicleState var3 = VehicleState.of(var0);
      var3.rebind();
      double var4 = VehicleProfiles.maxHealth(var0);
      if (!(var4 <= 0.0)) {
         boolean var6 = var3.isDestroyed();
         if (!var6 && reachedZero(var0)) {
            if (var0.ticksExisted < 200L) {
               var3.setDestroyed(var1);
               var3.setExplosionDone();
               stopControls(var0);
               var6 = true;
            } else {
               destroy(var0, null, "здоровье 0 (прямая запись урона)");
               var6 = true;
            }
         }

         if (var6) {
            long var7 = VehicleDamageSettings.get().wreckLifetimeMs();
            long var9 = WreckTimer.sanitize(var3.destroyedAt(), var1);
            if (var9 != var3.destroyedAt()) {
               var3.setDestroyedAt(var9);
            }

            if (WreckTimer.expired(var9, var1, var7)) {
               removeWreck(var0);
               return;
            }

            if (var0.damageVar.currentValue < var4) {
               var0.damageVar.setTo(var4, true);
            }

            var0.outOfHealth = true;

            try {
               for (PartEngine var12 : var0.engines) {
                  if (var12.magnetoVar.isActive) {
                     var12.magnetoVar.setTo(0.0, true);
                  }
               }
            } catch (Throwable var13) {
            }
         } else if (var3.anyWeaponDisabled() && passCounter % 4 == 0) {
            for (APart var8 : var0.allParts) {
               if (var8 instanceof PartGun && var3.weaponDisabled(VehicleState.slotKey(var8))) {
                  ComponentEffects.disableGun((PartGun)var8);
               }
            }
         }

         sendState(var0, var3, false);
      }
   }

   public static VehicleStateS2CPacket buildState(EntityVehicleF_Physics var0, VehicleState var1, long var2) {
      Entity var4 = var1.builder();
      if (var4 == null) {
         return null;
      } else {
         ClassProfile var5 = VehicleProfiles.profile(var0);
         boolean var6 = var1.isDestroyed();
         double var7 = healthLeft(var0);
         HealthStage var9 = var5.stage.stage(var7, var6);
         int var10 = (int)Math.round(var5.stage.smokeIntensity(var7, var6) * 100.0);
         int var11 = (int)Math.round(var5.stage.fireIntensity(var7, var6) * 100.0);
         int var12 = (int)Math.round(var5.stage.darkening(var7, var6) * 100.0);
         boolean var13 = false;
         double var14 = 1.0;
         short var16 = 0;
         short var17 = 150;
         short var18 = 100;
         boolean var19 = false;

         try {
            for (PartEngine var21 : var0.engines) {
               double var22 = ((JSONPart)var21.definition).general.health;
               if (var22 > 0.0 && var21.damageVar.currentValue >= var22 - 1.0E-6) {
                  var13 = true;
               }

               var14 = Math.min(var14, ComponentEffects.powerFactor(var0, var21));
               if (!var19 && var21.localOffset != null) {
                  var16 = (short)Math.round(var21.localOffset.x * 100.0);
                  var17 = (short)Math.round((var21.localOffset.y + 0.4) * 100.0);
                  var18 = (short)Math.round(var21.localOffset.z * 100.0);
                  var19 = true;
               }
            }
         } catch (Throwable var24) {
         }

         int var25 = (var6 ? 1 : 0) | (var13 ? 2 : 0) | (var1.anyWeaponDisabled() ? 4 : 0);
         int var26 = var6 ? (int)Math.max(0L, (var2 - var1.destroyedAt()) / 1000L) : -1;
         return new VehicleStateS2CPacket(
            var4.getId(),
            (byte)var9.id(),
            (short)Math.round(var7 * 1000.0),
            (byte)var10,
            (byte)var11,
            (byte)var12,
            (byte)var25,
            var26,
            (byte)Math.round(var14 * 100.0),
            var16,
            var17,
            var18
         );
      }
   }

   private static int signature(VehicleStateS2CPacket var0) {
      return Objects.hash(
         Integer.valueOf(var0.stage()),
         var0.smoke() / 4,
         var0.fire() / 4,
         var0.darken() / 8,
         Integer.valueOf(var0.flags()),
         var0.power() / 5,
         var0.healthPermille() / 25
      );
   }

   public static void sendState(EntityVehicleF_Physics var0, VehicleState var1, boolean var2) {
      VehicleStateS2CPacket var3 = buildState(var0, var1, now());
      if (var3 != null) {
         var1.cachedPower = var3.power() / 100.0;
         int var4 = signature(var3);
         if (var2 || var4 != var1.syncSignature) {
            boolean var5 = var3.stage() == 0 && var3.flags() == 0 && var3.power() >= 100 && var3.smoke() == 0 && var3.fire() == 0 && var3.darken() == 0;
            boolean var6 = var1.syncSignature == Integer.MIN_VALUE;
            var1.syncSignature = var4;
            if (var2 || !var6 || !var5) {
               Entity var7 = var1.builder();
               if (var7 != null && !var7.level().isClientSide) {
                  try {
                     FLPVNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> var7), var3);
                  } catch (Throwable var9) {
                     FLPV.LOGGER.debug("[VehicleDamage] cannot send the state: {}", var9.toString());
                  }
               }
            }
         }
      }
   }

   public static void sendTo(ServerPlayer var0, Entity var1) {
      if (VehicleDamageSettings.enabled()) {
         EntityVehicleF_Physics var2 = FLPVHangarIv.vehicleOf(var1);
         if (var2 != null && var2.isValid) {
            VehicleState var3 = VehicleState.of(var2);
            var3.rebind();
            VehicleStateS2CPacket var4 = buildState(var2, var3, now());
            if (var4 != null && (var4.stage() != 0 || var4.power() < 100 || var4.flags() != 0)) {
               try {
                  FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), var4);
               } catch (Throwable var6) {
               }
            }
         }
      }
   }

   public static String describe(EntityVehicleF_Physics var0) {
      VehicleState var1 = VehicleState.of(var0);
      ClassProfile var2 = VehicleProfiles.profile(var0);
      double var3 = healthLeft(var0);
      StringBuilder var5 = new StringBuilder();
      var5.append(VehicleProfiles.modelId(var0))
         .append(" [")
         .append(VehicleProfiles.classOf(var0).name())
         .append("] здоровье ")
         .append(
            String.format(
               Locale.ROOT, "%.0f/%.0f (%.0f%%)", VehicleProfiles.maxHealth(var0) - var0.damageVar.currentValue, VehicleProfiles.maxHealth(var0), var3 * 100.0
            )
         )
         .append(", стадия ")
         .append(var2.stage.stage(var3, var1.isDestroyed()).russian());
      if (var1.isDestroyed()) {
         long var6 = WreckTimer.remainingMs(var1.destroyedAt(), now(), VehicleDamageSettings.get().wreckLifetimeMs());
         var5.append(", остов, удаление через ").append(WreckTimer.format(var6));
      }

      return var5.toString();
   }

   public static UUID uuidOf(EntityVehicleF_Physics var0) {
      return var0.uniqueUUID;
   }

   public static final class WreckBlast {
      public final EntityVehicleF_Physics vehicle;
      public final ExplosionSpec spec;

      WreckBlast(EntityVehicleF_Physics var1, ExplosionSpec var2) {
         this.vehicle = var1;
         this.spec = var2;
      }
   }
}
