package com.flpv.inbound.compat;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.compat.sable.SableCompanion;
import com.flpv.inbound.compat.sable.SubLevelAccess;
import com.flpv.inbound.compat.sable.math.BoundingBox3d;
import com.flpv.inbound.util.Terrain;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

public final class SubLevels {
   private static volatile boolean broken;
   private static volatile long lastFailureLog;

   private SubLevels() {
   }

   private static SableCompanion companion() {
      return SableCompanion.INSTANCE;
   }

   @Nullable
   public static SubLevelAccess containing(Level var0, Position var1) {
      if (broken) {
         return null;
      } else {
         try {
            return companion().getContaining(var0, var1);
         } catch (RuntimeException | LinkageError var3) {
            fail(var3);
            return null;
         }
      }
   }

   public static boolean isInPlot(Level var0, Position var1) {
      return containing(var0, var1) != null;
   }

   public static Vec3 toWorld(Level var0, Vec3 var1) {
      if (broken) {
         return var1;
      } else {
         try {
            return companion().projectOutOfSubLevel(var0, var1);
         } catch (RuntimeException | LinkageError var3) {
            fail(var3);
            return var1;
         }
      }
   }

   public static Vec3 toPlot(SubLevelAccess var0, Vec3 var1) {
      try {
         return var0.logicalPose().transformPositionInverse(var1);
      } catch (RuntimeException | LinkageError var3) {
         fail(var3);
         return var1;
      }
   }

   public static Vec3 center(SubLevelAccess var0) {
      try {
         Vector3d var1 = var0.boundingBox().center();
         return new Vec3(var1.x, var1.y, var1.z);
      } catch (RuntimeException | LinkageError var2) {
         fail(var2);
         return Vec3.ZERO;
      }
   }

   public static double minScale(SubLevelAccess var0) {
      try {
         Vector3d var1 = var0.logicalPose().scale();
         double var2 = Math.min(var1.x(), Math.min(var1.y(), var1.z()));
         return var2 > 0.001 ? var2 : 1.0;
      } catch (RuntimeException | LinkageError var4) {
         fail(var4);
         return 1.0;
      }
   }

   public static Iterable<BlockPos> plotCells(SubLevelAccess var0) {
      AABB var1 = var0.boundingBox().toMojang();
      double var2 = Double.POSITIVE_INFINITY;
      double var4 = var2;
      double var6 = var2;
      double var8 = Double.NEGATIVE_INFINITY;
      double var10 = var8;
      double var12 = var8;

      for (double var17 : new double[]{var1.minX, var1.maxX}) {
         for (double var22 : new double[]{var1.minY, var1.maxY}) {
            for (double var27 : new double[]{var1.minZ, var1.maxZ}) {
               Vec3 var29 = toPlot(var0, new Vec3(var17, var22, var27));
               var2 = Math.min(var2, var29.x);
               var4 = Math.min(var4, var29.y);
               var6 = Math.min(var6, var29.z);
               var8 = Math.max(var8, var29.x);
               var10 = Math.max(var10, var29.y);
               var12 = Math.max(var12, var29.z);
            }
         }
      }

      return BlockPos.betweenClosed(BlockPos.containing(var2, var4, var6), BlockPos.containing(var8, var10, var12));
   }

   public static double blockRangeSqr(SubLevelAccess var0, BlockPos var1, Vec3 var2) {
      Vec3 var3 = toPlot(var0, var2);
      Vec3 var4 = new Vec3(
         Mth.clamp(var3.x, var1.getX(), var1.getX() + 1.0),
         Mth.clamp(var3.y, var1.getY(), var1.getY() + 1.0),
         Mth.clamp(var3.z, var1.getZ(), var1.getZ() + 1.0)
      );
      return var0.logicalPose().transformPosition(var4).distanceToSqr(var2);
   }

