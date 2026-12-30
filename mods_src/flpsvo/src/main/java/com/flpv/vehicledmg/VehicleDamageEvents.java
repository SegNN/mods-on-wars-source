package com.flpv.vehicledmg;

import com.flpv.FLPV;
import com.flpv.hangar.FLPVHangarIv;
import com.flpv.inbound.registry.ModTags;
import com.flpv.inbound.warhead.Warheads;
import com.flpv.server.combat.FLPVVehicleTeamFire;
import com.flpv.vehicledmg.model.AmmoClass;
import com.flpv.vehicledmg.model.BlockPolicy;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.UUID;
import mcinterface1201.WrapperEntity;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class VehicleDamageEvents {
   private static Boolean ivLoaded;
   private static Field radiusField;
   private static boolean radiusFieldResolved;

   private VehicleDamageEvents() {
   }

   private static boolean ivLoaded() {
      if (ivLoaded == null) {
         try {
            ivLoaded = ModList.get().isLoaded("mts");
         } catch (Throwable var1) {
            ivLoaded = false;
         }
      }

      return ivLoaded;
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onDetonateFirst(Detonate var0) {
      if (!var0.getAffectedBlocks().isEmpty() && VehicleBlastPolicy.ivLoaded() && VehicleDamageSettings.enabled()) {
         VehicleLifecycle.WreckBlast var1 = VehicleLifecycle.currentWreckBlast();
         if (VehicleLifecycle.inVehicleBlast()) {
            boolean var10002 = var1 != null && var1.spec.breakBlocks;
            if (BlockPolicy.stripBlocks(VehicleDamageSettings.get().blocks, true, var10002, false)) {
               var0.getAffectedBlocks().clear();
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onDetonateNearVehicle(Detonate var0) {
      try {
         if (var0.getAffectedBlocks().isEmpty()
            || !(var0.getLevel() instanceof ServerLevel var1 && VehicleBlastPolicy.ivLoaded() && VehicleDamageSettings.enabled())) {
            return;
         }

         if (VehicleDamageSettings.get().blocks.vehicleBlastsBreakBlocks) {
            return;
         }

         Vec3 var4 = var0.getExplosion().getPosition();
         if (BlockPolicy.stripBlocks(
            VehicleDamageSettings.get().blocks, false, false, VehicleBlastPolicy.isNearVehicle(var1, var4.x, var4.y, var4.z)
         )) {
            if (Warheads.chargeOf(var0.getExplosion()) > 0.0) {
               var0.getAffectedBlocks().removeIf(var1x -> !var1.getBlockState(var1x).is(ModTags.SHATTERS));
            } else {
               var0.getAffectedBlocks().clear();
            }
         }
      } catch (Throwable var3) {
         FLPV.LOGGER.warn("[VehicleDamage] block rule for an explosion failed", var3);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onDetonate(Detonate var0) {
      try {
         if (!ivLoaded() || !VehicleDamageSettings.enabled() || var0.getLevel().isClientSide) {
            return;
         }

         ArrayList<EntityVehicleF_Physics> var1 = null;
         Iterator var2 = var0.getAffectedEntities().iterator();

         while (var2.hasNext()) {
            EntityVehicleF_Physics var3 = FLPVHangarIv.vehicleOf((Entity)var2.next());
            if (var3 != null) {
               var2.remove();
               if (var1 == null) {
                  var1 = new ArrayList();
               }

               var1.add(var3);
            }
         }

         if (var1 == null) {
            return;
         }

         clearIvLastExplosion();
         Explosion var18 = var0.getExplosion();
         Entity var4 = var18.getDirectSourceEntity();
         if (VehicleDamageSettings.get().tuning.scriptedBlastsBypassModel && var4 != null && var4.getClass().getName().startsWith("com.flpv.explosives.")) {
            return;
         }

         Vec3 var5 = var18.getPosition();
         Point3D var6 = new Point3D(var5.x, var5.y, var5.z);
         double var7 = radiusOf(var18);
         double var9 = damageOf(var18);
         Object var11 = var18.getIndirectSourceEntity();
         if (var11 == null) {
            UUID var12 = FLPVVehicleTeamFire.blastShooter();
            var11 = var12 != null && var0.getLevel().getServer() != null ? var0.getLevel().getServer().getPlayerList().getPlayer(var12) : null;
         }

         WrapperEntity var19 = var11 != null ? WrapperEntity.getWrapperFor((Entity)var11) : null;
         AmmoInfo var13 = new AmmoInfo(
            AmmoClass.BLAST, VehicleDamageSettings.get().ammo(AmmoClass.BLAST), var9 > 0.0 ? var9 : var7 * 16.0, 0.0, "explosion", true, var7, var9
         );
         VehicleLifecycle.WreckBlast var14 = VehicleLifecycle.currentWreckBlast();

         for (EntityVehicleF_Physics var16 : var1) {
            VehicleDamageService.applyBlast(var16, var6, var7, var9, var13, var19, (Entity)var11, var14, "EXPLOSION");
         }
      } catch (Throwable var17) {
         FLPV.LOGGER.warn("[VehicleDamage] explosion handling failed", var17);
      }
   }

   private static double radiusOf(Explosion var0) {
      Double var1 = readDouble(var0, "radius");
      if (var1 != null && var0.getClass() != Explosion.class) {
         return var1;
      } else {
         if (!radiusFieldResolved) {
            radiusFieldResolved = true;

            try {
               radiusField = ObfuscationReflectionHelper.findField(Explosion.class, "f_46017_");
            } catch (Throwable var3) {
               radiusField = null;
            }
         }

         if (radiusField != null) {
            try {
               return ((Number)radiusField.get(var0)).doubleValue();
            } catch (Throwable var4) {
            }
         }

         return var1 != null ? var1 : 4.0;
      }
   }

   private static double damageOf(Explosion var0) {
      if (var0.getClass().getName().endsWith("ProjectileExplosion")) {
         Double var1 = readDouble(var0, "power");
         return var1 != null ? var1 : 0.0;
      } else {
         return 0.0;
      }
   }

   private static Double readDouble(Object var0, String var1) {
      try {
         Field var2 = var0.getClass().getDeclaredField(var1);
         var2.setAccessible(true);
         return ((Number)var2.get(var0)).doubleValue();
      } catch (Throwable var3) {
         return null;
      }
   }

   private static void clearIvLastExplosion() {
      try {
         Field var0 = Class.forName("mcinterface1201.BuilderEntityExisting").getDeclaredField("lastExplosionPosition");
         var0.setAccessible(true);
         var0.set(null, null);
      } catch (Throwable var1) {
      }
   }

   @SubscribeEvent
   public static void onStartTracking(StartTracking var0) {
      try {
         if (ivLoaded() && var0.getEntity() instanceof ServerPlayer var1 && VehicleDamageSettings.enabled()) {
            VehicleLifecycle.sendTo(var1, var0.getTarget());
         }
      } catch (Throwable var3) {
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ivLoaded()) {
         MinecraftServer var1 = ServerLifecycleHooks.getCurrentServer();

         try {
            VehicleLifecycle.tick(var1);
         } catch (Throwable var4) {
            FLPV.LOGGER.warn("[VehicleDamage] lifecycle tick failed", var4);
         }

         try {
            VehicleBlastSound.tick(var1);
         } catch (Throwable var3) {
            FLPV.LOGGER.warn("[VehicleDamage] sound tick failed", var3);
         }
      }
   }

   @SubscribeEvent
   public static void onServerStarted(ServerStartedEvent var0) {
      try {
         VehicleDamageSettings.load();
         overrideIvDespawn();
      } catch (Throwable var2) {
         FLPV.LOGGER.warn("[VehicleDamage] start-up failed", var2);
      }
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent var0) {
      VehicleDamageGuard.clearAll();
      VehicleDiagnostics.clear();
      VehicleBlastSound.clear();
   }

   public static void overrideIvDespawn() {
      if (ivLoaded() && VehicleDamageSettings.enabled()) {
         try {
            Class var0 = Class.forName("minecrafttransportsimulator.systems.ConfigSystem");
            Object var1 = var0.getField("settings").get(null);
            Object var2 = var1.getClass().getField("general").get(var1);
            Object var3 = var2.getClass().getField("vehicleDeathDespawnTime").get(var2);
            var3.getClass().getField("value").set(var3, 0.0);
         } catch (Throwable var4) {
            FLPV.LOGGER.debug("[VehicleDamage] cannot switch off the despawn of Immersive Vehicles: {}", var4.toString());
         }
      }
   }
}
