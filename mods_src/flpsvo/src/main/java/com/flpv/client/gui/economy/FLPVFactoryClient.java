package com.flpv.client.gui.economy;

import com.flpv.block.LatheBlock;
import com.flpv.network.FLPVFactorySyncS2CPacket;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class FLPVFactoryClient {
   public static final int KIND_POINT = 0;
   public static final int KIND_MACHINE = 1;
   public static final long APPEAR_MS = 320L;
   public static final long VANISH_MS = 380L;
   public static final long STATE_MS = 260L;
   private static final Map<Integer, FLPVFactoryClient.PointState> POINTS = new LinkedHashMap<>();
   private static final Map<Integer, FLPVFactoryClient.MachineState> MACHINES = new LinkedHashMap<>();
   private static List<FLPVFactorySyncS2CPacket.ZoneView> zones = new ArrayList<>();
   public static long cooldownUntil;
   private static final double REACH = 5.0;

   private FLPVFactoryClient() {
   }

   public static void onSync(FLPVFactorySyncS2CPacket var0) {
      long var1 = System.currentTimeMillis();
      cooldownUntil = var0.cooldownMs() > 0 ? var1 + var0.cooldownMs() : 0L;
      zones = new ArrayList<>(var0.zones());
      HashSet var3 = new HashSet();

      for (FLPVFactorySyncS2CPacket.PointView var5 : var0.points()) {
         var3.add(var5.id());
         FLPVFactoryClient.PointState var6 = POINTS.get(var5.id());
         if (var6 == null) {
            var6 = new FLPVFactoryClient.PointState();
            var6.firstSeenMs = var1;
            var6.prevState = var5.state();
            var6.stateSinceMs = var1 - 10000L;
            POINTS.put(var5.id(), var6);
         } else if (var6.view.state() != var5.state()) {
            var6.prevState = var6.view.state();
            var6.stateSinceMs = var1;
         }

         var6.dying = false;
         var6.view = var5;
         var6.receivedMs = var1;
      }

      for (FLPVFactoryClient.PointState var10 : POINTS.values()) {
         if (!var3.contains(var10.view.id()) && !var10.dying) {
            var10.dying = true;
            var10.dyingSinceMs = var1;
         }
      }

      HashSet var9 = new HashSet();

      for (FLPVFactorySyncS2CPacket.MachineView var13 : var0.machines()) {
         var9.add(var13.id());
         FLPVFactoryClient.MachineState var7 = MACHINES.get(var13.id());
         if (var7 == null) {
            var7 = new FLPVFactoryClient.MachineState();
            var7.firstSeenMs = var1;
            var7.prevState = var13.state();
            var7.stateSinceMs = var1 - 10000L;
            MACHINES.put(var13.id(), var7);
         } else if (var7.view.state() != var13.state() || var7.view.powered() != var13.powered()) {
            var7.prevState = var7.view.powered() ? var7.view.state() : 3;
            var7.stateSinceMs = var1;
         }

         var7.dying = false;
         var7.view = var13;
         var7.receivedMs = var1;
      }

      for (FLPVFactoryClient.MachineState var14 : MACHINES.values()) {
         if (!var9.contains(var14.view.id()) && !var14.dying) {
            var14.dying = true;
            var14.dyingSinceMs = var1;
         }
      }
   }

   public static void clear() {
      POINTS.clear();
      MACHINES.clear();
      zones = new ArrayList<>();
   }

   public static void prune(long var0) {
      POINTS.values().removeIf(var2 -> var2.dying && var0 - var2.dyingSinceMs > 440L);
      MACHINES.values().removeIf(var2 -> var2.dying && var0 - var2.dyingSinceMs > 440L);
   }

   public static List<FLPVFactoryClient.PointState> points() {
      return new ArrayList<>(POINTS.values());
   }

   public static List<FLPVFactoryClient.MachineState> machines() {
      return new ArrayList<>(MACHINES.values());
   }

   public static List<FLPVFactorySyncS2CPacket.ZoneView> zones() {
      return zones;
   }

   public static boolean hasAnything() {
      return !POINTS.isEmpty() || !MACHINES.isEmpty() || !zones.isEmpty();
   }

   public static int remainingMs(FLPVFactoryClient.PointState var0, long var1) {
      return (int)Math.max(0L, var0.view.remainingMs() - (var1 - var0.receivedMs));
   }

   public static float progress(FLPVFactoryClient.PointState var0, long var1) {
      if (var0.view.state() == 2) {
         return 1.0F;
      } else {
         return var0.view.state() == 1 && var0.view.totalMs() > 0
            ? Math.max(0.0F, Math.min(1.0F, 1.0F - (float)remainingMs(var0, var1) / var0.view.totalMs()))
            : 0.0F;
      }
   }

   public static int remainingMs(FLPVFactoryClient.MachineState var0, long var1) {
      return (int)Math.max(0L, var0.view.remainingMs() - (var1 - var0.receivedMs));
   }

   public static float progress(FLPVFactoryClient.MachineState var0, long var1) {
      return var0.view.state() == 1 && var0.view.totalMs() > 0
         ? Math.max(0.0F, Math.min(1.0F, 1.0F - (float)remainingMs(var0, var1) / var0.view.totalMs()))
         : 0.0F;
   }

   public static int integrity(String var0, long var1) {
      for (FLPVFactorySyncS2CPacket.ZoneView var4 : zones) {
         if (var4.id().equals(var0)) {
            return var4.integrity();
         }
      }

      double var9 = 0.0;

      for (FLPVFactoryClient.PointState var6 : POINTS.values()) {
         if (!var6.dying && var0.equals(var6.view.zone())) {
            double var7 = var6.view.severity() * 5.0;
            if (var6.view.state() == 0) {
               var9 += var7;
            } else if (var6.view.state() == 1 && var6.view.totalMs() > 0) {
               var9 += var7 * ((double)remainingMs(var6, var1) / var6.view.totalMs());
            }
         }
      }

      return (int)Math.max(0L, Math.min(100L, Math.round(100.0 - var9)));
   }

   public static int openFaults(String var0) {
      int var1 = 0;

      for (FLPVFactoryClient.PointState var3 : POINTS.values()) {
         if (!var3.dying && var0.equals(var3.view.zone()) && var3.view.state() != 2) {
            var1++;
         }
      }

      return var1;
   }

   public static FLPVFactorySyncS2CPacket.ZoneView zoneAt(Vec3 var0) {
      FLPVFactorySyncS2CPacket.ZoneView var1 = null;

      for (FLPVFactorySyncS2CPacket.ZoneView var3 : zones) {
         if (var0.x >= var3.minX()
            && var0.x <= var3.maxX()
            && var0.y >= var3.minY()
            && var0.y <= var3.maxY()
            && var0.z >= var3.minZ()
            && var0.z <= var3.maxZ()) {
            if (var3.kind() != 3) {
               return var3;
            }

            var1 = var3;
         }
      }

      return var1;
   }

   private static double distanceToBox(Vec3 var0, AABB var1) {
      double var2 = Math.max(Math.max(var1.minX - var0.x, 0.0), var0.x - var1.maxX);
      double var4 = Math.max(Math.max(var1.minY - var0.y, 0.0), var0.y - var1.maxY);
      double var6 = Math.max(Math.max(var1.minZ - var0.z, 0.0), var0.z - var1.maxZ);
      return Math.sqrt(var2 * var2 + var4 * var4 + var6 * var6);
   }

   private static boolean aimedAt(Vec3 var0, Vec3 var1, AABB var2, Vec3 var3) {
      AABB var4 = var2.inflate(0.45);
      if (var4.contains(var0)) {
         return true;
      } else if (var4.clip(var0, var0.add(var1.scale(6.0))).isPresent()) {
         return true;
      } else {
         Vec3 var5 = var3.subtract(var0);
         double var6 = var5.length();
         return var6 < 0.1 ? true : var6 <= 5.5 && var1.dot(var5.scale(1.0 / var6)) >= Math.cos(Math.toRadians(11.0));
      }
   }

   private static boolean blockedByWorld(Minecraft var0, Vec3 var1, double var2) {
      HitResult var4 = var0.hitResult;
      return var4 != null && var4.getType() == Type.BLOCK && var1.distanceTo(var4.getLocation()) < var2 - 0.35;
   }

   public static Direction lathe(Minecraft var0, FLPVFactorySyncS2CPacket.MachineView var1) {
      if (var0.level == null) {
         return null;
      } else {
         BlockState var2 = var0.level.getBlockState(lathePos(var1));
         return var2.getBlock() instanceof LatheBlock && var2.getValue(LatheBlock.PART) == 1 ? (Direction)var2.getValue(LatheBlock.FACING) : null;
      }
   }

   public static BlockPos lathePos(FLPVFactorySyncS2CPacket.MachineView var0) {
      return BlockPos.containing(var0.x(), var0.y() + 0.01, var0.z());
   }

   public static AABB machineBox(FLPVFactorySyncS2CPacket.MachineView var0, Direction var1) {
      if (var1 == null) {
         return new AABB(var0.x() - 0.6, var0.y(), var0.z() - 0.6, var0.x() + 0.6, var0.y() + 1.4, var0.z() + 0.6);
      } else {
         double var2 = var1.getAxis() == Axis.Z ? 1.5 : 0.5;
         double var4 = 2.0 - var2;
         return new AABB(var0.x() - var2, var0.y(), var0.z() - var4, var0.x() + var2, var0.y() + 1.45, var0.z() + var4);
      }
   }

   private static BlockPos latheLookedAt(Minecraft var0) {
      if (var0.hitResult instanceof BlockHitResult var1 && var1.getType() == Type.BLOCK) {
         BlockState var3 = var0.level.getBlockState(var1.getBlockPos());
         return var3.getBlock() instanceof LatheBlock ? LatheBlock.middle(var3, var1.getBlockPos()) : null;
      } else {
         return null;
      }
   }

   public static FLPVFactoryClient.Target currentTarget(Minecraft var0, float var1) {
      if (var0.player != null && var0.level != null && var0.screen == null) {
         if (POINTS.isEmpty() && MACHINES.isEmpty()) {
            return null;
         } else {
            long var2 = System.currentTimeMillis();
            Vec3 var4 = var0.player.getEyePosition(var1);
            Vec3 var5 = var0.player.getViewVector(var1);
            FLPVFactoryClient.Target var6 = null;
            double var7 = Double.MAX_VALUE;

            for (FLPVFactoryClient.PointState var10 : POINTS.values()) {
               if (!var10.dying && var10.view.state() != 2) {
                  AABB var11 = new AABB(var10.view.minX(), var10.view.minY(), var10.view.minZ(), var10.view.maxX(), var10.view.maxY(), var10.view.maxZ());
                  double var12 = distanceToBox(var4, var11);
                  if (!(var12 > 5.0) && !(var12 >= var7)) {
                     Vec3 var14 = new Vec3(var10.view.x(), var10.view.y(), var10.view.z());
                     if (aimedAt(var4, var5, var11, var14) && !blockedByWorld(var0, var4, var12)) {
                        String var15 = "";
                        boolean var18 = false;
                        String var16;
                        int var17;
                        if (var10.view.state() == 1) {
                           var16 = "РЕМОНТ ИДЁТ · " + (remainingMs(var10, var2) + 999) / 1000 + " С";
                           var17 = 15778379;
                        } else if (var10.view.busy()) {
                           var16 = "ЗАНЯТО: ИДЁТ ПЕРЕПАЙКА";
                           var17 = 9077374;
                        } else {
                           var15 = "ПКМ";
                           var16 = "— ПОЧИНИТЬ";
                           var17 = 15778379;
                           var18 = true;
                        }

                        var6 = new FLPVFactoryClient.Target(0, var10.view.id(), var14, var15, var16, var17, var18);
                        var7 = var12;
                     }
                  }
               }
            }

            BlockPos var23 = MACHINES.isEmpty() ? null : latheLookedAt(var0);

            for (FLPVFactoryClient.MachineState var25 : MACHINES.values()) {
               if (!var25.dying) {
                  FLPVFactorySyncS2CPacket.MachineView var26 = var25.view;
                  if (!(var4.distanceToSqr(var26.x(), var26.y(), var26.z()) > 100.0)) {
                     Direction var13 = lathe(var0, var26);
                     boolean var27 = var23 != null && var13 != null && var23.equals(lathePos(var26));
                     if (var23 == null || var27) {
                        AABB var28 = machineBox(var26, var13);
                        double var29 = distanceToBox(var4, var28);
                        if (!(var29 > 5.0) && !(var29 >= var7)) {
                           Vec3 var30 = var28.getCenter();
                           if (var27 || aimedAt(var4, var5, var28, var30) && !blockedByWorld(var0, var4, var29)) {
                              String var19 = "";
                              boolean var22 = false;
                              String var20;
                              int var21;
                              if (!var26.powered()) {
                                 var20 = "НЕТ ПИТАНИЯ · РЕМОНТ ЗАВОДА";
                                 var21 = 15680580;
                              } else if (var26.state() == 1) {
                                 var20 = "СТАНОК ЗАНЯТ" + (var26.user().isEmpty() ? "" : ": " + var26.user().toUpperCase(Locale.ROOT));
                                 var21 = 9077374;
                              } else if (var26.state() == 2) {
                                 var20 = "СМЕНА ЗАВЕРШЕНА";
                                 var21 = 4907110;
                              } else {
                                 var19 = "ПКМ";
                                 var20 = "— РАБОТАТЬ НА СТАНКЕ";
                                 var21 = 4907110;
                                 var22 = true;
                              }

                              var6 = new FLPVFactoryClient.Target(1, var26.id(), var30, var19, var20, var21, var22);
                              var7 = var29;
                           }
                        }
                     }
                  }
               }
            }

            return var6;
         }
      } else {
         return null;
      }
   }

   public static final class MachineState {
      public FLPVFactorySyncS2CPacket.MachineView view;
      public long firstSeenMs;
      public long stateSinceMs;
      public long receivedMs;
      public int prevState;
      public boolean dying;
      public long dyingSinceMs;
      public long losCheckedMs;
      public boolean occluded;
   }

   public static final class PointState {
      public FLPVFactorySyncS2CPacket.PointView view;
      public long firstSeenMs;
      public long stateSinceMs;
      public long receivedMs;
      public int prevState;
      public boolean dying;
      public long dyingSinceMs;
      public long losCheckedMs;
      public boolean occluded;
   }

   public record Target(int kind, int id, Vec3 center, String key, String action, int color, boolean usable) {
   }
}
