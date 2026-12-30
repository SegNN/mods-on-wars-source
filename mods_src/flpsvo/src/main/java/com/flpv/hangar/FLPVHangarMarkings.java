package com.flpv.hangar;

import com.flpv.data.FLPVTeam;
import com.flpv.ivf.IvfFleet;
import com.flpv.ivf.IvfRules;
import com.flpv.keys.FLPVVehicleKeys;
import com.flpv.server.FLPVTeams;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Map.Entry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public final class FLPVHangarMarkings {
   public static final int SIGN_PRICE = 500;
   private static boolean installed;
   private static boolean tried;
   public static final int CAGE_PRICE = 100;

   private FLPVHangarMarkings() {
   }

   static void install() {
      if (!installed && !tried) {
         tried = true;
         installed = IvfFleet.installMarkingHooks(FLPVHangarMarkings::gate, FLPVHangarMarkings::changed);
         if (installed) {
            IvfFleet.installMarkingCharge(FLPVHangarMarkings::charge);
         }

         IvfFleet.installCageCharge(FLPVHangarMarkings::chargeCages);
         IvfFleet.installCageListener(FLPVHangarMarkings::cagesChanged);
      }
   }

   static String chargeCages(ServerPlayer var0, Integer var1) {
      long var2 = 100L * Math.max(0, var1);
      if (var2 <= 0L) {
         return null;
      } else {
         boolean var4 = FLPVHangarLogic.pay(var0, var2, "Навесные экраны на технику: " + var1);
         String var5 = "Не хватает долларов: нужно " + var2 + " $.";
         FLPVHangarSessions.Session var6 = FLPVHangarSessions.get(var0.getUUID());
         if (var6 != null) {
            FLPVHangarNet.sendResult(var0, var4, var4 ? "Экраны навешены за $ " + var2 + "." : var5);
            FLPVHangarNet.sendState(var0, var6);
            return var4 ? null : var5;
         } else if (!var4) {
            return var5;
         } else {
            var0.displayClientMessage(Component.literal("§a[Техника] Экраны навешены за $ " + var2 + "."), true);
            return null;
         }
      }
   }

   static String charge(ServerPlayer var0, Integer var1) {
      long var2 = 500L * Math.max(0, var1);
      String var4 = FLPVHangarLogic.pay(var0, var2, "Знаки на технику: " + var1) ? null : "Не хватает долларов: нужно " + var2 + " $.";
      FLPVHangarSessions.Session var5 = FLPVHangarSessions.get(var0.getUUID());
      if (var5 != null) {
         FLPVHangarNet.sendResult(var0, var4 == null, var4 == null ? "Наклейки сохранены за $ " + var2 + "." : var4);
         FLPVHangarNet.sendState(var0, var5);
      }

      return var4;
   }

   static String gate(ServerPlayer var0, Entity var1) {
      if (!FLPVHangarSessions.isShowroom(var1.getUUID())) {
         FLPVVehicleKeys.Rec var4 = FLPVVehicleKeys.recordOf(var1);
         if (var4 == null) {
            return null;
         } else if ("personal".equals(var4.source)) {
            return var0.getUUID().toString().equals(var4.owner) ? null : "Это чужая личная машина: рисовать на ней может только владелец.";
         } else {
            FLPVTeam var3 = var4.team();
            return var3 != null && var3.isPlayable() && FLPVTeams.teamOf(var0) != var3 ? "Рисовать на технике стороны может только её боец." : null;
         }
      } else {
         FLPVHangarSessions.Session var2 = FLPVHangarSessions.get(var0.getUUID());
         return var2 != null && var2.showroomEntity == var1 && FLPVHangarNet.customizable(var0, var2) != null
            ? null
            : "Рисовать на стенде можно только свою личную машину.";
      }
   }

   static void changed(Entity var0, CompoundTag var1) {
      String var2 = var1 != null && !var1.isEmpty() ? var1.toString() : "";
      FLPVHangarStore.Vehicle var3 = recordOf(var0);
      if (var3 != null && !var2.equals(var3.fix().markings)) {
         var3.markings = var2;
         FLPVHangarStore.save();
      }
   }

   static void cagesChanged(Entity var0, CompoundTag var1) {
      FLPVHangarStore.Vehicle var2 = recordOf(var0);
      String var3 = var1 != null && !var1.isEmpty() ? var1.toString() : "";
      if (var2 != null && !var3.equals(var2.cages)) {
         var2.cages = var3;
         FLPVHangarStore.save();
      }
   }

   private static FLPVHangarStore.Vehicle recordOf(Entity var0) {
      FLPVHangarStore.Vehicle var1 = null;
      FLPVHangarSessions.Session var2 = FLPVHangarSessions.sessionOfShowroom(var0);
      if (var2 != null) {
         ServerPlayer var3 = var0.getServer() == null ? null : var0.getServer().getPlayerList().getPlayer(var2.player);
         if (var3 != null) {
            var1 = FLPVHangarNet.customizable(var3, var2);
         }
      } else {
         Entry var4 = FLPVHangarStore.personalByEntity(var0.getUUID().toString());
         if (var4 != null) {
            var1 = (FLPVHangarStore.Vehicle)var4.getValue();
         }
      }

      return var1;
   }

   private static String cagesOf(FLPVHangarStore.Vehicle var0) {
      if (var0.cages == null) {
         var0.cages = "";
         if (!var0.fix().nbt.isEmpty()) {
            try {
               CompoundTag var1 = TagParser.parseTag(var0.nbt).getCompound("IvfCages");
               if (!var1.isEmpty()) {
                  var0.cages = var1.toString();
               }
            } catch (CommandSyntaxException var2) {
            }
         }
      }

      return var0.cages;
   }

   static boolean takeOf(Entity var0, FLPVHangarStore.Vehicle var1) {
      String var2 = IvfFleet.markings(var0);
      String var3 = IvfFleet.cages(var0);
      boolean var4 = false;
      if (var2 != null && !var2.equals(var1.fix().markings)) {
         var1.markings = var2;
         var4 = true;
      }

      if (var3 != null && !var3.equals(var1.cages)) {
         var1.cages = var3;
         var4 = true;
      }

      return var4;
   }

   static void putOn(FLPVHangarVehicles.Live var0, FLPVHangarStore.Vehicle var1) {
      if (var0 != null && var0.ivf() && var0.entity() != null) {
         if (!var1.fix().markings.isEmpty()) {
            IvfFleet.setMarkings(var0.entity(), var1.markings);
         }

         String var2 = cagesOf(var1);
         String var3 = IvfFleet.cages(var0.entity());
         if (var3 != null && !var3.equals(var2)) {
            IvfFleet.setCages(var0.entity(), var2);
         }
      }
   }

   static void showOnStand(FLPVHangarSessions.Session var0, FLPVHangarStore.Vehicle var1) {
      if (var0.showroomEntity != null && var1 != null) {
         if (!var1.fix().markings.isEmpty()) {
            IvfFleet.setMarkings(var0.showroomEntity, var1.markings);
         }

         if (!cagesOf(var1).isEmpty()) {
            IvfFleet.setCages(var0.showroomEntity, var1.cages);
         }
      }
   }

   static String openOnStand(ServerPlayer var0, FLPVHangarSessions.Session var1, FLPVHangarStore.Vehicle var2) {
      if (var2 == null) {
         return "Знаки рисуют на своей машине, которая стоит в ангаре.";
      } else if (!IvfRules.isIvfRegistry(var2.registry)) {
         return "Знаки можно рисовать только на технике IVF.";
      } else if (var1.showroomEntity != null && !var1.showroomEntity.isRemoved()) {
         install();
         String var3 = IvfFleet.openMarkingEditor(var0, var1.showroomEntity);
         if (var3 == null) {
            return null;
         } else if ("no-markings".equals(var3)) {
            return "Установленный IVF не умеет рисовать знаки: нужна новая версия.";
         } else {
            return var3.startsWith("message.") ? "Эту машину сейчас нельзя разрисовать." : var3;
         }
      } else {
         return "Машины нет на стенде.";
      }
   }

   static String openCagesOnStand(ServerPlayer var0, FLPVHangarSessions.Session var1, FLPVHangarStore.Vehicle var2) {
      if (var2 == null) {
         return "Сетки и решётки вешают на свою машину, которая стоит в ангаре.";
      } else if (!IvfRules.isIvfRegistry(var2.registry)) {
         return "Сетки и решётки вешают только на технику IVF.";
      } else if (var1.showroomEntity != null && !var1.showroomEntity.isRemoved()) {
         install();
         String var3 = IvfFleet.openCageEditor(var0, var1.showroomEntity);
         if (var3 == null) {
            return null;
         } else if ("no-markings".equals(var3)) {
            return "Установленный IVF не умеет вешать экраны: нужна новая версия.";
         } else {
            return var3.startsWith("message.") ? "На эту машину сетки и решётки не вешаются." : var3;
         }
      } else {
         return "Машины нет на стенде.";
      }
   }
}
