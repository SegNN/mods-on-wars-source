package com.flpv.kpz;

import com.flpv.faction.FLPVFactionLog;
import com.flpv.ivf.IvfFleet;
import com.flpv.server.FLPVTeams;
import com.flpv.server.admin.FLPVActionLog;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.function.Supplier;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;

public final class FLPVKpzVehicles {
   public static final double NEAR = 3.0;
   public static final double OFFICER_REACH = 5.0;
   private static int allowDepth;

   private FLPVKpzVehicles() {
   }

   public static boolean allowing() {
      return allowDepth > 0;
   }

   public static <T> T allowed(Supplier<T> var0) {
      allowDepth++;

      Object var1;
      try {
         var1 = var0.get();
      } finally {
         allowDepth--;
      }

      return (T)var1;
   }

   private static boolean ivLoaded() {
      try {
         return ModList.get() != null && ModList.get().isLoaded("mts");
      } catch (Throwable var1) {
         return false;
      }
   }

   public static double distanceToBox(AABB var0, Vec3 var1) {
      double var2 = Math.max(Math.max(var0.minX - var1.x, 0.0), var1.x - var0.maxX);
      double var4 = Math.max(Math.max(var0.minY - var1.y, 0.0), var1.y - var0.maxY);
      double var6 = Math.max(Math.max(var0.minZ - var1.z, 0.0), var1.z - var0.maxZ);
      return Math.sqrt(var2 * var2 + var4 * var4 + var6 * var6);
   }

   static double ivfDistance(Entity var0, Vec3 var1) {
      double var2 = distanceToBox(var0.getBoundingBox(), var1);

      try {
         double[] var4 = IvfFleet.size(IvfFleet.modelId(var0));
         Vec3 var5 = IvfFleet.worldPoint(var0, 0.0, 0.0, 0.0);
         if (var5 == null) {
            var5 = var0.position();
         }

         float var6 = IvfFleet.headingYaw(var0);
         if (Float.isNaN(var6)) {
            var6 = var0.getYRot();
         }

         double var7 = Math.toRadians(var6);
         double var9 = -Math.sin(var7);
         double var11 = Math.cos(var7);
         double var13 = var1.x - var5.x;
         double var15 = var1.z - var5.z;
         double var17 = Math.abs(var13 * var9 + var15 * var11) - var4[2] / 2.0;
         double var19 = Math.abs(var13 * var11 - var15 * var9) - var4[0] / 2.0;
         double var21 = var1.y < var5.y - 1.0
            ? var5.y - 1.0 - var1.y
            : (var1.y > var5.y + var4[1] ? var1.y - var5.y - var4[1] : 0.0);
         double var23 = Math.hypot(Math.max(0.0, var17), Math.max(0.0, var19));
         var2 = Math.min(var2, Math.hypot(var23, var21));
      } catch (Throwable var25) {
      }

      return var2;
   }

   public static Object vehicleOf(Entity var0) {
      if (var0 != null && var0.isPassenger()) {
         Entity var1 = IvfFleet.available() ? IvfFleet.vehicleOf(var0.getVehicle()) : null;
         if (var1 != null) {
            return var1;
         } else {
            return ivLoaded() ? FLPVKpzIv.vehicleOf(var0) : null;
         }
      } else {
         return null;
      }
   }

   public static AABB vehicleBox(Entity var0) {
      Object var1 = vehicleOf(var0);
      if (var1 instanceof Entity var2) {
         AABB var3 = var2.getBoundingBox();

         try {
            double[] var4 = IvfFleet.size(IvfFleet.modelId(var2));
            double var5 = Math.max(var4[0], var4[2]) / 2.0;
            Vec3 var7 = var2.position();
            var3 = var3.minmax(
               new AABB(var7.x - var5, var7.y, var7.z - var5, var7.x + var5, var7.y + var4[1], var7.z + var5)
            );
         } catch (Throwable var8) {
         }

         return var3;
      } else {
         if (var1 != null) {
            try {
               return FLPVKpzIv.boxOf(var1);
            } catch (Throwable var9) {
            }
         }

         return var0.getVehicle() == null ? null : var0.getVehicle().getBoundingBox();
      }
   }

   public static boolean sameVehicle(Object var0, Object var1) {
      return var0 != null && var0 == var1;
   }

   public static String seatLabel(Entity var0) {
      Object var1 = vehicleOf(var0);
      int var2 = -1;
      if (var1 instanceof Entity var3) {
         int var4 = IvfFleet.seatOf(var3, var0);
         var2 = var4 < 0 ? -1 : var4 + 1;
      } else if (var1 != null) {
         var2 = FLPVKpzIv.seatNumber(var0);
      }

      return var2 < 1 ? "" : "МЕСТО " + var2;
   }

