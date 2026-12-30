package com.flpv.hangar;

import com.flpv.FLPV;
import com.flpv.apps.FLPVBank;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVStructures;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVBattleCoins;
import com.flpv.economy.FLPVMaterials;
import com.flpv.economy.FLPVPriceBook;
import com.flpv.economy.FLPVResearch;
import com.flpv.economy.FLPVTreasury;
import com.flpv.economy.FLPVTreasuryLog;
import com.flpv.exam.FLPVExams;
import com.flpv.ivf.IvfFleet;
import com.flpv.ivf.IvfRules;
import com.flpv.keys.FLPVTrophies;
import com.flpv.keys.FLPVVehicleKeys;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.server.FLPVBuild;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVLicenceGates;
import com.flpv.server.FLPVPosts;
import com.flpv.server.FLPVRental;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.FLPVVehicleTerminalManager;
import com.flpv.server.FLPVWipeLaunch;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogTypes;
import com.flpv.ugon.FLPVUgonka;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVHangarLogic {
   private static long lastWatch;
   public static final String UNIT_TAKE_RANK = "#3";
   public static final String BUY_RANK = "#3";
   public static final double SELL_DOLLARS = 0.7;
   public static final double SELL_MATERIALS = 0.5;
   public static final String TEMP_TEXT = "Машина с перебитыми номерами: её нельзя продать и ставить обвесы. Красить и рисовать можно.";
   public static final long SSO_FREE_GRAFFITI_MS = 2592000000L;
   public static final String GRAFFITI_IVF_TEXT = "Рисунки на этой технике недоступны.";
   public static boolean STRICT_PADS = false;
   private static final Map<UUID, Long> REFUSAL_LOG = new ConcurrentHashMap<>();
   private static final Set<String> LOST = ConcurrentHashMap.newKeySet();
   private static boolean lostLoaded;
   private static final Map<String, Integer> MISSING = new ConcurrentHashMap<>();
   private static final int MISSING_CHECKS = 3;

   private FLPVHangarLogic() {
   }

   public static String buyRank(FLPVHangarCatalog.Model var0) {
      String var1 = var0 != null && var0.minRank() != null ? var0.minRank() : "";
      return !var1.isBlank() && FLPVVehicleTerminalManager.parseRank(var1) > FLPVVehicleTerminalManager.parseRank("#3") ? var1 : "#3";
   }

   private static String buyRefusal(ServerPlayer var0, FLPVHangarCatalog.Model var1) {
      String var2 = buyRank(var1);
      if (!rankOk(var0, var2)) {
         return "Купить эту машину можно со звания: " + rankName(var2) + ". Раньше её не выгнать из ангара.";
      } else {
         String var3 = FLPVVehicleClass.check(var0, var1.registry(), var1.sub());
         if (var3 != null) {
            return var3;
         } else {
            String var4 = FLPVLicenceGates.driverRefusal(var0, var1.registry(), var1.sub());
            return var4 == null ? null : var4 + ": без этого машину не выгнать из ангара.";
         }
      }
   }

   private static boolean rankOk(ServerPlayer var0, String var1) {
      if (var0.hasPermissions(2) || FLPVOrgs.noLimits(var0.getUUID()) || FLPVWipeLaunch.open()) {
         return true;
      } else if (var1 == null || var1.isBlank()) {
         return true;
      } else if (FLPVPosts.highPost(var0.getUUID())) {
         return true;
      } else {
         int var2 = FLPVVehicleTerminalManager.parseRank(var1);
         int var3 = FLPVLevels.getRankIndex(FLPVLevels.getLevel(var0.getUUID()));
         return var3 >= var2;
      }
   }

   public static String rankName(String var0) {
      return var0 != null && !var0.isBlank() ? FLPVLevels.getRankNameForIndex(FLPVVehicleTerminalManager.parseRank(var0)) : "";
   }

   public static boolean rankReached(ServerPlayer var0, String var1) {
      return rankOk(var0, var1);
   }

   public static int wallet(ServerPlayer var0) {
      FLPVUserDataManager.UserData var1 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      return var1 == null ? 0 : var1.dollars;
   }

   static boolean pay(ServerPlayer var0, long var1, String var3) {
      FLPVUserDataManager.UserData var4 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      if (var4 != null && var4.dollars >= var1) {
         FLPVBank.note(var0.getGameProfile().getName(), var3);
         var4.dollars -= (int)var1;
         FLPVUserDataManager.saveUserData(var0.getUUID(), var4);
         FLPVUserDataManager.triggerSync(var0);
         return true;
      } else {
         return false;
      }
   }

   private static boolean refund(ServerPlayer var0, long var1, String var3) {
      FLPVUserDataManager.UserData var4 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      if (var4 == null) {
         return false;
      } else {
         FLPVBank.note(var0.getGameProfile().getName(), var3);
         var4.dollars = (int)Math.min(2147483647L, var4.dollars + var1);
         FLPVUserDataManager.saveUserData(var0.getUUID(), var4);
         FLPVUserDataManager.triggerSync(var0);
         return true;
      }
   }

   public static String buy(ServerPlayer var0, FLPVTeam var1, String var2, String var3) {
      FLPVTeam var4 = FLPVHangarCatalog.sideOf(var0.getUUID(), var1, var2, var3);
      FLPVHangarCatalog.Model var5 = FLPVHangarCatalog.find(var4, var2, var3);
      if (var5 == null) {
         return "Такой техники нет в каталоге.";
      } else if (!FLPVHangarCatalog.personalAllowed(var4, var5.registry(), var5.sub())) {
         return "Эту технику нельзя купить в личный ангар вашей стороны.";
      } else {
         String var6 = FLPVHangarCatalog.purchaseProblem(var0, var5.sub());
         if (var6 != null) {
            return var6;
         } else if (FLPVHangarStore.ownsModel(var0.getUUID(), var5.registry(), var5.sub())) {
            return "Эта машина уже есть в вашем ангаре.";
         } else if (!FLPVResearch.vehicleUnlocked(var0, var1, var5.registry(), var5.sub())) {
            return "Эту модель фракция ещё не изучила: личную технику можно купить только из изученных (КПК, Фракции, Прокачка).";
         } else {
            String var7 = buyRefusal(var0, var5);
            if (var7 != null) {
               return var7;
            } else {
               synchronized (FLPVHangarLogic.class) {
                  if (wallet(var0) < var5.personalDollars()) {
                     return "Не хватает долларов: нужно " + var5.personalDollars() + " $.";
                  }

                  if (FLPVMaterials.get(var0) < var5.personalMaterials()) {
                     return "Не хватает ваших трофеев: нужно " + var5.personalMaterials() + ".";
                  }

                  pay(var0, var5.personalDollars(), "Покупка техники: " + var5.name());
                  FLPVMaterials.take(var0, var5.personalMaterials());
                  FLPVMaterials.sync(var0);
               }

               FLPVHangarStore.addPersonal(var0.getUUID(), var5.registry(), var5.sub(), var5.name(), "");
               FLPVActionLog.log(
                  FLPVLogTypes.Type.HANGAR_BUY,
                  var0.getGameProfile().getName(),
                  "Ангар",
                  var0.getGameProfile().getName()
                     + " купил в личный ангар «"
                     + var5.name()
                     + "» ("
                     + var1.label()
                     + "): "
                     + var5.personalDollars()
                     + " $ и "
                     + var5.personalMaterials()
                     + " троф. Машина привязана к владельцу.",
                  -var5.personalDollars(),
                  "$"
               );
               return null;
            }
         }
      }
   }

   public static long[] sellPrice(FLPVTeam var0, FLPVHangarStore.Vehicle var1) {
      if (var1 != null && !var1.donate && FLPVHangarCatalog.isHangarVehicle(var1.registry)) {
         FLPVHangarCatalog.Model var2 = FLPVHangarCatalog.findAny(var0, var1.registry, var1.sub);
         return var2 == null ? null : new long[]{Math.round(var2.personalDollars() * 0.7), Math.round(var2.personalMaterials() * 0.5)};
      } else {
         return null;
      }
   }

   public static String sell(ServerPlayer var0, String var1) {
      FLPVTeam var2 = FLPVTeams.teamOf(var0);
      long[] var3;
      String var4;
      synchronized (FLPVHangarLogic.class) {
         FLPVHangarStore.Vehicle var6 = FLPVHangarStore.findPersonal(var0.getUUID(), var1);
         if (var6 == null) {
            return "Такой машины нет в вашем ангаре.";
         }

         if (!"IN_HANGAR".equals(var6.status)) {
            return "Продать можно только технику, которая стоит в ангаре.";
         }

         if (var6.donate) {
            return "Донатную технику продать нельзя.";
         }

         if (var6.temporary()) {
            return "Машина с перебитыми номерами: её нельзя продать и ставить обвесы. Красить и рисовать можно.";
         }

         if (FLPVHangarSessions.inSession(var0.getUUID())) {
            return "Сначала закройте ангар.";
         }

         var3 = sellPrice(var2.isPlayable() ? var2 : FLPVTeam.RED, var6);
         if (var3 == null && var2.isPlayable()) {
            var3 = sellPrice(var2 == FLPVTeam.RED ? FLPVTeam.BLUE : FLPVTeam.RED, var6);
         }

         if (var3 == null) {
            return "Эту машину продать нельзя: её нет в каталоге.";
         }

         var4 = var6.name;
         if (!FLPVHangarStore.removePersonal(var0.getUUID(), var1)) {
            return "Такой машины нет в вашем ангаре.";
         }
      }

      refund(var0, var3[0], "Продажа техники: " + var4);
      int var9 = FLPVMaterials.add(var0, (int)Math.min(2147483647L, var3[1]));
      FLPVMaterials.sync(var0);
      FLPVActionLog.log(
         FLPVLogTypes.Type.HANGAR_SELL,
         var0.getGameProfile().getName(),
         "Ангар",
         var0.getGameProfile().getName() + " продал из личного ангара «" + var4 + "»: получил " + var3[0] + " $ и " + var3[1] + " троф.",
         var3[0],
         "$"
      );
      return null;
   }

   public static String research(ServerPlayer var0, FLPVTeam var1, String var2, String var3) {
      if (!FLPVBank.treasuryControl(var0)) {
         return "Изучать технику для фракции может только лидер.";
      } else {
         FLPVHangarCatalog.Model var4 = FLPVHangarCatalog.find(var1, var2, var3);
         if (var4 == null) {
            return "Такой техники нет в каталоге.";
         } else if (FLPVHangarStore.researched(var1, var4.registry(), var4.sub())) {
            return "Эта модель уже изучена.";
         } else {
            synchronized (FLPVHangarLogic.class) {
               if (FLPVTreasury.dollars(var1) < var4.researchDollars()) {
                  return "В казне не хватает долларов: нужно " + var4.researchDollars() + " $.";
               }

               FLPVTreasury.takeDollars(var1, var4.researchDollars());
               FLPVHangarStore.research(var1, var4.registry(), var4.sub());
            }

            FLPVTreasuryLog.record(
               var1, 0, FLPVTreasuryLog.Kind.SPEND, var0.getGameProfile().getName(), -var4.researchDollars(), 0, "изучение техники: " + var4.name()
            );
            FLPVTreasury.syncTeam(var0.server, var1);
            return null;
         }
      }
   }

   private static String funds(ServerPlayer var0, FLPVHangarSessions.Session var1, long var2, long var4) {
      if (var1.payFaction) {
         if (!FLPVBank.treasuryControl(var0)) {
            return "Тратить казну фракции может только лидер.";
         }

         if (FLPVTreasury.dollars(var1.side) < var2) {
            return "В казне не хватает долларов: нужно " + var2 + " $.";
         }

         if (FLPVMaterials.faction(var1.side) < var4) {
            return "В фонде стороны не хватает трофеев: нужно " + var4 + ".";
         }
      } else {
         if (wallet(var0) < var2) {
            return "Не хватает долларов: нужно " + var2 + " $.";
         }

         if (FLPVMaterials.get(var0) < var4) {
            return "Не хватает ваших трофеев: нужно " + var4 + ".";
         }
      }

      return null;
   }

   private static String charge(ServerPlayer var0, FLPVHangarSessions.Session var1, long var2, long var4, String var6) {
      if (var2 <= 0L && var4 <= 0L) {
         return null;
      } else {
         synchronized (FLPVHangarLogic.class) {
            String var8 = funds(var0, var1, var2, var4);
            if (var8 != null) {
               return var8;
            }

            if (var1.payFaction) {
               FLPVTreasury.takeDollars(var1.side, var2);
               FLPVMaterials.takeFaction(var1.side, (int)var4);
            } else {
               pay(var0, var2, "Вызов техники: " + var6);
               FLPVMaterials.take(var0, (int)var4);
            }
         }

         if (var1.payFaction) {
            FLPVTreasuryLog.record(var1.side, 0, FLPVTreasuryLog.Kind.SPEND, var0.getGameProfile().getName(), -var2, (int)(-var4), "вызов техники: " + var6);
            FLPVTreasury.syncTeam(var0.server, var1.side);
         }

         return null;
      }
   }

   private static void refundCharge(ServerPlayer var0, FLPVHangarSessions.Session var1, long var2, long var4, String var6) {
      if (var2 > 0L || var4 > 0L) {
         if (var1.payFaction) {
            FLPVTreasury.addDollars(var1.side, var2);
            FLPVMaterials.addFaction(var1.side, (int)var4);
            FLPVTreasury.syncTeam(var0.server, var1.side);
         } else {
            refund(var0, var2, "Возврат: " + var6);
            FLPVMaterials.add(var0, (int)var4);
         }
      }
   }

   private static long basePrice(FLPVTeam var0, FLPVHangarStore.Vehicle var1) {
      FLPVHangarCatalog.Model var2 = FLPVHangarCatalog.findAny(var0, var1.registry, "");
      if (var2 == null) {
         var2 = FLPVHangarCatalog.findAny(var0, var1.registry, var1.sub);
      }

      return var2 == null ? 10000L : var2.personalDollars();
   }

   public static long skinPrice(FLPVTeam var0, FLPVHangarStore.Vehicle var1) {
      return Math.max(1L, FLPVPriceBook.scale(FLPVHangar.config().skinDollars));
   }

   public static long kitPrice(FLPVTeam var0, FLPVHangarStore.Vehicle var1) {
      FLPVHangar.Config var2 = FLPVHangar.config();
      return Math.max(FLPVPriceBook.scale(var2.kitMinDollars), Math.round(basePrice(var0, var1) * var2.kitPriceFactor));
   }

   public static long kitPrice(FLPVTeam var0, FLPVHangarStore.Vehicle var1, String var2) {
      Map var3 = FLPVHangar.config().kitFixedDollars;
      Integer var4 = var3 != null && var2.startsWith("ivf|") ? (Integer)var3.get(var2.substring(4)) : null;
      return var4 != null ? Math.max(1, var4) : kitPrice(var0, var1);
   }

   public static String currentSkin(FLPVHangarStore.Vehicle var0) {
      var0.fix();
      if (!IvfRules.isIvfRegistry(var0.registry)) {
         return var0.sub;
      } else if (!var0.paint.isEmpty()) {
         return var0.paint;
      } else {
         List var1 = FLPVHangarCustom.skins(var0.registry, var0.sub);
         return var1.isEmpty() ? "" : ((FLPVHangarCustom.Skin)var1.get(0)).sub();
      }
   }

   public static boolean skinOwned(FLPVHangarStore.Vehicle var0, String var1) {
      var0.fix();
      List var2 = FLPVHangarCustom.skins(var0.registry, var0.sub);
      return !var2.isEmpty() && ((FLPVHangarCustom.Skin)var2.get(0)).sub().equals(var1) ? true : var0.subsOwned.contains(var1);
   }

   public static String chooseSkin(ServerPlayer var0, FLPVTeam var1, FLPVHangarStore.Vehicle var2, String var3) {
      if (!"IN_HANGAR".equals(var2.status)) {
         return "Перекрашивать можно только машину, которая стоит в ангаре.";
      } else {
         boolean var4 = false;

         for (FLPVHangarCustom.Skin var6 : FLPVHangarCustom.skins(var2.registry, var2.sub)) {
            if (var6.sub().equals(var3)) {
               var4 = true;
            }
         }

         if (!var4) {
            return "У этой машины нет такой окраски.";
         } else {
            var2.fix();
            if (!skinOwned(var2, var3)) {
               long var7 = skinPrice(var1, var2);
               if (!pay(var0, var7, "Окраска техники: " + var2.name)) {
                  return "Не хватает долларов: нужно " + var7 + " $.";
               }

               var2.subsOwned.add(var3);
               FLPVActionLog.log(
                  FLPVLogTypes.Type.HANGAR_PAINT,
                  var0.getGameProfile().getName(),
                  "Ангар",
                  var0.getGameProfile().getName() + " купил окраску «" + var3 + "» для «" + var2.name + "» за " + var7 + " $.",
                  -var7,
                  "$"
               );
            }

            if (IvfRules.isIvfRegistry(var2.registry)) {
               var2.paint = var3;
            } else {
               var2.sub = var3;
            }

            FLPVHangarStore.save();
            return null;
         }
      }
   }

   public static String chooseKit(ServerPlayer var0, FLPVTeam var1, FLPVHangarStore.Vehicle var2, String var3) {
      if (var2.temporary()) {
         return "Машина с перебитыми номерами: её нельзя продать и ставить обвесы. Красить и рисовать можно.";
      } else if (!"IN_HANGAR".equals(var2.status)) {
         return "Обвесы ставят только на машину в ангаре.";
      } else {
         boolean var4 = false;

         for (FLPVHangarCustom.Kit var6 : FLPVHangarCustom.kits(var2.registry, var2.sub)) {
            if (var6.key().equals(var3)) {
               var4 = true;
            }
         }

         if (!var4) {
            return "Этот обвес не подходит к машине.";
         } else {
            var2.fix();
            if (!var2.kitsOwned.contains(var3)) {
               long var7 = kitPrice(var1, var2, var3);
               if (!pay(var0, var7, "Обвес техники: " + var2.name)) {
                  return "Не хватает долларов: нужно " + var7 + " $.";
               }

               var2.kitsOwned.add(var3);
               var2.kitsActive.add(var3);
               FLPVActionLog.log(
                  FLPVLogTypes.Type.HANGAR_TUNE,
                  var0.getGameProfile().getName(),
                  "Ангар",
                  var0.getGameProfile().getName() + " купил обвес «" + var3 + "» для «" + var2.name + "» за " + var7 + " $.",
                  -var7,
                  "$"
               );
            } else if (var2.kitsActive.contains(var3)) {
               var2.kitsActive.remove(var3);
            } else {
               var2.kitsActive.add(var3);
            }

            FLPVHangarStore.save();
            return null;
         }
      }
   }

   public static int coins(ServerPlayer var0) {
      FLPVUserDataManager.UserData var1 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      return var1 == null ? 0 : var1.coins;
   }

   public static boolean graffitiFree(ServerPlayer var0) {
      if (!FLPVOrgs.ssoMember(var0.getUUID())) {
         return false;
      } else {
         FLPVUserDataManager.UserData var1 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
         return var1 != null && System.currentTimeMillis() - var1.ssoGraffitiAt >= 2592000000L;
      }
   }

   public static int graffitiPrice(ServerPlayer var0) {
      return graffitiFree(var0) ? 0 : FLPVHangar.config().graffitiCoins;
   }

   public static String unlockGraffiti(ServerPlayer var0, FLPVHangarStore.Vehicle var1) {
      if (!graffitiSupported(var1)) {
         return "Рисунки на этой технике недоступны.";
      } else if (var1.graffitiUnlocked) {
         return null;
      } else {
         FLPVUserDataManager.UserData var2 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
         boolean var3 = graffitiFree(var0);
         int var4 = var3 ? 0 : FLPVHangar.config().graffitiCoins;
         if (var2 != null && var2.coins >= var4) {
            if (var4 > 0) {
               String var5 = FLPVUserDataManager.coinSpendRefusal(var0, var2);
               if (var5 != null) {
                  return var5;
               }
            }

            var2.coins -= var4;
            if (var3) {
               var2.ssoGraffitiAt = System.currentTimeMillis();
            }

            FLPVUserDataManager.saveUserData(var0.getUUID(), var2);
            FLPVUserDataManager.triggerSync(var0);
            var1.graffitiUnlocked = true;
            FLPVHangarStore.save();
            FLPVActionLog.log(
               FLPVLogTypes.Type.HANGAR_GRAFFITI,
               var0.getGameProfile().getName(),
               "Ангар",
               var0.getGameProfile().getName() + " открыл граффити для «" + var1.name + "»" + (var3 ? " бесплатно (ССО, раз в месяц)." : " за " + var4 + " FP."),
               var3 ? 0L : -var4,
               "FP"
            );
            return null;
         } else {
            return "Не хватает донат-монет: нужно " + var4 + " FP.";
         }
      }
   }

   public static boolean graffitiSupported(FLPVHangarStore.Vehicle var0) {
      return var0 != null;
   }

   public static String saveGraffiti(FLPVHangarStore.Vehicle var0, byte[] var1) {
      if (!graffitiSupported(var0)) {
         return "Рисунки на этой технике недоступны.";
      } else if (!var0.graffitiUnlocked) {
         return "Рисование на этой машине не открыто.";
      } else if (!"IN_HANGAR".equals(var0.status)) {
         return "Рисовать можно на машине, которая стоит в ангаре.";
      } else {
         String var2 = FLPVHangarGraffiti.save(var0.id, var1);
         if (var2 != null) {
            return var2;
         } else {
            var0.graffiti = var0.id;
            FLPVHangarStore.save();
            return null;
         }
      }
   }

   public static void clearGraffiti(FLPVHangarStore.Vehicle var0) {
      FLPVHangarGraffiti.delete(var0.id);
      var0.graffiti = "";
      FLPVHangarStore.save();
   }

   public static String padProblem(ServerLevel var0, ServerPlayer var1, double var2, double var4, double var6, double[] var8) {
      return padProblem(var0, var1, var2, var4, var6, var8, Float.NaN);
   }

   public static String padProblem(ServerLevel var0, ServerPlayer var1, double var2, double var4, double var6, double[] var8, float var9) {
      return !STRICT_PADS ? null : padProblemStrict(var0, var1, var2, var4, var6, var8, var9);
   }

   private static String padProblemStrict(ServerLevel var0, ServerPlayer var1, double var2, double var4, double var6, double[] var8, float var9) {
      int var10 = (int)Math.floor(var2);
      int var11 = (int)Math.floor(var6);
      int var12 = (int)Math.floor(var4 + 0.5);
      BlockPos var13 = null;

      for (int var14 = var12; var14 >= var12 - 2; var14--) {
         BlockPos var15 = new BlockPos(var10, var14, var11);
         BlockState var16 = var0.getBlockState(var15);
         if (!var16.isAir() && !var16.liquid() && !var16.getCollisionShape(var0, var15).isEmpty()) {
            var13 = var15;
            break;
         }
      }

      if (var13 == null) {
         BlockPos var44 = new BlockPos(var10, var12 - 1, var11);
         return "Для выезда нужна твёрдая поверхность у терминала (под точкой " + at(var44) + " стоит " + blockId(var0.getBlockState(var44)) + ").";
      } else {
         double var43 = Math.max(0.75, var8[0]);
         double var45 = Math.max(0.75, var8[2]);
         double var18 = Math.toRadians(Float.isNaN(var9) ? 0.0 : var9);
         double var20 = Math.abs(Math.cos(var18));
         double var22 = Math.abs(Math.sin(var18));
         double var24 = Math.max(1.55, (var20 * var43 + var22 * var45) / 2.0 + 0.15);
         double var26 = Math.max(1.55, (var22 * var43 + var20 * var45) / 2.0 + 0.15);
         double var28 = Math.max(var4, var13.getY() + 1.35);
         double var30 = var28 + 0.1;
         double var32 = var30 + Math.max(2.3, var8[1]);
         AABB var34 = new AABB(var2 - var24, var30, var6 - var26, var2 + var24, var32, var6 + var26);

         for (BlockPos var36 : BlockPos.betweenClosed(
            BlockPos.containing(var34.minX, var34.minY, var34.minZ), BlockPos.containing(var34.maxX, var34.maxY, var34.maxZ)
         )) {
            BlockState var37 = var0.getBlockState(var36);
            if (!var37.isAir()) {
               VoxelShape var38 = var37.getCollisionShape(var0, var36);
               if (!var38.isEmpty()) {
                  for (AABB var40 : var38.toAabbs()) {
                     if (var40.move(var36).intersects(var34)) {
                        return "Площадка выезда перекрыта блоками: " + blockId(var37) + " на " + at(var36) + ".";
                     }
                  }
               }
            }
         }

         AABB var46 = new AABB(var2 - var24, var28 - 0.35, var6 - var26, var2 + var24, var32, var6 + var26);
         Entity var47 = null;
         double var48 = Double.MAX_VALUE;

         for (Entity var50 : var0.getEntities(var1, var46, FLPVHangarLogic::blocksSpawn)) {
            double var41 = var50.position().distanceToSqr(var2, var4, var6);
            if (var41 < var48) {
               var48 = var41;
               var47 = var50;
            }
         }

         return var47 != null
            ? "Площадка выезда занята: "
               + describe(var47)
               + " в "
               + String.format(Locale.ROOT, "%.1f", Math.sqrt(var48))
               + " блоках ("
               + at(var47.blockPosition())
               + ")."
            : null;
      }
   }

   public static boolean blocksPad(Entity var0) {
      if (var0 == null || !var0.isAlive() || var0 instanceof Projectile) {
         return false;
      } else if (isDisplayOnly(var0)) {
         return false;
      } else {
         try {
            if (IvfFleet.isIvfVehicle(var0)) {
               return true;
            }
         } catch (Throwable var3) {
         }

         if (!"BuilderEntityExisting".equals(var0.getClass().getSimpleName())) {
            return false;
         } else {
            try {
               return !FLPVHangarIv.isNonVehicle(var0);
            } catch (Throwable var2) {
               return true;
            }
         }
      }
   }

   private static boolean blocksSpawn(Entity var0) {
      if (blocksPad(var0)) {
         return true;
      } else if (var0 == null || !var0.isAlive() || var0.isSpectator() || var0 instanceof Projectile || var0 instanceof Player) {
         return false;
      } else {
         return var0.canBeCollidedWith() && !isDisplayOnly(var0) ? !var0.getClass().getSimpleName().startsWith("BuilderEntity") : false;
      }
   }

   private static boolean isDisplayOnly(Entity var0) {
      try {
         if (IvfFleet.isExhibit(var0)) {
            return true;
         }
      } catch (Throwable var2) {
      }

      return FLPVHangarSessions.isShowroom(var0.getUUID());
   }

   private static String describe(Entity var0) {
      try {
         if (IvfFleet.isIvfVehicle(var0)) {
            return "IVF " + IvfFleet.modelId(var0);
         }
      } catch (Throwable var2) {
      }

      return var0.getName().getString() + " [" + BuiltInRegistries.ENTITY_TYPE.getKey(var0.getType()) + "]";
   }

   private static String blockId(BlockState var0) {
      return String.valueOf(BuiltInRegistries.BLOCK.getKey(var0.getBlock()));
   }

   private static String at(BlockPos var0) {
      return var0.getX() + " " + var0.getY() + " " + var0.getZ();
   }

   public static String spawnFailure(ServerLevel var0, double var1, double var3, double var5) {
      return spawnFailure(var0, var1, var3, var5, null, Float.NaN);
   }

   public static String spawnFailure(ServerLevel var0, double var1, double var3, double var5, double[] var7, float var8) {
      double var9 = 1.5;
      double var11 = 1.5;
      double var13 = 2.3;
      if (var7 != null && var7.length >= 3) {
         double var15 = Math.toRadians(Float.isNaN(var8) ? 0.0 : var8);
         double var17 = Math.abs(Math.cos(var15));
         double var19 = Math.abs(Math.sin(var15));
         var9 = Math.max(1.5, (var17 * var7[0] + var19 * var7[2]) / 2.0);
         var11 = Math.max(1.5, (var19 * var7[0] + var17 * var7[2]) / 2.0);
         var13 = Math.max(2.3, var7[1]);
      }

      AABB var21 = new AABB(var1 - var9, var3 + 0.1, var5 - var11, var1 + var9, var3 + 0.1 + var13, var5 + var11);

      for (BlockPos var23 : BlockPos.betweenClosed(
         BlockPos.containing(var21.minX, var21.minY, var21.minZ), BlockPos.containing(var21.maxX, var21.maxY, var21.maxZ)
      )) {
         BlockState var18 = var0.getBlockState(var23);
         if (!var18.isAir()) {
            for (AABB var20 : var18.getCollisionShape(var0, var23).toAabbs()) {
               if (var20.move(var23).intersects(var21)) {
                  return "мешает блок " + blockId(var18) + " на " + at(var23) + ".";
               }
            }
         }
      }

      Iterator var22 = var0.getEntities((Entity)null, var21, var0x -> var0x.isAlive() && !var0x.isSpectator() && var0x.canBeCollidedWith()).iterator();
      if (var22.hasNext()) {
         Entity var24 = (Entity)var22.next();
         return "мешает " + describe(var24) + " (" + at(var24.blockPosition()) + ").";
      } else {
         return "";
      }
   }

   public static void logRefusal(ServerPlayer var0, String var1) {
      if (var0 != null) {
         long var2 = System.currentTimeMillis();
         Long var4 = REFUSAL_LOG.get(var0.getUUID());
         if (var4 == null || var2 - var4 >= 5000L) {
            REFUSAL_LOG.put(var0.getUUID(), var2);
            FLPV.LOGGER.warn("[Ангар] отказ в выдаче техники игроку {}: {}", var0.getGameProfile().getName(), var1);
         }
      }
   }

   private static String refuse(ServerPlayer var0, String var1) {
      logRefusal(var0, var1);
      return var1;
   }

   private static String reasons(List<String> var0) {
      return var0 != null && !var0.isEmpty()
         ? " " + String.join(" ", var0.subList(0, Math.min(3, var0.size()))) + (var0.size() > 3 ? " (и ещё " + (var0.size() - 3) + ")" : "")
         : "";
   }

   public static int shoveOut(ServerLevel var0, Entity var1, double[] var2) {
      if (var0 != null && var1 != null && var2 != null && var2.length >= 3) {
         double var3 = Math.max(0.75, var2[0] / 2.0) + 0.5;
         double var5 = Math.max(0.75, var2[2] / 2.0) + 0.5;
         double var7 = var1.getX();
         double var9 = var1.getZ();
         AABB var11 = new AABB(var7 - var3, var1.getY() - 0.5, var9 - var5, var7 + var3, var1.getY() + var2[1] + 0.5, var9 + var5);
         int var12 = 0;

         for (Entity var14 : var0.getEntities(var1, var11, var0x -> var0x.isAlive() && !(var0x instanceof Projectile) && !blocksPad(var0x))) {
            if (!var14.isPassenger() && var14.getVehicle() == null && !var14.isSpectator()) {
               double var15 = var14.getX() - var7;
               double var17 = var14.getZ() - var9;
               double var19 = Math.sqrt(var15 * var15 + var17 * var17);
               if (var19 < 0.05) {
                  var15 = 1.0;
                  var17 = 0.0;
                  var19 = 1.0;
               }

               double var21 = var15 / var19;
               double var23 = var17 / var19;
               double var25 = var21 == 0.0 ? Double.MAX_VALUE : var3 / Math.abs(var21);
               double var27 = var23 == 0.0 ? Double.MAX_VALUE : var5 / Math.abs(var23);
               double var29 = Math.min(var25, var27) + 1.2;
               double var31 = var7 + var21 * var29;
               double var33 = var9 + var23 * var29;
               double var35 = freeY(var0, var31, var1.getY(), var33);
               if (var14 instanceof ServerPlayer var37) {
                  var37.teleportTo(var0, var31, var35, var33, var37.getYRot(), var37.getXRot());
                  var37.displayClientMessage(Component.literal("§e[Завод] Вас сдвинули: здесь появилась техника."), true);
               } else {
                  var14.teleportTo(var31, var35, var33);
               }

               var12++;
            }
         }

         return var12;
      } else {
         return 0;
      }
   }

   private static double freeY(ServerLevel var0, double var1, double var3, double var5) {
      int var7 = (int)Math.floor(var1);
      int var8 = (int)Math.floor(var5);
      int var9 = (int)Math.floor(var3) + 3;

      for (int var10 = var9; var10 >= (int)Math.floor(var3) - 4; var10--) {
         BlockPos var11 = new BlockPos(var7, var10, var8);
         BlockState var12 = var0.getBlockState(var11);
         if (!var12.isAir()
            && !var12.liquid()
            && !var12.getCollisionShape(var0, var11).isEmpty()
            && var0.getBlockState(var11.above()).getCollisionShape(var0, var11.above()).isEmpty()
            && var0.getBlockState(var11.above(2)).getCollisionShape(var0, var11.above(2)).isEmpty()) {
            return var10 + 1.0;
         }
      }

      return var3 + 1.0;
   }

   public static String driveOut(ServerPlayer var0, FLPVHangarSessions.Session var1, String var2) {
      long var6 = 0L;
      long var8 = 0L;
      byte var10 = 0;
      FLPVHangarStore.Vehicle var11 = null;
      FLPVHangarStore.Vehicle var12 = null;
      FLPVRanks.Subdivision var13 = null;
      Object var14 = List.of();
      String var3;
      String var4;
      String var5;
      if (var2.startsWith("p:")) {
         var11 = FLPVHangarStore.findPersonal(var0.getUUID(), var2.substring(2));
         if (var11 == null || !FLPVHangarCatalog.isHangarVehicle(var11.registry)) {
            return "Такой машины нет в вашем ангаре.";
         }

         if ("OUT".equals(var11.status)) {
            return "Эта машина сейчас на карте. Завезите её обратно или дождитесь, пока её уничтожат.";
         }

         if ("DESTROYED".equals(var11.status)) {
            long var35 = Math.max(0L, var11.respawnAt - FLPVHangarStore.now());
            return "Машина уничтожена, восстановится в ангаре через " + (var35 / 60000L + 1L) + " мин.";
         }

         String var15 = FLPVVehicleClass.check(var0, var11.registry, var11.sub);
         if (var15 != null) {
            return var15;
         }

         FLPVHangarCatalog.Model var16 = FLPVHangarCatalog.findAny(var1.side, var11.registry, var11.sub);
         if (var16 != null && !rankOk(var0, var16.minRank())) {
            return "Нужно звание: " + rankName(var16.minRank()) + ".";
         }

         String var17 = FLPVLicenceGates.driverRefusal(var0, var11.registry, var11.sub);
         if (var17 != null) {
            return var17 + ".";
         }

         var3 = var11.registry;
         var4 = var11.sub;
         var5 = var11.name;
         var14 = new ArrayList<>(var11.fix().kitsActive);
      } else if (var2.startsWith("s:")) {
         var12 = FLPVHangarStore.findStored(var1.storeKey, var2.substring(2));
         if (var12 == null || !FLPVHangarCatalog.isHangarVehicle(var12.registry)) {
            return "Этой машины уже нет в ангаре фракции.";
         }

         FLPVHangarCatalog.Model var36 = FLPVHangarCatalog.findAny(var1.side, var12.registry, var12.sub);
         if (var36 != null && !rankOk(var0, var36.minRank())) {
            return "Нужно звание: " + rankName(var36.minRank()) + ".";
         }

         String var39 = FLPVVehicleClass.check(var0, var12.registry, var12.sub);
         if (var39 != null) {
            return var39;
         }

         String var42 = FLPVLicenceGates.driverRefusal(var0, var12.registry, var12.sub);
         if (var42 != null) {
            return var42 + ".";
         }

         var3 = var12.registry;
         var4 = var12.sub;
         var5 = var12.name;
      } else {
         if (!var2.startsWith("u:")) {
            if (var2.startsWith("m:")) {
               return "Во фракционном ангаре техника не продаётся: её завозят на машине через зону ангара (радиальное меню — «завезти технику»).";
            }

            return "Неизвестная запись ангара.";
         }

         FLPVRanks.Subdivision var37 = FLPVUnits.getUnit(var0.getUUID());
         if (var37 == null || var37 == FLPVRanks.Subdivision.NONE) {
            return "Вы не состоите в подразделении.";
         }

         if (!rankOk(var0, "#3")) {
            return "Брать технику из ангара подразделения можно со звания: " + rankName("#3") + ".";
         }

         var12 = FLPVHangarStore.findUnitStored(var1.storeKey, var37, var2.substring(2));
         if (var12 == null || !FLPVHangarCatalog.isHangarVehicle(var12.registry)) {
            return "Этой машины уже нет в ангаре подразделения.";
         }

         FLPVHangarCatalog.Model var40 = FLPVHangarCatalog.findAny(var1.side, var12.registry, var12.sub);
         if (var40 != null && !rankOk(var0, var40.minRank())) {
            return "Нужно звание: " + rankName(var40.minRank()) + ".";
         }

         String var43 = FLPVVehicleClass.check(var0, var12.registry, var12.sub);
         if (var43 != null) {
            return var43;
         }

         String var18 = FLPVLicenceGates.driverRefusal(var0, var12.registry, var12.sub);
         if (var18 != null) {
            return var18 + ".";
         }

         var3 = var12.registry;
         var4 = var12.sub;
         var5 = var12.name;
         var13 = var37;
      }

      boolean var38 = FLPVVehicleClass.of(var3, var4) == FLPVVehicleClass.Kind.AIR;
      if (var1.air && !var38) {
         return "В гараже авиации только самолёты и вертолёты.";
      } else if (!var1.air && var38 && !var1.fieldSpot && FLPVGarageTerminals.hasAir(var1.group)) {
         return "Самолёты и вертолёты стоят в гараже авиации.";
      } else {
         ServerLevel var41 = FLPVHangar.levelOf(var0.server, var1.retDim);
         if (var41 == null) {
            return "Мир выезда недоступен.";
         } else if (!FLPVHangarVehicles.available(var3)) {
            return FLPVHangarVehicles.isIvf(var3)
               ? "Мод IVF не загружен: эту технику сейчас нельзя вызвать."
               : "Immersive Vehicles не загружен: эту технику сейчас нельзя вызвать.";
         } else if (FLPVHangarVehicles.isIvf(var3) && !IvfFleet.hasModel(var4)) {
            return "IVF больше не продаёт эту модель.";
         } else {
            double[] var44 = FLPVHangarVehicles.size(var3, var4);
            double var45 = var1.padX;
            double var20 = var1.padY;
            double var22 = var1.padZ;
            float var24 = var1.padYaw;
            if (!var1.fieldSpot && FLPVVehicleClass.of(var3, var4) == FLPVVehicleClass.Kind.AIR && !FLPVAirPads.of(var1.group).isEmpty()) {
               FLPVAirPads.Pad var25 = FLPVAirPads.free(var0, var1.group, var44, var1.retDim, var1.padX, var1.padZ);
               if (var25 == null) {
                  return refuse(var0, "Все площадки авиации заняты: дождитесь, пока одна освободится." + reasons(FLPVAirPads.problems(var0, var1.group, var44)));
               }

               ServerLevel var26 = FLPVHangar.levelOf(var0.server, var25.dim);
               if (var26 == null) {
                  return "Мир площадки авиации недоступен.";
               }

               var41 = var26;
               var45 = var25.x;
               var20 = var25.y;
               var22 = var25.z;
               var24 = var25.yaw;
            }

            FLPVGarageZones.Zone var46 = var1.exitZone >= 0
                  && (FLPVVehicleClass.of(var3, var4) != FLPVVehicleClass.Kind.AIR || FLPVAirPads.of(var1.group).isEmpty())
               ? FLPVGarageZones.get(var1.exitZone)
               : null;
            if (var46 != null && !var46.exitList().isEmpty()) {
               ServerLevel var47 = FLPVHangar.levelOf(var0.server, var46.dim);
               if (var47 == null) {
                  return "Мир зоны ангара недоступен.";
               }

               FLPVGarageZones.Exit var27 = null;
               ArrayList var28 = new ArrayList();

               for (FLPVGarageZones.Exit var30 : var46.exitList()) {
                  String var31 = padProblem(var47, var0, var30.x, var30.y, var30.z, var44, var30.yaw);
                  if (var31 == null) {
                     var27 = var30;
                     break;
                  }

                  var28.add("Точка " + (var28.size() + 1) + ": " + var31);
               }

               if (var27 == null) {
                  return refuse(var0, "Все точки выезда зоны ангара заняты: подождите, пока техника отъедет." + reasons(var28));
               }

               var41 = var47;
               var45 = var27.x;
               var20 = var27.y;
               var22 = var27.z;
               var24 = var27.yaw;
            }

            String var48 = padProblem(var41, var0, var45, var20, var22, var44, var24);
            if (var48 != null) {
               return refuse(var0, var48);
            } else {
               String var49 = charge(var0, var1, var8, var6, var5);
               if (var49 != null) {
                  return var49;
               } else {
                  if (var10 > 0) {
                     FLPVBattleCoins.take(var0, var10);
                  }

                  boolean var50 = var1.payFaction;
                  FLPVHangarSessions.close(var0, true);
                  String var51 = var11 != null ? var11.fix().paint : "";
                  String var52 = var11 != null ? var11.nbt : (var12 != null ? var12.nbt : "");
                  double var53 = Math.max(var20, groundOf(var41, var45, var20, var22) + 1.35);
                  FLPVHangarVehicles.Live var33 = FLPVHangarVehicles.spawn(
                     var41, var0, var3, var4, var51, (List<String>)(var11 != null ? var14 : null), var52, var45, var53, var22, var24, true
                  );

                  for (int var34 = 1; var34 <= 6 && var33 == null && FLPVHangarVehicles.isIvf(var3); var34++) {
                     var33 = FLPVHangarVehicles.spawn(
                        var41, var0, var3, var4, var51, (List<String>)(var11 != null ? var14 : null), var52, var45, var53 + var34, var22, var24, true
                     );
                  }

                  if (var33 == null) {
                     var1.payFaction = var50;
                     refundCharge(var0, var1, var8, var6, var5);
                     if (var10 > 0) {
                        FLPVBattleCoins.refund(var0.getUUID(), var0.getGameProfile().getName(), var10);
                        FLPVBattleCoins.send(var0);
                     }

                     String var55 = spawnFailure(var41, var45, var53, var22, var44, var24);
                     if (var55.isEmpty()) {
                        var55 = "мод вернул пустой результат ("
                           + var3
                           + " "
                           + var4
                           + (var41.hasChunkAt(BlockPos.containing(var45, var20, var22)) ? "" : ", чанк площадки не загружен")
                           + ").";
                     }

                     return refuse(
                        var0,
                        "Не удалось создать технику: "
                           + var55
                           + " Оплата возвращена. Точка "
                           + String.format(Locale.ROOT, "%.1f %.1f %.1f", var45, var20, var22)
                           + "."
                     );
                  } else {
                     if (var11 != null) {
                        FLPVHangarMarkings.putOn(var33, var11);
                        var11.status = "OUT";
                        var11.outEntity = var33.uuidText();
                        var11.parkedAt = 0L;
                        var11.nbt = "";
                        var11.outDim = var41.dimension().location().toString();
                        var11.outX = var45;
                        var11.outY = var20;
                        var11.outZ = var22;
                        FLPVHangarStore.save();
                     }

                     if (var12 != null) {
                        if (var13 != null) {
                           FLPVHangarStore.removeUnitStored(var1.storeKey, var13, var12.id);
                        } else {
                           FLPVHangarStore.removeStored(var1.storeKey, var12.id);
                        }
                     }

                     if (!var33.ivf()) {
                        EntityVehicleF_Physics var54 = FLPVHangarVehicles.ivOf(var33);
                        if (var54 != null) {
                           FLPVServerEvents.VEHICLE_TEAMS.put(var54.uniqueUUID, var1.side);
                        }
                     } else if (var33.entity() != null && var1.side != null && var1.side.isPlayable()) {
                        FLPVServerEvents.VEHICLE_TEAMS.put(var33.entity().getUUID(), var1.side);
                     }

                     if (var33.entity() != null) {
                        FLPVVehicleKeys.calledOut(
                           var33.entity(),
                           var0,
                           var11 != null ? FLPVTeams.teamOf(var0) : var1.side,
                           var11 != null ? "personal" : "faction",
                           var5,
                           var11 != null ? var11.id : ""
                        );
                     }

                     FLPVHangarVehicles.seatDriver(var33, var0);
                     FLPVActionLog.log(
                        FLPVLogTypes.Type.HANGAR_OUT,
                        var0.getGameProfile().getName(),
                        "Ангар",
                        var0.getGameProfile().getName()
                           + " выкатил из ангара «"
                           + var5
                           + "»"
                           + (
                              var8 + var6 > 0L
                                 ? ": " + var8 + " $ и " + var6 + " троф." + (var50 ? " (за счёт казны фракции)." : " (со своего счёта).")
                                 : " бесплатно."
                           ),
                        -var8,
                        "$"
                     );
                     return null;
                  }
               }
            }
         }
      }
   }

   private static double groundOf(ServerLevel var0, double var1, double var3, double var5) {
      int var7 = (int)Math.floor(var1);
      int var8 = (int)Math.floor(var5);
      int var9 = (int)Math.floor(var3 + 0.5);

      for (int var10 = var9; var10 >= var9 - 2; var10--) {
         BlockPos var11 = new BlockPos(var7, var10, var8);
         BlockState var12 = var0.getBlockState(var11);
         if (!var12.isAir() && !var12.liquid() && !var12.getCollisionShape(var0, var11).isEmpty()) {
            return var10;
         }
      }

      return var3 - 1.0;
   }

   private static FLPVBuild.PlacedStructureState terminalNear(ServerPlayer var0, String var1) {
      double var2 = FLPVHangar.config().storeRangeBlocks;
      FLPVBuild.PlacedStructureState var4 = null;
      double var5 = var2 * var2;

      for (FLPVBuild.PlacedStructureState var8 : FLPVBuild.PLACED) {
         if (var8.complete()
            && (var8.structure == FLPVStructures.MAINTENANCE || var8.structure == FLPVStructures.HELIPAD)
            && (var8.team == null || !var8.team.isPlayable() || var8.team.configName().equals(var1))) {
            double var9 = var8.x - var0.getX();
            double var11 = var8.y - var0.getY();
            double var13 = var8.z - var0.getZ();
            double var15 = var9 * var9 + var11 * var11 + var13 * var13;
            if (var15 < var5) {
               var5 = var15;
               var4 = var8;
            }
         }
      }

      return var4;
   }

   private static boolean terminalNearby(ServerPlayer var0, String var1) {
      if (FLPVGarageZones.inside(var0, var1)) {
         return true;
      } else {
         Boolean var2 = FLPVGarageTerminals.hasAir(var1) ? ridesAircraft(var0) : null;
         return (var2 == null || !var2) && terminalNear(var0, var1) != null || FLPVGarageTerminals.near(var0, FLPVHangar.config().storeRangeBlocks, var2);
      }
   }

   private static boolean ridesAircraft(ServerPlayer var0) {
      FLPVHangarVehicles.Live var1 = FLPVHangarVehicles.ridden(var0.serverLevel(), var0);
      return var1 != null && FLPVVehicleClass.of(FLPVHangarVehicles.registryOf(var1), FLPVHangarVehicles.subOf(var1)) == FLPVVehicleClass.Kind.AIR;
   }

   public static boolean canStoreHere(ServerPlayer var0) {
      FLPVTeam var1 = FLPVTeams.teamOf(var0);
      String var2 = FLPVHangar.groupOf(var0);
      return var1.isPlayable() && FLPVHangar.configured(var2) && FLPVHangarVehicles.drives(var0) && terminalNearby(var0, var2);
   }

   public static String store(ServerPlayer var0, boolean var1) {
      return store(var0, var1 ? 0 : 1);
   }

   public static String store(ServerPlayer var0, int var1) {
      boolean var2 = var1 == 0;
      boolean var3 = var1 == 2;
      String var4 = FLPVHangar.groupOf(var0);
      boolean var5 = "pmc".equals(var4);
      if (!var2 && !var5 && FLPVPmcFaction.isMember(var0.getUUID())) {
         return "Боец ЧВК завозит технику только в личный ангар: ангары сторон ему не принадлежат.";
      } else {
         FLPVTeam var6 = FLPVTeams.teamOf(var0);
         if (!var6.isPlayable()) {
            return "Сначала вступите в сторону.";
         } else if (!FLPVHangar.configured(var4)) {
            return "Ангар вашей стороны ещё не настроен.";
         } else if (!FLPVHangarVehicles.anyAvailable()) {
            return FLPVHangarVehicles.missingText();
         } else if (FLPVHangarSessions.inSession(var0.getUUID())) {
            return "Сначала закройте ангар.";
         } else if (!terminalNearby(var0, var4)) {
            return FLPVGarageTerminals.hasAir(var4) && ridesAircraft(var0)
               ? "Самолёты и вертолёты принимает терминал авиации: подрулите к нему."
               : (var5 ? "Подъедьте ближе к терминалу или в зону ангара ЧВК." : "Подъедьте ближе к терминалу техники.");
         } else {
            String var7 = FLPVHangar.storeKeyOf(var0.getUUID(), var4);
            ServerLevel var8 = var0.serverLevel();
            if (!FLPVHangarVehicles.drives(var0)) {
               return "Сядьте за руль техники, которую хотите завезти.";
            } else {
               FLPVHangarVehicles.Live var9 = FLPVHangarVehicles.ridden(var8, var0);
               if (var9 == null) {
                  return "Рядом нет техники, которую можно завезти.";
               } else {
                  String var10 = FLPVHangarVehicles.registryOf(var9);
                  if (!FLPVHangarCatalog.isHangarVehicle(var10)) {
                     return "Эту технику в ангар завезти нельзя.";
                  } else if (FLPVHangarVehicles.isDestroyed(var9)) {
                     return "Разбитую технику завезти нельзя.";
                  } else if (isStolen(var9)) {
                     return "Угонку нельзя завезти в ангар: сдайте её в зоне сдачи угонок.";
                  } else if (var9.entity() != null && FLPVExams.isExamVehicle(var9.entity())) {
                     return "Технику экзамена нельзя завезти в ангар.";
                  } else if (var9.entity() != null && FLPVRental.isRental(var9.entity())) {
                     return "Арендованную машину нельзя завезти в ангар.";
                  } else if (var9.entity() != null && FLPVRental.TOYOTA[1].equalsIgnoreCase(IvfFleet.modelId(var9.entity()))) {
                     return "Тойота бывает только в аренде: в ангар её не завезти.";
                  } else if (FLPVHangarVehicles.otherRider(var9, var0)) {
                     return "В машине сидит другой игрок.";
                  } else {
                     String var11 = var9.uuidText();
                     Entry var12 = FLPVHangarStore.personalByEntity(var11);
                     FLPVVehicleKeys.Rec var13 = var9.entity() == null ? null : FLPVVehicleKeys.recordOf(var9.entity());
                     boolean var14 = var12 != null || var13 != null && "personal".equals(var13.source);
                     String var15 = var12 != null ? (String)var12.getKey() : (var13 != null ? var13.owner : "");
                     String var16 = FLPVHangarVehicles.subOf(var9);
                     String var17 = FLPVHangarVehicles.stateOf(var9);
                     if (var17 == null) {
                        return "Не удалось сохранить состояние техники: её нельзя завезти.";
                     } else if (var2) {
                        if (!var14) {
                           return "Фракционную технику нельзя завезти в личный ангар: только во фракционный.";
                        } else if (var12 != null && ((String)var12.getKey()).equals(var0.getUUID().toString())) {
                           FLPVHangarStore.Vehicle var23 = ((FLPVHangarStore.Vehicle)var12.getValue()).fix();
                           var23.status = "IN_HANGAR";
                           var23.outEntity = "";
                           if (var9.ivf()) {
                              var23.nbt = var17;
                              takeLookOf(var9, var23);
                              FLPVHangarMarkings.takeOf(var9.entity(), var23);
                           } else {
                              var23.nbt = var17;
                           }

                           FLPVHangarStore.save();
                           if (var9.entity() != null) {
                              FLPVVehicleKeys.storedInHangar(var9.entity());
                           }

                           FLPVHangarVehicles.remove(var9);
                           return null;
                        } else {
                           return "В личный ангар можно завезти только свою купленную технику.";
                        }
                     } else if (var5 && var9.entity() != null && FLPVServerEvents.VEHICLE_TEAMS.get(var9.entity().getUUID()) == var6) {
                        return "Это техника стороны из её ангара: в ангар ЧВК её не завозят.";
                     } else {
                        boolean var18 = var14 && var15 != null && !var15.isEmpty() && FLPVTrophies.enemyPersonal(var0, var15);
                        if (var14 && !var18) {
                           return var15 != null && var15.equals(var0.getUUID().toString())
                              ? "Личную технику нельзя завезти " + (var3 ? "в ангар подразделения" : "во фракционный ангар") + ": только в ваш личный."
                              : "Это чья-то личная машина: её можно завезти только в личный ангар владельца.";
                        } else if (var3) {
                           if (var18) {
                              return "Трофей врага завозят во фракционный ангар.";
                           } else {
                              FLPVRanks.Subdivision var24 = FLPVUnits.getUnit(var0.getUUID());
                              if (var24 != null && var24 != FLPVRanks.Subdivision.NONE) {
                                 if (var9.entity() != null) {
                                    FLPVVehicleKeys.storedInHangar(var9.entity());
                                 }

                                 FLPVHangarCatalog.Model var25 = FLPVHangarCatalog.findAny(var6, var10, var16);
                                 String var26 = var25 != null ? var25.name() : (var9.ivf() ? IvfFleet.name(var16) : var10);
                                 FLPVHangarStore.Vehicle var22 = FLPVHangarStore.addUnitStored(
                                    var7, var24, var10, var16, var26, var17, var0.getGameProfile().getName()
                                 );
                                 if (var9.ivf()) {
                                    takeLookOf(var9, var22);
                                    FLPVHangarStore.save();
                                 }

                                 FLPVHangarVehicles.remove(var9);
                                 FLPVActionLog.log(var0.getGameProfile().getName(), "Ангар", "завёз технику в ангар подразделения " + var24.getTag(), var26);
                                 return null;
                              } else {
                                 return "Вы не состоите в подразделении: завозить можно только в ангар своего подразделения.";
                              }
                           }
                        } else {
                           if (var9.entity() != null) {
                              FLPVTrophies.capturedIntoHangar(var0, var9.entity());
                              FLPVVehicleKeys.storedInHangar(var9.entity());
                           }

                           FLPVHangarCatalog.Model var19 = FLPVHangarCatalog.findAny(var6, var10, var16);
                           String var20 = var19 != null ? var19.name() : (var9.ivf() ? IvfFleet.name(var16) : var10);
                           FLPVHangarStore.Vehicle var21 = FLPVHangarStore.addStored(var7, var10, var16, var20, var17, var0.getGameProfile().getName());
                           if (var9.ivf()) {
                              takeLookOf(var9, var21);
                              FLPVHangarStore.save();
                           }

                           FLPVHangarVehicles.remove(var9);
                           FLPVActionLog.log(
                              var0.getGameProfile().getName(), "Ангар", var5 ? "завёз технику в ангар ЧВК" : "завёз технику во фракционный ангар", var20
                           );
                           return null;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean isStolen(FLPVHangarVehicles.Live var0) {
      if (var0.entity() != null && FLPVUgonka.isUgonkaCar(var0.entity().getUUID())) {
         return true;
      } else {
         EntityVehicleF_Physics var1 = FLPVHangarVehicles.ivOf(var0);
         return var1 != null && FLPVUgonka.isUgonkaCar(var1.uniqueUUID);
      }
   }

   private static void takeLookOf(FLPVHangarVehicles.Live var0, FLPVHangarStore.Vehicle var1) {
      var1.fix();
      String var2 = IvfFleet.paintId(var0.entity());
      if (!var2.isBlank()) {
         var1.paint = var2;
         if (!skinOwned(var1, var2)) {
            var1.subsOwned.add(var2);
         }
      }

      List<String> var3 = IvfRules.kitKeys(IvfFleet.kitIds(var0.entity()));
      var1.kitsActive = new ArrayList<>(var3);

      for (String var5 : var3) {
         if (!var1.kitsOwned.contains(var5)) {
            var1.kitsOwned.add(var5);
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         long var1 = System.currentTimeMillis();
         if (var1 - lastWatch >= 1000L) {
            lastWatch = var1;
            FLPVHangarMarkings.install();

            try {
               watch(var0.getServer());
            } catch (Throwable var4) {
               FLPV.LOGGER.error("Hangar watch failed", var4);
            }
         }
      }
   }

   private static boolean ownerNear(MinecraftServer var0, String var1, ServerLevel var2, FLPVHangarVehicles.Live var3) {
      ServerPlayer var4;
      try {
         var4 = var0.getPlayerList().getPlayer(UUID.fromString(var1));
      } catch (IllegalArgumentException var6) {
         return false;
      }

      if (var4 == null || var4.level() != var2 || var4.isSpectator()) {
         return false;
      } else if (var3 == null) {
         return false;
      } else {
         Vec3 var5 = FLPVHangarVehicles.position(var3);
         return var4.distanceToSqr(var5) <= 2304.0;
      }
   }

   private static void backUnseen(MinecraftServer var0, String var1, FLPVHangarStore.Vehicle var2, FLPVHangarVehicles.Live var3) {
      if (var3 != null) {
         String var4 = FLPVHangarVehicles.stateOf(var3);
         if (var4 != null) {
            var2.nbt = var4;
         }

         if (var3.ivf()) {
            takeLookOf(var3, var2);
            FLPVHangarMarkings.takeOf(var3.entity(), var2);
         }

         if (var3.entity() != null) {
            FLPVVehicleKeys.storedInHangar(var3.entity());
         }

         FLPVHangarVehicles.remove(var3);
      } else if (var2.outEntity != null && !var2.outEntity.isEmpty()) {
         var2.lostEntity = var2.outEntity;
         LOST.add(var2.outEntity);
      }

      MISSING.remove(var2.id);
      var2.status = "IN_HANGAR";
      var2.outEntity = "";
      var2.ownerSeen = 0L;
      FLPV.LOGGER.info("[Hangar] personal vehicle {} of {} went back to the hangar: its owner was not near it for 12 h", var2.name, var1);

      try {
         ServerPlayer var6 = var0.getPlayerList().getPlayer(UUID.fromString(var1));
         if (var6 != null) {
            var6.sendSystemMessage(Component.literal("§6[Ангар] §fТехника «" + var2.name + "» 12 ч стояла без вас и вернулась в ваш ангар."));
         }
      } catch (IllegalArgumentException var5) {
      }
   }

   public static int[] restoreAll(MinecraftServer var0, UUID var1) {
      int var2 = 0;
      int var3 = 0;

      for (FLPVHangarStore.Vehicle var5 : FLPVHangarStore.personal(var1)) {
         if ("OUT".equals(var5.status)) {
            ServerLevel var6 = FLPVHangar.levelOf(var0, var5.outDim);
            FLPVHangarVehicles.Live var7 = var6 != null && FLPVHangarVehicles.available(var5.registry) ? FLPVHangarVehicles.find(var6, var5.outEntity) : null;
            if (var7 != null && FLPVHangarVehicles.isDestroyed(var7)) {
               var7 = null;
            }

            if (var7 != null) {
               String var8 = FLPVHangarVehicles.stateOf(var7);
               if (var8 != null) {
                  var5.nbt = var8;
               }

               if (var7.ivf()) {
                  takeLookOf(var7, var5);
                  FLPVHangarMarkings.takeOf(var7.entity(), var5);
               }

               if (var7.entity() != null) {
                  FLPVVehicleKeys.storedInHangar(var7.entity());
               }

               FLPVHangarVehicles.remove(var7);
            } else if (var5.outEntity != null && !var5.outEntity.isEmpty()) {
               var5.lostEntity = var5.outEntity;
               LOST.add(var5.outEntity);
            }

            MISSING.remove(var5.id);
            var5.status = "IN_HANGAR";
            var5.outEntity = "";
            var5.ownerSeen = 0L;
            var2++;
         } else if ("DESTROYED".equals(var5.status) && var5.respawnAt <= FLPVHangarStore.now() + 3600000L) {
            var5.status = "IN_HANGAR";
            var5.respawnAt = 0L;
            var3++;
         }
      }

      if (var2 + var3 > 0) {
         FLPVHangarStore.save();
      }

      return new int[]{var2, var3};
   }

   public static boolean park(FLPVHangarStore.Vehicle var0, FLPVHangarVehicles.Live var1, String var2, boolean var3) {
      String var4 = FLPVHangarVehicles.stateOf(var1);
      if (var4 == null) {
         return false;
      } else {
         var0.fix().nbt = var4;
         takeLookOf(var1, var0);
         FLPVHangarMarkings.takeOf(var1.entity(), var0);
         FLPVVehicleKeys.storedInHangar(var1.entity());
         FLPVHangarVehicles.remove(var1);
         MISSING.remove(var0.id);
         var0.status = "IN_HANGAR";
         var0.outEntity = "";
         var0.ownerSeen = 0L;
         var0.parkedAt = FLPVHangarStore.now();
         var0.parkedPlace = var2;
         var0.parkedTold = var3;
         FLPVHangarStore.save();
         return true;
      }
   }

   public static void unpark(ServerPlayer var0, FLPVHangarStore.Vehicle var1, FLPVHangarVehicles.Live var2) {
      FLPVHangarMarkings.putOn(var2, var1);
      var1.status = "OUT";
      var1.outEntity = var2.uuidText();
      var1.nbt = "";
      var1.parkedAt = 0L;
      var1.outDim = var2.entity().level().dimension().location().toString();
      var1.outX = var2.entity().getX();
      var1.outY = var2.entity().getY();
      var1.outZ = var2.entity().getZ();
      FLPVHangarStore.save();
      FLPVVehicleKeys.calledOut(var2.entity(), var0, FLPVTeams.teamOf(var0), "personal", var1.name, var1.id);
   }

   @SubscribeEvent
   public static void onEntityJoin(EntityJoinLevelEvent var0) {
      if (!var0.getLevel().isClientSide() && var0.getLevel() instanceof ServerLevel var1) {
         if (!lostLoaded) {
            lostLoaded = true;
            LOST.addAll(FLPVHangarStore.lostEntities());
         }

         if (!LOST.isEmpty()) {
            String var3 = var0.getEntity().getStringUUID();
            if (LOST.remove(var3)) {
               var1.getServer().tell(new TickTask(var1.getServer().getTickCount() + 1, () -> {
                  FLPVHangarVehicles.Live var3x = FLPVHangarVehicles.find(var1, var3);
                  if (var3x != null) {
                     FLPVHangarVehicles.remove(var3x);
                  } else {
                     var0.getEntity().discard();
                  }

                  FLPVHangarStore.forgetLost(var3);
                  FLPV.LOGGER.info("[Hangar] the left copy {} of a personal vehicle was removed", var3);
               }));
            }
         }
      }
   }

   public static void watch(MinecraftServer var0) {
      List<Entry<String, FLPVHangarStore.Vehicle>> var1 = FLPVHangarStore.allOut();
      if (!var1.isEmpty()) {
         boolean var2 = false;
         long var3 = FLPVHangarStore.now();

         for (Entry<String, FLPVHangarStore.Vehicle> var6 : var1) {
            FLPVHangarStore.Vehicle var7 = (FLPVHangarStore.Vehicle)var6.getValue();
            ServerLevel var8 = FLPVHangar.levelOf(var0, var7.outDim);
            if (var8 != null && FLPVHangarVehicles.available(var7.registry)) {
               FLPVHangarVehicles.Live var9 = FLPVHangarVehicles.find(var8, var7.outEntity);
               if ("OUT".equals(var7.status)) {
                  if (ownerNear(var0, (String)var6.getKey(), var8, var9)) {
                     if (var3 - var7.ownerSeen > 600000L) {
                        var2 = true;
                     }

                     var7.ownerSeen = var3;
                  } else if (var7.ownerSeen <= 0L) {
                     var7.ownerSeen = var3;
                     var2 = true;
                  } else if (var3 - var7.ownerSeen >= 43200000L && (var9 == null || !FLPVHangarVehicles.isDestroyed(var9))) {
                     backUnseen(var0, (String)var6.getKey(), var7, var9);
                     var2 = true;
                     continue;
                  }

                  if (var9 != null) {
                     if (var9.ivf() && FLPVHangarMarkings.takeOf(var9.entity(), var7)) {
                        var2 = true;
                     }

                     Vec3 var10 = FLPVHangarVehicles.position(var9);
                     var7.outX = var10.x;
                     var7.outY = var10.y;
                     var7.outZ = var10.z;
                     if (FLPVHangarVehicles.isDestroyed(var9)) {
                        var7.status = "DESTROYED";
                        var7.respawnAt = var3 + 3600000L;
                        var2 = true;
                     }
                  } else if (var8.hasChunkAt(BlockPos.containing(var7.outX, var7.outY, var7.outZ))
                     && var8.areEntitiesLoaded(ChunkPos.asLong(BlockPos.containing(var7.outX, var7.outY, var7.outZ)))
                     && MISSING.merge(var7.id, 1, Integer::sum) >= 3) {
                     MISSING.remove(var7.id);
                     var7.status = "DESTROYED";
                     var7.respawnAt = var3 + 3600000L;
                     var2 = true;
                  }

                  if (var9 != null) {
                     MISSING.remove(var7.id);
                  }
               } else if ("DESTROYED".equals(var7.status) && var3 >= var7.respawnAt) {
                  if (var9 != null) {
                     FLPVHangarVehicles.remove(var9);
                  }

                  var7.status = "IN_HANGAR";
                  var7.outEntity = "";
                  var7.nbt = "";
                  var7.cages = "";
                  var2 = true;
                  ServerPlayer var11 = var0.getPlayerList().getPlayer(UUID.fromString((String)var6.getKey()));
                  if (var11 != null) {
                     var11.sendSystemMessage(Component.literal("§6[Ангар] §fТехника «" + var7.name + "» восстановлена в вашем ангаре."));
                  }
               }
            }
         }

         if (var2) {
            FLPVHangarStore.save();
         }
      }
   }
}