   public static List<SubLevelAccess> near(Level var0, Vec3 var1, double var2) {
      ArrayList var4 = new ArrayList();
      if (broken) {
         return var4;
      } else {
         try {
            BoundingBox3d var5 = new BoundingBox3d(
               var1.x - var2, var1.y - var2, var1.z - var2, var1.x + var2, var1.y + var2, var1.z + var2
            );

            for (SubLevelAccess var7 : companion().getAllIntersecting(var0, var5)) {
               var4.add(var7);
            }
         } catch (RuntimeException | LinkageError var8) {
            fail(var8);
         }

         return var4;
      }
   }

   public static boolean mayHaveCraftNear(Level var0, Vec3 var1, double var2) {
      if (!ModList.get().isLoaded("sable")) {
         return false;
      } else if (broken) {
         return true;
      } else {
         List var4 = near(var0, var1, var2);
         return broken || !var4.isEmpty();
      }
   }

   public static List<SubLevelAccess> all(Level var0) {
      return near(var0, Vec3.ZERO, 3.0E7);
   }

   public static boolean inPlotGrid(Level var0, ChunkPos var1) {
      if (broken) {
         return false;
      } else {
         try {
            return companion().isInPlotGrid(var0, var1);
         } catch (RuntimeException | LinkageError var3) {
            fail(var3);
            return false;
         }
      }
   }

   @Nullable
   public static SubLevelAccess containing(Level var0, ChunkPos var1) {
      if (broken) {
         return null;
      } else {
         try {
            return companion().getContaining(var0, var1);
         } catch (RuntimeException | LinkageError var3) {
            fail(var3);
            return null;
         }
      }
   }

   @Nullable
   public static UUID containingId(Level var0, ChunkPos var1) {
      SubLevelAccess var2 = containing(var0, var1);
      return var2 == null ? null : uniqueId(var2);
   }

   @Nullable
   private static UUID uniqueId(SubLevelAccess var0) {
      try {
         return var0.getUniqueId();
      } catch (RuntimeException | LinkageError var2) {
         fail(var2);
         return null;
      }
   }

   @Nullable
   public static SubLevelAccess byId(Level var0, Vec3 var1, UUID var2) {
      for (SubLevelAccess var4 : near(var0, var1, 2048.0)) {
         if (var2.equals(var4.getUniqueId())) {
            return var4;
         }
      }

      return null;
   }

   public static boolean visibleFrom(ServerLevel var0, Vec3 var1, Vec3 var2) {
      SubLevelAccess var3 = containing(var0, var2);
      if (var3 == null) {
         return false;
      } else {
         Vec3 var4 = toWorld(var0, var2);
         if (!Terrain.readyAlong(var0, var1, var4)) {
            return false;
         } else {
            BlockHitResult var5 = var0.clip(new ClipContext(var1, var4, Block.VISUAL, Fluid.NONE, (Entity)null));
            if (var5.getType() == Type.MISS) {
               return true;
            } else {
               SubLevelAccess var6 = containing(var0, var5.getLocation());
               UUID var7 = uniqueId(var3);
               return var6 != null && var7 != null && var7.equals(uniqueId(var6));
            }
         }
      }
   }

   public static Component describe(@Nullable SubLevelAccess var0) {
      String var1 = var0 == null ? null : name(var0);
      return var1 != null && !var1.isBlank()
         ? Component.translatable("inbound.target.aircraft.named", new Object[]{var1})
         : Component.translatable("inbound.target.aircraft");
   }

   @Nullable
   public static String name(SubLevelAccess var0) {
      try {
         return var0.getName();
      } catch (RuntimeException | LinkageError var2) {
         fail(var2);
         return null;
      }
   }

   private static void fail(Throwable var0) {
      if (var0 instanceof LinkageError) {
         if (!broken) {
            broken = true;
            Inbound.LOG.error("Sable companion broke — targeting aircraft is disabled until restart", var0);
         }
      } else {
         long var1 = System.currentTimeMillis();
         if (var1 - lastFailureLog > 60000L) {
            lastFailureLog = var1;
            Inbound.LOG.warn("Sable did not answer an aircraft query (query skipped)", var0);
         }
      }
   }
}