   public static List<Player> cuffedAboard(Level var0, Object var1, Predicate<Player> var2) {
      ArrayList var3 = new ArrayList();
      if (var1 == null) {
         return var3;
      } else {
         for (Player var5 : var0.players()) {
            if (var5.isPassenger() && var2.test(var5) && sameVehicle(vehicleOf(var5), var1)) {
               var3.add(var5);
            }
         }

         return var3;
      }
   }

   private static boolean passengerSeat(List<String> var0, int var1) {
      if (var1 == 0) {
         return false;
      } else {
         return var0 != null && var1 < var0.size() ? "PASSENGER".equalsIgnoreCase((String)var0.get(var1)) : var0 == null;
      }
   }

   private static Entity nearestIvf(Level var0, Vec3 var1, double var2, double[] var4) {
      if (!IvfFleet.available()) {
         return null;
      } else {
         Entity var5 = null;
         double var6 = var2;

         for (Entity var9 : var0.getEntitiesOfClass(
            Entity.class, new AABB(var1, var1).inflate(var2 + 8.0), var0x -> !var0x.isRemoved() && !(var0x instanceof Player) && IvfFleet.isIvfVehicle(var0x)
         )) {
            if (!IvfFleet.isDestroyed(var9) && !IvfFleet.isWreck(var9)) {
               double var10 = ivfDistance(var9, var1);
               if (var10 <= var6) {
                  var6 = var10;
                  var5 = var9;
               }
            }
         }

         var4[0] = var6;
         return var5;
      }
   }

   public static String load(ServerPlayer var0, ServerPlayer var1) {
      if (!FLPVKpz.canArrest(var0)) {
         return "Сажать в технику могут военная полиция, ССО и командиры.";
      } else if (var0 == var1) {
         return "Себя посадить нельзя.";
      } else if (var1.isSpectator() || !var1.isAlive()) {
         return "Цель недоступна.";
      } else if (!FLPVKpz.isCuffed(var1.getUUID())) {
         return "Сначала наденьте на игрока наручники.";
      } else if (FLPVKpz.isJailed(var1.getUUID())) {
         return "Игрок в КПЗ.";
      } else {
         double var2 = FLPVKpz.config().reachBlocks;
         if (var0.level() != var1.level() || var0.distanceToSqr(var1) > var2 * var2) {
            return "Игрок слишком далеко.";
         } else if (var1.isPassenger()) {
            return "Игрок уже сидит в технике.";
         } else {
            Vec3 var4 = var1.position();
            double[] var5 = new double[]{Double.MAX_VALUE};
            Entity var6 = nearestIvf(var1.level(), var4, 3.0, var5);
            EntityVehicleF_Physics var7 = null;
            double var8 = Double.MAX_VALUE;
            if (ivLoaded()) {
               var7 = FLPVKpzIv.nearest(var1.level(), var4, 3.0);
               if (var7 != null) {
                  var8 = FLPVKpzIv.distanceOf(var7, var4);
               }
            }

            if (var6 == null && var7 == null) {
               return "Рядом с задержанным (до 3 блоков) нет техники.";
            } else {
               FLPVKpz.stopEscort(var1.getUUID(), false);
               String var10;
               String var11;
               if (var6 == null || var7 != null && !(var5[0] <= var8)) {
                  EntityVehicleF_Physics var12 = var7;
                  var11 = FLPVKpzIv.nameOf(var12);
                  var10 = allowed(() -> FLPVKpzIv.loadInto(var12, var1));
               } else {
                  var11 = IvfFleet.name(IvfFleet.modelId(var6));
                  var10 = allowed(() -> seatIvf(var6, var1));
               }

               if (var10 != null) {
                  return var10;
               } else {
                  String var14 = seatLabel(var1);
                  String var13 = (var11 != null && !var11.isBlank() ? var11 : "технику") + (var14.isEmpty() ? "" : ", " + var14.toLowerCase(Locale.ROOT));
                  FLPVFactionLog.record(
                     FLPVTeams.teamOf(var0),
                     FLPVFactionLog.Kind.CUFF,
                     var0.getGameProfile().getName(),
                     var1.getGameProfile().getName(),
                     "посадил в технику (" + var13 + ")"
                  );
                  FLPVActionLog.log(var0.getGameProfile().getName(), var1.getGameProfile().getName(), "посадил в технику: " + var13);
                  var1.sendSystemMessage(Component.literal("§7[КПЗ] §c" + var0.getGameProfile().getName() + " посадил вас в " + var13 + ". Выйти самому нельзя."));
                  var0.sendSystemMessage(Component.literal("§7[КПЗ] §fВы посадили §e" + var1.getGameProfile().getName() + " §fв " + var13 + "."));
                  return null;
               }
            }
         }
      }
   }

