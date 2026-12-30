package com.flpv.server.combat;

import com.flpv.FLPV;
import com.flpv.data.MapBase;
import com.flpv.hangar.FLPVHangarIv;
import com.flpv.ivf.IvfFleet;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcZones;
import com.flpv.server.FLPVAreas;
import com.flpv.server.FLPVBases;
import com.flpv.server.FLPVExplosions;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.event.level.ExplosionEvent.Start;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVBlastZones {
   private static long basesTick = Long.MIN_VALUE;
   private static List<MapBase> basesCache = List.of();
   private static Boolean mts;
   private static final Set<Explosion> VEHICLES_ONLY = Collections.newSetFromMap(new WeakHashMap<>());
   private static final ThreadLocal<Boolean> VEHICLES_ONLY_NEXT = new ThreadLocal<>();

   private FLPVBlastZones() {
   }

   private static long tick() {
      MinecraftServer var0 = ServerLifecycleHooks.getCurrentServer();
      return var0 == null ? System.nanoTime() : var0.getTickCount();
   }

   public static boolean inBase(String var0, double var1, double var3, double var5) {
      long var7 = tick();
      if (var7 != basesTick) {
         basesCache = FLPVBases.all();
         basesTick = var7;
      }

      for (MapBase var10 : basesCache) {
         if (var1 >= var10.minX() && var1 <= var10.maxX() && var5 >= var10.minZ() && var5 <= var10.maxZ()) {
            return true;
         }
      }

      return FLPVPmcZones.inAnyBase(var0, var1, var3, var5);
   }

   public static boolean inBase(Level var0, BlockPos var1) {
      return var0 != null
         && !var0.isClientSide
         && inBase(var0.dimension().location().toString(), var1.getX() + 0.5, var1.getY() + 0.5, var1.getZ() + 0.5);
   }

   public static boolean inBase(Entity var0) {
      return var0 != null
         && var0.level() != null
         && !var0.level().isClientSide
         && inBase(var0.level().dimension().location().toString(), var0.getX(), var0.getY(), var0.getZ());
   }

   public static boolean isVehicle(Entity var0) {
      if (var0 == null) {
         return false;
      } else {
         try {
            if (IvfFleet.isIvfVehicle(var0)) {
               return true;
            }
         } catch (Throwable var4) {
         }

         if (mts == null) {
            try {
               mts = ModList.get().isLoaded("mts");
            } catch (Throwable var3) {
               mts = false;
            }
         }

         if (!mts) {
            return false;
         } else {
            try {
               return FLPVHangarIv.vehicleOf(var0) != null;
            } catch (Throwable var2) {
               return false;
            }
         }
      }
   }

   public static boolean refusesVehicleBlast(Entity var0, DamageSource var1) {
      return var0 != null && var1 != null && !var0.level().isClientSide && FLPVExplosions.isBlast(var1) ? inBase(var0) : false;
   }

   public static String pmcNogoAt(String var0, double var1, double var3, double var5) {
      try {
         for (FLPVAreas.Area var8 : FLPVAreas.allAt(var0, var1, var3, var5)) {
            if (var8.kind() == FLPVAreas.Kind.NOGO && FLPVAreas.isPmcArea(var8)) {
               return var8.team.substring("pmc:".length());
            }
         }
      } catch (RuntimeException var9) {
      }

      return null;
   }

   public static boolean fighterOf(UUID var0, String var1) {
      if (var0 != null && var1 != null) {
         FLPVOrgs.Org var2 = FLPVOrgs.of(var0);
         return var2 != null && var2.isPmc() && var1.equals(var2.id);
      } else {
         return false;
      }
   }

   public static void vehiclesOnly(Runnable var0) {
      VEHICLES_ONLY_NEXT.set(Boolean.TRUE);

      try {
         var0.run();
      } finally {
         VEHICLES_ONLY_NEXT.remove();
      }
   }

   public static boolean isVehiclesOnly(Explosion var0) {
      synchronized (VEHICLES_ONLY) {
         return var0 != null && VEHICLES_ONLY.contains(var0);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onStart(Start var0) {
      if (!var0.getLevel().isClientSide() && VEHICLES_ONLY_NEXT.get() != null) {
         synchronized (VEHICLES_ONLY) {
            VEHICLES_ONLY.add(var0.getExplosion());
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onDetonate(Detonate var0) {
      try {
         if (!(var0.getLevel() instanceof ServerLevel var1)) {
            return;
         }

         if (isVehiclesOnly(var0.getExplosion())) {
            var0.getAffectedBlocks().clear();
            var0.getAffectedEntities().removeIf(var0x -> !isVehicle(var0x));
         }

         String var4 = var1.dimension().location().toString();
         var0.getAffectedBlocks().removeIf(var1x -> inBase(var4, var1x.getX() + 0.5, var1x.getY() + 0.5, var1x.getZ() + 0.5));
         var0.getAffectedEntities().removeIf(var1x -> inBase(var4, var1x.getX(), var1x.getY(), var1x.getZ()) && isVehicle(var1x));
      } catch (RuntimeException var3) {
         FLPV.LOGGER.warn("FrontPole: the base rule of a blast failed: {}", var3.toString());
      }
   }
}
