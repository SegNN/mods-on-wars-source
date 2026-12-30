package com.flpv.siren;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVShadedWar;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVTeams;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class SirenAlarm {
   private static SirenAlarm.Config config;
   private static final Map<Level, Set<Entity>> DRONES = new WeakHashMap<>();
   private static final Map<String, Optional<Method>> METHODS = new ConcurrentHashMap<>();
   private static int tick;
   public static int lastDrones;
   public static int lastHostileSirens;
   private static final Set<SirenAlarm.VirtualDrone> VIRTUAL = Collections.newSetFromMap(new ConcurrentHashMap<>());

   private SirenAlarm() {
   }

   public static synchronized SirenAlarm.Config config() {
      if (config == null) {
         Path var0 = FLPVJson.dir().resolve("siren.json");
         SirenAlarm.Config var1 = FLPVJson.read(var0, SirenAlarm.Config.class);
         if (var1 == null) {
            var1 = new SirenAlarm.Config();
         }

         if (var1.radius <= 0) {
            var1.radius = 2000;
         }

         if (var1.holdSeconds < 0) {
            var1.holdSeconds = 30;
         }

         if (var1.scanTicks <= 0) {
            var1.scanTicks = 20;
         }

         var1.version = Math.max(var1.version, 1);
         FLPVJson.write(var0, var1, true);
         config = var1;
      }

      return config;
   }

   public static synchronized void resetForTests() {
      config = null;
      synchronized (DRONES) {
         DRONES.clear();
         VIRTUAL.clear();
      }
   }

   public static void addVirtual(SirenAlarm.VirtualDrone var0) {
      if (var0 != null) {
         VIRTUAL.add(var0);
      }
   }

   public static void removeVirtual(SirenAlarm.VirtualDrone var0) {
      if (var0 != null) {
         VIRTUAL.remove(var0);
      }
   }

   public static FLPVTeam sideOf(UUID var0) {
      if (var0 == null) {
         return FLPVTeam.NONE;
      } else {
         FLPVTeam var1 = FLPVTeams.teamOf(var0);
         return var1 != null && var1.isPlayable() ? var1 : FLPVTeam.NONE;
      }
   }

   public static String pmcOf(UUID var0) {
      if (var0 == null) {
         return "";
      } else {
         try {
            FLPVOrgs.Org var1 = FLPVOrgs.of(var0);
            return var1 != null && var1.isPmc() && var1.id != null ? var1.id : "";
         } catch (RuntimeException var2) {
            return "";
         }
      }
   }

   public static boolean isAlarmDrone(Entity var0) {
      FLPVShadedWar.Kind var1 = FLPVShadedWar.kindOf(var0);
      return var1 == FLPVShadedWar.Kind.SHAHED || var1 == FLPVShadedWar.Kind.MISSILE;
   }

   @SubscribeEvent
   public static void onJoin(EntityJoinLevelEvent var0) {
      if (!var0.getLevel().isClientSide() && isAlarmDrone(var0.getEntity())) {
         synchronized (DRONES) {
            DRONES.computeIfAbsent(var0.getLevel(), var0x -> Collections.newSetFromMap(new WeakHashMap<>())).add(var0.getEntity());
         }
      }
   }

   @SubscribeEvent
   public static void onLeave(EntityLeaveLevelEvent var0) {
      if (!var0.getLevel().isClientSide() && isAlarmDrone(var0.getEntity())) {
         synchronized (DRONES) {
            Set var2 = DRONES.get(var0.getLevel());
            if (var2 != null) {
               var2.remove(var0.getEntity());
            }
         }
      }
   }

   private static Object call(Entity var0, String var1) {
      try {
         Optional var2 = METHODS.computeIfAbsent(var0.getClass().getName() + "#" + var1, var2x -> {
            try {
               return Optional.of(var0.getClass().getMethod(var1));
            } catch (RuntimeException | ReflectiveOperationException var4) {
               return Optional.empty();
            }
         });
         return var2.isPresent() ? ((Method)var2.get()).invoke(var0) : null;
      } catch (RuntimeException | ReflectiveOperationException var3) {
         return null;
      }
   }

   static boolean launched(Entity var0) {
      if (FLPVShadedWar.kindOf(var0) == FLPVShadedWar.Kind.MISSILE) {
         if (call(var0, "isLaunched") instanceof Boolean var2) {
            return var2;
         }
      } else if (call(var0, "isOnLauncher") instanceof Boolean var1 && var1) {
         return false;
      }

      return !var0.onGround();
   }

   static FLPVTeam droneSide(Entity var0) {
      UUID var1 = FLPVShadedWar.operatorOf(var0);
      FLPVTeam var2 = sideOf(var1);
      return var2 == FLPVTeam.NONE ? null : var2;
   }

   public static boolean hostile(FLPVTeam var0, FLPVTeam var1, boolean var2) {
      if (var0 == null) {
         return var2;
      } else {
         return var1 != null && var1.isPlayable() ? var0 != var1 : true;
      }
   }

   public static boolean hostile(FLPVTeam var0, String var1, FLPVTeam var2, String var3, boolean var4) {
      return var1 != null && !var1.isEmpty() ? !var1.equals(var3 == null ? "" : var3) : hostile(var0, var2, var4);
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         SirenAlarm.Config var1 = config();
         if (var1.enabled && ++tick % var1.scanTicks == 0) {
            MinecraftServer var2 = var0.getServer();
            if (var2 != null) {
               try {
                  int var3 = 0;
                  int var4 = 0;

                  for (ServerLevel var6 : var2.getAllLevels()) {
                     if (SirenGroups.anyLoaded(var6)) {
                        int[] var7 = pass(var6, var1);
                        var3 += var7[0];
                        var4 += var7[1];
                     }
                  }

                  lastDrones = var3;
                  lastHostileSirens = var4;
               } catch (RuntimeException var8) {
                  FLPV.LOGGER.warn("FrontPole: the siren drone alarm failed: {}", var8.toString());
               }
            }
         }
      }
   }

   static int[] pass(ServerLevel var0, SirenAlarm.Config var1) {
      List<Entity> var2;
      synchronized (DRONES) {
         Set<Entity> var4 = DRONES.get(var0);
         var2 = var4 != null && !var4.isEmpty() ? new ArrayList<>(var4) : List.of();
      }

      int var29 = 0;
      int var30 = var2.size() + VIRTUAL.size();
      double[] var5 = new double[var30];
      double[] var6 = new double[var30];
      FLPVTeam[] var7 = new FLPVTeam[var30];
      String[] var8 = new String[var30];

      for (SirenAlarm.VirtualDrone var10 : VIRTUAL) {
         if (var29 < var30 && var10.level() == var0 && var10.airborne()) {
            var5[var29] = var10.x();
            var6[var29] = var10.z();
            var7[var29] = var10.side();
            var8[var29] = var10.pmc();
            var29++;
         }
      }

      for (Entity var33 : (List<Entity>)var2) {
         if (var29 >= var30) {
            break;
         }

         if (!var33.isRemoved() && launched(var33)) {
            var5[var29] = var33.getX();
            var6[var29] = var33.getZ();
            var7[var29] = droneSide(var33);
            var8[var29] = pmcOf(FLPVShadedWar.operatorOf(var33));
            var29++;
         }
      }

      double var32 = (double)var1.radius * var1.radius;
      long var11 = var0.getGameTime();
      int var13 = var1.holdSeconds * 20;
      int var14 = 0;

      for (SirenBlockEntity var16 : SirenGroups.allLoaded(var0)) {
         if (!var16.isRemoved()) {
            BlockPos var17 = var16.getBlockPos();
            if (var0.getChunkSource().getChunkNow(var17.getX() >> 4, var17.getZ() >> 4) != null) {
               double var18 = var17.getX() + 0.5;
               double var20 = var17.getZ() + 0.5;
               boolean var22 = false;

               for (int var23 = 0; var23 < var29 && !var22; var23++) {
                  double var24 = var5[var23] - var18;
                  double var26 = var6[var23] - var20;
                  var22 = var24 * var24 + var26 * var26 <= var32 && hostile(var7[var23], var8[var23], var16.getSide(), var16.getPmc(), var1.unknownIsHostile);
               }

               if (var22) {
                  var14++;
               }

               var16.alarmPass(var22, var11, var13);
            }
         }
      }

      return new int[]{var29, var14};
   }

   public static int trackedDrones(ServerLevel var0) {
      synchronized (DRONES) {
         Set<Entity> var2 = DRONES.get(var0);
         if (var2 == null) {
            return 0;
         } else {
            var2.removeIf(Entity::isRemoved);
            return var2.size();
         }
      }
   }

   public static final class Config {
      public int version = 1;
      public boolean enabled = true;
      public int radius = 2000;
      public int holdSeconds = 30;
      public int scanTicks = 20;
      public boolean unknownIsHostile = true;
   }

   public interface VirtualDrone {
      ServerLevel level();

      double x();

      double z();

      FLPVTeam side();

      boolean airborne();

      default String pmc() {
         return "";
      }
   }
}