   private static String seatIvf(Entity var0, ServerPlayer var1) {
      List var2 = IvfFleet.seatRoles(IvfFleet.modelId(var0));
      int var3 = var2 != null ? var2.size() : Math.max(1, IvfFleet.model(IvfFleet.modelId(var0)) == null ? 2 : IvfFleet.model(IvfFleet.modelId(var0)).seats());
      boolean var4 = false;

      for (int var5 = 1; var5 < var3; var5++) {
         if (passengerSeat(var2, var5)) {
            var4 = true;
            if (IvfFleet.mountSeat(var0, var1, var5)) {
               return null;
            }
         }
      }

      if (var3 <= 1 && !var4 && IvfFleet.mountSeat(var0, var1, 1)) {
         return null;
      } else {
         return var4 ? "В технике нет свободного места пассажира (или она едет)." : "В этой технике нет мест для пассажиров.";
      }
   }

   public static String unload(ServerPlayer var0, ServerPlayer var1) {
      if (!FLPVKpz.canArrest(var0)) {
         return "Высаживать могут военная полиция, ССО и командиры.";
      } else if (!FLPVKpz.isCuffed(var1.getUUID())) {
         return "Игрок не в наручниках.";
      } else if (!var1.isPassenger()) {
         return "Игрок не сидит в технике.";
      } else if (var0.level() != var1.level()) {
         return "Игрок слишком далеко.";
      } else {
         AABB var2 = vehicleBox(var1);
         double var3 = var2 == null ? Math.sqrt(var0.distanceToSqr(var1)) : distanceToBox(var2, var0.getEyePosition());
         if (var3 > 5.0 && var0.distanceToSqr(var1) > 25.0) {
            return "Подойдите к технике ближе.";
         } else {
            String var5 = seatLabel(var1);
            Object var6 = vehicleOf(var1);
            String var7 = var6 instanceof Entity var8 ? IvfFleet.name(IvfFleet.modelId(var8)) : (ivLoaded() && var6 != null ? FLPVKpzIv.nameOf(var6) : "");
            release(var1);
            if (var1.isPassenger()) {
               return "Не удалось высадить.";
            } else {
               if (var1.distanceToSqr(var0) > 36.0) {
                  var1.teleportTo(var0.serverLevel(), var0.getX(), var0.getY(), var0.getZ(), var1.getYRot(), var1.getXRot());
               }

               String var9 = (var7 != null && !var7.isBlank() ? var7 : "техники") + (var5.isEmpty() ? "" : ", " + var5.toLowerCase(Locale.ROOT));
               FLPVFactionLog.record(
                  FLPVTeams.teamOf(var0), FLPVFactionLog.Kind.CUFF, var0.getGameProfile().getName(), var1.getGameProfile().getName(), "высадил из техники (" + var9 + ")"
               );
               FLPVActionLog.log(var0.getGameProfile().getName(), var1.getGameProfile().getName(), "высадил из техники: " + var9);
               var1.sendSystemMessage(Component.literal("§7[КПЗ] §f" + var0.getGameProfile().getName() + " высадил вас из техники."));
               var0.sendSystemMessage(Component.literal("§7[КПЗ] §fВы высадили §e" + var1.getGameProfile().getName() + "§f."));
               return null;
            }
         }
      }
   }

   public static void release(Entity var0) {
      if (var0 != null && var0.isPassenger()) {
         allowed(() -> {
            boolean var1 = ivLoaded() && IvfFleet.vehicleOf(var0.getVehicle()) == null && FLPVKpzIv.vehicleOf(var0) != null && FLPVKpzIv.unload(var0);
            if (var0.isPassenger()) {
               var0.stopRiding();
            }

            return var1;
         });
      }
   }

   public static boolean refusesSelfDismount(Player var0, Entity var1) {
      if (!(var0 instanceof ServerPlayer var2 && !allowing())) {
         return false;
      } else if (!var2.isAlive() || var2.hasDisconnected() || var2.isChangingDimension()) {
         return false;
      } else if (var1 == null || var1.isRemoved()) {
         return false;
      } else if (!var2.isShiftKeyDown()) {
         return false;
      } else {
         try {
            return FLPVKpz.isCuffed(var2.getUUID());
         } catch (Throwable var4) {
            return false;
         }
      }
   }
}
