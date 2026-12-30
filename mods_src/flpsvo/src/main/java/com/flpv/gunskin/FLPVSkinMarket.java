package com.flpv.gunskin;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.donate.FLPVDonate;
import com.flpv.look.FLPVLook;
import com.flpv.look.FLPVMaskShop;
import com.flpv.look.LookFaceMasks;
import com.flpv.server.FLPVBackendClient;
import com.flpv.server.FLPVRecruitPath;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogTypes;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVSkinMarket {
   public static final int C_MARKET = 3;
   public static final int C_OPEN = 4;
   public static final int C_SELL = 5;
   public static final int C_UNLIST = 6;
   public static final int C_BUY = 7;
   public static final int C_OPEN_FREE = 8;
   public static final int C_SELL_MASK = 9;
   public static final String MASK_KEY = "mask:";
   public static final int C_UPGRADE = 12;
   public static final int S_UPGRADED = 12;
   public static final int MAX_FOUND = 30;
   public static final int S_MARKET = 3;
   public static final int S_OPENED = 4;
   public static final int FEE_PERCENT = 10;
   public static final int MIN_PRICE = 10;
   public static final int MAX_PRICE = 50000;
   public static final int MAX_LOTS = 8;
   public static final int MAX_SENT_LOTS = 240;
   public static final String ID_PREFIX = "gk";
   private static FLPVSkinMarket.Store store;
   private static volatile int forcedQuality = -1;
   private static final Map<UUID, Long> LAST_ACT = new HashMap<>();
   private static volatile int forcedUpgrade = -1;

   private static String maskOf(String var0) {
      return var0 != null && var0.startsWith("mask:") ? var0.substring("mask:".length()) : null;
   }

   private static boolean knownKey(String var0) {
      String var1 = maskOf(var0);
      return var1 != null ? LookFaceMasks.byId(var1) != null : CaseSkins.byKey(var0) != null;
   }

   private static String titleOf(String var0) {
      String var1 = maskOf(var0);
      if (var1 != null) {
         return "маска «" + LookFaceMasks.byId(var1).name() + "»";
      } else {
         CaseSkins.Entry var2 = CaseSkins.byKey(var0);
         return "«" + var2.name() + "» (" + var2.gunName() + ")";
      }
   }

   public static void forceNextQualityForTests(int var0) {
      forcedQuality = var0;
   }

   private FLPVSkinMarket() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("skin_market.json");
   }

   private static synchronized FLPVSkinMarket.Store store() {
      if (store == null) {
         FLPVSkinMarket.Store var0 = FLPVJson.read(file(), FLPVSkinMarket.Store.class);
         if (var0 == null) {
            var0 = new FLPVSkinMarket.Store();
         }

         if (var0.owned == null) {
            var0.owned = new HashMap<>();
         }

         if (var0.lots == null) {
            var0.lots = new ArrayList<>();
         }

         if (var0.payouts == null) {
            var0.payouts = new HashMap<>();
         }

         if (var0.found == null) {
            var0.found = new HashMap<>();
         }

         var0.found.values().forEach(var0x -> var0x.removeIf(var0xx -> var0xx == null || CaseSkins.caseOf(var0xx.gunId) == null));
         var0.found.values().forEach(var0x -> var0x.forEach(var0xx -> var0xx.gunId = CaseSkins.caseOf(var0xx.gunId).gunId()));
         loadOdds();
         var0.owned.values().forEach(var0x -> var0x.removeIf(var0xx -> var0xx == null || CaseSkins.byKey(var0xx.key) == null));
         var0.lots.removeIf(var0x -> var0x == null || !knownKey(var0x.key));
         store = var0;
      }

      return store;
   }

   private static void loadOdds() {
      Path var0 = FLPVJson.dir().resolve("skin_cases.json");
      FLPVSkinMarket.Odds var1 = FLPVJson.read(var0, FLPVSkinMarket.Odds.class);
      if (var1 == null || var1.chances == null) {
         var1 = new FLPVSkinMarket.Odds();
         FLPVJson.write(var0, var1, true);
      }

      int[] var2 = new int[var1.chances.length];

      for (int var3 = 0; var3 < var2.length; var3++) {
         var2[var3] = (int)Math.round(var1.chances[var3] * 10000.0 / 100.0);
      }

      if (!CaseSkins.setChances(var2)) {
         FLPV.LOGGER.warn("skin_cases.json: five chances that make 100 % are needed, the old ones stay");
      }
   }

   private static synchronized void save() {
      FLPVJson.write(file(), store(), false);
   }

   public static synchronized void testReset() {
      store = new FLPVSkinMarket.Store();
      LAST_ACT.clear();
   }

   public static synchronized void testResetRate() {
      LAST_ACT.clear();
   }

   public static synchronized List<FLPVSkinMarket.Owned> owned(UUID var0) {
      List var1 = store().owned.get(var0.toString());
      return var1 == null ? new ArrayList<>() : new ArrayList<>(var1);
   }

   public static synchronized boolean ownsKey(UUID var0, String var1) {
      List<FLPVSkinMarket.Owned> var2 = var0 == null ? null : store().owned.get(var0.toString());
      if (var2 != null) {
         for (FLPVSkinMarket.Owned var4 : var2) {
            if (var4 != null && var1.equals(var4.key)) {
               return true;
            }
         }
      }

      return false;
   }

   public static synchronized String keyOf(UUID var0, String var1) {
      if (var1 != null && var1.startsWith("gk")) {
         List<FLPVSkinMarket.Owned> var2 = store().owned.get(var0.toString());
         if (var2 != null) {
            for (FLPVSkinMarket.Owned var4 : var2) {
               if (var4.id.equals(var1)) {
                  return var4.key;
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public static synchronized String give(UUID var0, String var1) {
      if (CaseSkins.byKey(var1) == null) {
         return null;
      } else {
         FLPVSkinMarket.Owned var2 = new FLPVSkinMarket.Owned();
         var2.id = newId();
         var2.key = var1;
         var2.at = System.currentTimeMillis();
         store().owned.computeIfAbsent(var0.toString(), var0x -> new ArrayList<>()).add(var2);
         save();
         return var2.id;
      }
   }

   private static String newId() {
      String var0;
      do {
         var0 = "gk" + String.format(Locale.ROOT, "%010x", ThreadLocalRandom.current().nextLong(1099511627776L));
      } while (exists(var0));

      return var0;
   }

   private static boolean exists(String var0) {
      for (List<FLPVSkinMarket.Owned> var2 : store().owned.values()) {
         for (FLPVSkinMarket.Owned var4 : var2) {
            if (var4.id.equals(var0)) {
               return true;
            }
         }
      }

      for (FLPVSkinMarket.Lot var6 : store().lots) {
         if (var0.equals(var6.skinId) || var0.equals(var6.id)) {
            return true;
         }
      }

      return false;
   }

   private static FLPVSkinMarket.Owned take(UUID var0, String var1) {
      List var2 = store().owned.get(var0.toString());
      if (var2 == null) {
         return null;
      } else {
         for (int var3 = 0; var3 < var2.size(); var3++) {
            if (((FLPVSkinMarket.Owned)var2.get(var3)).id.equals(var1)) {
               return (FLPVSkinMarket.Owned)var2.remove(var3);
            }
         }

         return null;
      }
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 4 || var1 == 7 || var1 == 12) {
         String var3 = FLPVRecruitPath.shopRefusal(var0, null);
         if (var3 != null) {
            answer(var0, var3);
            return;
         }
      }

      switch (var1) {
         case 3:
            sendMarket(var0);
            break;
         case 4:
            String var13 = var2.readUtf(80);
            if (tooFast(var0)) {
               return;
            }

            answer(var0, openCase(var0, var13));
            break;
         case 5:
            String var12 = var2.readUtf(16);
            int var15 = var2.readVarInt();
            if (tooFast(var0)) {
               return;
            }

            answer(var0, sell(var0, var12, var15));
            break;
         case 6:
            String var11 = var2.readUtf(16);
            if (tooFast(var0)) {
               return;
            }

            answer(var0, unlist(var0, var11));
            break;
         case 7:
            String var10 = var2.readUtf(16);
            if (tooFast(var0)) {
               return;
            }

            answer(var0, buy(var0, var10));
            break;
         case 8:
            String var9 = var2.readUtf(80);
            if (tooFast(var0)) {
               return;
            }

            answer(var0, openFound(var0, var9));
            break;
         case 9:
            String var8 = var2.readUtf(48);
            int var14 = var2.readVarInt();
            if (tooFast(var0)) {
               return;
            }

            answer(var0, sellMask(var0, var8, var14));
         case 10:
         case 11:
         default:
            break;
         case 12:
            int var7 = var2.readVarInt();
            if (var7 < 1 || var7 > 6) {
               return;
            }

            ArrayList var4 = new ArrayList();

            for (int var5 = 0; var5 < var7; var5++) {
               var4.add(var2.readUtf(60));
            }

            String var16 = var2.readUtf(60);
            int var6 = var2.readVarInt();
            if (tooFast(var0)) {
               return;
            }

            answer(var0, upgrade(var0, var4, var16, var6));
      }
   }

   public static void forceNextUpgradeForTests(int var0) {
      forcedUpgrade = var0;
   }

   public static String upgrade(ServerPlayer var0, List<String> var1, String var2, int var3) {
      if (!var1.isEmpty() && var1.size() <= 6 && new HashSet(var1).size() == var1.size()) {
         int var4 = CaseSkins.worth(var2);
         if (var4 > 0 && knownKey(var2)) {
            String var5 = maskOf(var2);
            boolean var7 = false;
            int var10 = 0;
            String var11 = "";
            StringBuilder var12 = new StringBuilder();
            ArrayList<String> var13 = new ArrayList<>();
            boolean var6;
            int var8;
            int var9;
            synchronized (FLPVSkinMarket.class) {
               if (var5 != null && FLPVMaskShop.owns(var0.getUUID(), var5)) {
                  return "Эта маска у вас уже есть.";
               }

               for (String var16 : var1) {
                  String var17 = maskOf(var16);
                  String var18 = var17 != null ? (FLPVMaskShop.owns(var0.getUUID(), var17) ? var16 : null) : keyOf(var0.getUUID(), var16);
                  if (var18 == null) {
                     return "Одной из вещей у вас уже нет.";
                  }

                  int var19 = CaseSkins.worth(var18);
                  if (var19 <= 0) {
                     return "Ножи и награды батлпасса в апгрейд не ставятся.";
                  }

                  var10 += var19;
                  var12.append(var12.length() == 0 ? "" : ", ").append(titleOf(var18));
               }

               var9 = CaseSkins.upgradeChance(var10, var4);
               if (var9 <= 0) {
                  return var4 <= var10 ? "Цель должна быть дороже ставки." : "Слишком дорогая цель для этой ставки.";
               }

               if (var9 != var3) {
                  return "Шанс изменился: проверьте его и нажмите ещё раз.";
               }

               int var24 = forcedUpgrade;
               forcedUpgrade = -1;
               var8 = var24 >= 0 ? var24 : ThreadLocalRandom.current().nextInt(10000);
               var6 = var8 < var9;

               for (String var27 : var1) {
                  String var28 = maskOf(var27);
                  if (var28 != null) {
                     FLPVMaskShop.take(var0.getUUID(), var28);
                     var7 = true;
                  } else if (take(var0.getUUID(), var27) != null) {
                     var13.add(var27);
                  }
               }

               if (var6 && var5 != null) {
                  FLPVMaskShop.give(var0.getUUID(), var5);
                  var7 = true;
               } else if (var6) {
                  var11 = give(var0.getUUID(), var2);
               }

               save();
            }

            for (String var25 : var13) {
               FLPVGunSkins.unequip(var0, var25);
            }

            if (var7) {
               FLPVLook.dropUnownedMasks(var0);
               FLPVDonate.sendInventory(var0);
            }

            String var23 = var11;
            FLPVApps.send(var0, "mask", 12, var5x -> {
               var5x.writeBoolean(var6);
               var5x.writeVarInt(var8);
               var5x.writeVarInt(var9);
               var5x.writeUtf(var2, 60);
               var5x.writeUtf(var23, 16);
            });
            FLPVActionLog.log(
               var0.getGameProfile().getName(),
               "Маркет",
               var6 ? "апгрейд удался" : "апгрейд не удался",
               var12
                  + " -> "
                  + titleOf(var2)
                  + ", шанс "
                  + String.format(Locale.US, "%.2f", var9 / 100.0)
                  + " %, выпало "
                  + String.format(Locale.US, "%.2f", var8 / 100.0)
            );
            return "ok:";
         } else {
            return "Эту вещь в апгрейде не получить.";
         }
      } else {
         return "Выберите от 1 до 6 вещей.";
      }
   }

   public static synchronized int ownedCount184(UUID var0, String var1) {
      List<FLPVSkinMarket.Owned> var2 = store().owned.get(var0.toString());
      int var3 = 0;
      if (var2 != null) {
         for (FLPVSkinMarket.Owned var5 : var2) {
            if (var1.equals(var5.key)) {
               var3++;
            }
         }
      }

      return var3;
   }

   private static synchronized boolean tooFast(ServerPlayer var0) {
      long var1 = System.currentTimeMillis();
      Long var3 = LAST_ACT.get(var0.getUUID());
      if (var3 != null && var1 - var3 < 500L) {
         return true;
      } else {
         LAST_ACT.put(var0.getUUID(), var1);
         return false;
      }
   }

   private static void answer(ServerPlayer var0, String var1) {
      boolean var2 = var1 != null && var1.startsWith("ok:");
      String var3 = var1 == null ? "" : (var2 ? var1.substring(3) : var1);
      if (!var3.isEmpty()) {
         FLPVApps.send(var0, "mask", 2, var2x -> {
            var2x.writeBoolean(var2);
            var2x.writeUtf(var3, 120);
         });
      }

      sendMarket(var0);
      FLPVMaskShop.sendState(var0);
      FLPVGunSkins.sendState(var0);
   }

   public static void sendMarket(ServerPlayer var0) {
      List<FLPVSkinMarket.Owned> var1 = owned(var0.getUUID());
      Map<String, Integer> var2 = foundOf(var0.getUUID());
      ArrayList<FLPVSkinMarket.Lot> var3;
      synchronized (FLPVSkinMarket.class) {
         var3 = new ArrayList<>(store().lots);
      }

      ArrayList<FLPVSkinMarket.Lot> var8 = new ArrayList<>();

      for (FLPVSkinMarket.Lot var6 : var3) {
         if (var6.seller.equals(var0.getUUID().toString())) {
            var8.add(var6);
         }
      }

      for (int var9 = var3.size() - 1; var9 >= 0 && var8.size() < 240; var9--) {
         if (!((FLPVSkinMarket.Lot)var3.get(var9)).seller.equals(var0.getUUID().toString())) {
            var8.add((FLPVSkinMarket.Lot)var3.get(var9));
         }
      }

      FLPVApps.send(var0, "mask", 3, var4 -> {
         var4.writeVarInt(Math.min(var1.size(), 400));

         for (int var5 = 0; var5 < var1.size() && var5 < 400; var5++) {
            var4.writeUtf(((FLPVSkinMarket.Owned)var1.get(var5)).id, 16);
            var4.writeUtf(((FLPVSkinMarket.Owned)var1.get(var5)).key, 48);
         }

         var4.writeVarInt(var8.size());

         for (FLPVSkinMarket.Lot var6x : var8) {
            var4.writeUtf(var6x.id, 16);
            var4.writeUtf(var6x.key, 48);
            var4.writeVarInt(var6x.price);
            var4.writeUtf(var6x.sellerName == null ? "" : var6x.sellerName, 32);
            var4.writeBoolean(var6x.seller.equals(var0.getUUID().toString()));
         }

         var4.writeVarInt(60);
         var4.writeVarInt(10);
         var4.writeVarInt(var2.size());

         for (Entry var12 : var2.entrySet()) {
            var4.writeUtf((String)var12.getKey(), 80);
            var4.writeVarInt((Integer)var12.getValue());
         }

         for (int var8x : CaseSkins.chances()) {
            var4.writeVarInt(var8x);
         }
      });
   }

   public static synchronized Map<String, Integer> foundOf(UUID var0) {
      LinkedHashMap<String, Integer> var1 = new LinkedHashMap<>();
      List<FLPVSkinMarket.Found> var2 = store().found.get(var0.toString());
      if (var2 != null) {
         for (FLPVSkinMarket.Found var4 : var2) {
            var1.merge(var4.gunId, 1, Integer::sum);
         }
      }

      return var1;
   }

   public static synchronized int foundCount(UUID var0) {
      List var1 = store().found.get(var0.toString());
      return var1 == null ? 0 : var1.size();
   }

   public static synchronized boolean grantFreeCase(UUID var0, String var1) {
      if (CaseSkins.caseOf(var1) == null) {
         return false;
      } else {
         List var2 = store().found.computeIfAbsent(var0.toString(), var0x -> new ArrayList<>());
         if (var2.size() >= 30) {
            return false;
         } else {
            FLPVSkinMarket.Found var3 = new FLPVSkinMarket.Found();
            var3.gunId = CaseSkins.caseOf(var1).gunId();
            var3.at = System.currentTimeMillis();
            var2.add(var3);
            save();
            return true;
         }
      }
   }

   public static String openFound(ServerPlayer var0, String var1) {
      CaseSkins.Case var2 = CaseSkins.caseOf(var1);
      if (var2 == null) {
         return "Такого кейса нет.";
      } else {
         synchronized (FLPVSkinMarket.class) {
            List<FLPVSkinMarket.Found> var4 = store().found.get(var0.getUUID().toString());
            FLPVSkinMarket.Found var5 = null;
            if (var4 != null) {
               for (FLPVSkinMarket.Found var7 : var4) {
                  if (var7.gunId.equals(var1)) {
                     var5 = var7;
                     break;
                  }
               }
            }

            if (var5 == null) {
               return "У вас нет найденного кейса «" + var2.gunName() + "».";
            }

            var4.remove(var5);
            if (var4.isEmpty()) {
               store().found.remove(var0.getUUID().toString());
            }

            save();
         }

         FLPVActionLog.log(var0.getGameProfile().getName(), "Маркет", "открыл найденный кейс", var2.gunName() + " (бесплатно)");
         rollCase(var0, var2);
         return "ok:";
      }
   }

   private static String charge(ServerPlayer var0, int var1, String var2) {
      return chargeCoins(var0, var1, "Маркет", var2);
   }

   private static boolean credit(ServerPlayer var0, long var1, String var3) {
      return creditCoins(var0, var1, "Маркет", var3);
   }

   public static String chargeCoins(ServerPlayer var0, int var1, String var2, String var3) {
      String var4 = var0.getGameProfile().getName();
      synchronized (FLPVUserDataManager.class) {
         FLPVUserDataManager.UserData var6 = FLPVUserDataManager.getUserData(var0.getUUID(), var4);
         if (var6 == null) {
            return "Данные игрока недоступны.";
         }

         if (var6.coins < var1) {
            return "Не хватает FP коинов: нужно " + var1 + ", у вас " + var6.coins + ".";
         }

         String var7 = FLPVUserDataManager.coinSpendRefusal(var0, var6);
         if (var7 != null) {
            return var7;
         }

         var6.coins -= var1;
         FLPVUserDataManager.saveUserData(var4, var6);
         FLPVBackendClient.syncUserDataAsync(var4, var6);
      }

      FLPVUserDataManager.triggerSync(var0);
      FLPVActionLog.log(FLPVLogTypes.Type.DONATE_BUY, var4, var2, var4 + " " + var3 + " за " + var1 + " FP (списано с профиля).", -var1, "FP");
      return null;
   }

   public static boolean creditCoins(ServerPlayer var0, long var1, String var3, String var4) {
      if (var1 <= 0L) {
         return true;
      } else {
         String var5 = var0.getGameProfile().getName();
         synchronized (FLPVUserDataManager.class) {
            FLPVUserDataManager.UserData var7 = FLPVUserDataManager.getUserData(var0.getUUID(), var5);
            if (var7 == null) {
               return false;
            }

            var7.coins = (int)Math.min(2147483647L, var7.coins + var1);
            FLPVUserDataManager.saveUserData(var5, var7);
            FLPVBackendClient.syncUserDataAsync(var5, var7);
         }

         FLPVUserDataManager.triggerSync(var0);
         FLPVActionLog.log(FLPVLogTypes.Type.DONATE_BUY, var5, var3, var5 + " " + var4 + ": +" + var1 + " FP.", var1, "FP");
         return true;
      }
   }

   public static String openCase(ServerPlayer var0, String var1) {
      CaseSkins.Case var2 = CaseSkins.caseOf(var1);
      if (var2 == null) {
         return "Такого кейса нет.";
      } else {
         String var3 = charge(var0, CaseSkins.priceOf(var1), "открыл кейс «" + var2.gunName() + "»");
         if (var3 != null) {
            return var3;
         } else {
            rollCase(var0, var2);
            return "ok:";
         }
      }
   }

   private static void rollCase(ServerPlayer var0, CaseSkins.Case var1) {
      ThreadLocalRandom var2 = ThreadLocalRandom.current();
      int var3 = var2.nextInt(10000);
      int var4 = forcedQuality;
      if (var4 >= 0) {
         forcedQuality = -1;
         var3 = 0;
         int[] var5 = var1.odds();

         for (int var6 = 0; var6 < var4 && var6 < var5.length; var6++) {
            var3 += var5[var6];
         }
      }

      CaseSkins.Entry var7 = CaseSkins.roll(var1, var3, var2.nextInt(1048576));
      String var8 = give(var0.getUUID(), var7.key());
      FLPVApps.send(var0, "mask", 4, var2x -> {
         var2x.writeUtf(var7.key(), 48);
         var2x.writeUtf(var8, 16);
      });
      FLPVActionLog.log(
         var0.getGameProfile().getName(), "Маркет", "кейс", var1.gunName() + " -> " + var7.gunName() + " " + var7.name() + " (" + var7.rarity().skin() + ")"
      );
      if (CaseSkins.knifeId(var7.key()) != null) {
         var0.sendSystemMessage(Component.literal("§6[Маркет] §fВам выпал нож «" + var7.name() + "»: теперь его можно купить на заводе (СНАРЯЖЕНИЕ)."));
      }
   }

   public static String sell(ServerPlayer var0, String var1, int var2) {
      if (var2 >= 10 && var2 <= 50000) {
         FLPVSkinMarket.Lot var3;
         synchronized (FLPVSkinMarket.class) {
            int var5 = 0;

            for (FLPVSkinMarket.Lot var7 : store().lots) {
               if (var7.seller.equals(var0.getUUID().toString())) {
                  var5++;
               }
            }

            if (var5 >= 8) {
               return "Не больше 8 лотов одновременно.";
            }

            FLPVSkinMarket.Owned var11 = take(var0.getUUID(), var1);
            if (var11 == null) {
               return "Этого скина у вас нет.";
            }

            var3 = new FLPVSkinMarket.Lot();
            var3.id = newId();
            var3.seller = var0.getUUID().toString();
            var3.sellerName = var0.getGameProfile().getName();
            var3.skinId = var11.id;
            var3.key = var11.key;
            var3.price = var2;
            var3.at = System.currentTimeMillis();
            store().lots.add(var3);
            save();
         }

         FLPVGunSkins.unequip(var0, var1);
         CaseSkins.Entry var10 = CaseSkins.byKey(var3.key);
         FLPVActionLog.log(var0.getGameProfile().getName(), "Маркет", "выставил", var10.gunName() + " «" + var10.name() + "» за " + var2 + " FP");
         return "ok:Выставлено: «" + var10.name() + "» за " + var2 + " FP.";
      } else {
         return "Цена от 10 до 50000 FP.";
      }
   }

   public static String sellMask(ServerPlayer var0, String var1, int var2) {
      if (var2 >= 10 && var2 <= 50000) {
         LookFaceMasks.Mask var3 = LookFaceMasks.byId(var1);
         if (var3 == null) {
            return "Такой маски нет.";
         } else {
            synchronized (FLPVSkinMarket.class) {
               int var5 = 0;

               for (FLPVSkinMarket.Lot var7 : store().lots) {
                  if (var7.seller.equals(var0.getUUID().toString())) {
                     var5++;
                  }
               }

               if (var5 >= 8) {
                  return "Не больше 8 лотов одновременно.";
               }

               if (!FLPVMaskShop.take(var0.getUUID(), var1)) {
                  return "Этой маски у вас нет.";
               }

               FLPVSkinMarket.Lot var10 = new FLPVSkinMarket.Lot();
               var10.id = newId();
               var10.seller = var0.getUUID().toString();
               var10.sellerName = var0.getGameProfile().getName();
               var10.skinId = var10.id;
               var10.key = "mask:" + var1;
               var10.price = var2;
               var10.at = System.currentTimeMillis();
               store().lots.add(var10);
               save();
            }

            FLPVLook.dropUnownedMasks(var0);
            FLPVDonate.sendInventory(var0);
            FLPVActionLog.log(var0.getGameProfile().getName(), "Маркет", "выставил", "маска «" + var3.name() + "» за " + var2 + " FP");
            return "ok:Выставлено: маска «" + var3.name() + "» за " + var2 + " FP.";
         }
      } else {
         return "Цена от 10 до 50000 FP.";
      }
   }

   private static void handOver(UUID var0, FLPVSkinMarket.Lot var1) {
      String var2 = maskOf(var1.key);
      if (var2 != null) {
         FLPVMaskShop.give(var0, var2);
      } else {
         FLPVSkinMarket.Owned var3 = new FLPVSkinMarket.Owned();
         var3.id = var1.skinId;
         var3.key = var1.key;
         var3.at = System.currentTimeMillis();
         store().owned.computeIfAbsent(var0.toString(), var0x -> new ArrayList<>()).add(var3);
      }
   }

   public static String unlist(ServerPlayer var0, String var1) {
      FLPVSkinMarket.Lot var2 = null;
      synchronized (FLPVSkinMarket.class) {
         for (FLPVSkinMarket.Lot var5 : store().lots) {
            if (var5.id.equals(var1)) {
               var2 = var5;
            }
         }

         if (var2 == null) {
            return "Лот уже снят или куплен.";
         } else if (!var2.seller.equals(var0.getUUID().toString())) {
            return "Это не ваш лот.";
         } else {
            store().lots.remove(var2);
            handOver(var0.getUUID(), var2);
            save();
            return "ok:Лот снят, вещь снова ваша.";
         }
      }
   }

   public static String buy(ServerPlayer var0, String var1) {
      FLPVSkinMarket.Lot var2 = null;
      synchronized (FLPVSkinMarket.class) {
         for (FLPVSkinMarket.Lot var5 : store().lots) {
            if (var5.id.equals(var1)) {
               var2 = var5;
            }
         }

         if (var2 == null) {
            return "Лот уже куплен или снят.";
         }

         if (var2.seller.equals(var0.getUUID().toString())) {
            return "Свой лот купить нельзя: снимите его.";
         }

         String var13 = maskOf(var2.key);
         if (var13 != null && FLPVMaskShop.owns(var0.getUUID(), var13)) {
            return "Эта маска у вас уже есть.";
         }

         store().lots.remove(var2);
      }

      String var12 = titleOf(var2.key);
      String var14 = charge(var0, var2.price, "купил на маркете " + var12 + " у " + var2.sellerName);
      if (var14 != null) {
         synchronized (FLPVSkinMarket.class) {
            store().lots.add(var2);
            return var14;
         }
      } else {
         long var15 = var2.price - (var2.price * 10L + 99L) / 100L;
         synchronized (FLPVSkinMarket.class) {
            handOver(var0.getUUID(), var2);
            save();
         }

         pay(var0.getServer(), var2, var15, var12);
         return "ok:Куплено: " + var12 + (maskOf(var2.key) != null ? ". Надевается в шкафчике." : ". Надевается в ИНВЕНТАРЕ, вкладка СКИНЫ.");
      }
   }

   private static void pay(MinecraftServer var0, FLPVSkinMarket.Lot var1, long var2, String var4) {
      ServerPlayer var5 = null;

      try {
         var5 = var0 == null ? null : var0.getPlayerList().getPlayer(UUID.fromString(var1.seller));
      } catch (IllegalArgumentException var9) {
      }

      if (var5 != null) {
         credit(var5, var2, "продал на маркете " + var4);
         var5.sendSystemMessage(Component.literal("§6[Маркет] §fУ вас купили " + var4 + ": +" + var2 + " FP."));
         sendMarket(var5);
      } else {
         synchronized (FLPVSkinMarket.class) {
            store().payouts.merge(var1.seller, var2, Long::sum);
            save();
         }
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         Long var9;
         synchronized (FLPVSkinMarket.class) {
            var9 = store().payouts.remove(var1.getUUID().toString());
            if (var9 != null) {
               save();
            }
         }

         if (var9 != null && var9 > 0L) {
            try {
               credit(var1, var9, "получил за проданные на маркете скины");
               var1.sendSystemMessage(Component.literal("§6[Маркет] §fПока вас не было, ваши скины купили: +" + var9 + " FP."));
            } catch (Throwable var7) {
               FLPV.LOGGER.warn("Skin market: payout to {} failed: {}", var1.getGameProfile().getName(), var7.toString());
               synchronized (FLPVSkinMarket.class) {
                  store().payouts.merge(var1.getUUID().toString(), var9, Long::sum);
                  save();
               }
            }
         }
      }
   }

   public static synchronized void addLotForTests(UUID var0, String var1, String var2, int var3) {
      FLPVSkinMarket.Lot var4 = new FLPVSkinMarket.Lot();
      var4.id = newId();
      var4.seller = var0.toString();
      var4.sellerName = var1;
      var4.skinId = newId();
      var4.key = var2;
      var4.price = var3;
      var4.at = System.currentTimeMillis();
      store().lots.add(var4);
      save();
   }

   public static synchronized List<FLPVSkinMarket.Lot> lotsForTests() {
      return new ArrayList<>(store().lots);
   }

   public static synchronized int foundForTests(UUID var0, String var1) {
      return foundOf(var0).getOrDefault(var1, 0);
   }

   public static synchronized long payoutForTests(UUID var0) {
      return store().payouts.getOrDefault(var0.toString(), 0L);
   }

   public static final class Found {
      public String gunId;
      public long at;
   }

   public static final class Lot {
      public String id;
      public String seller;
      public String sellerName;
      public String skinId;
      public String key;
      public int price;
      public long at;
   }

   public static final class Odds {
      public double[] chances = new double[]{79.92, 15.98, 3.2, 0.64, 0.26};
   }

   public static final class Owned {
      public String id;
      public String key;
      public long at;
   }

   private static final class Store {
      int version = 1;
      Map<String, List<FLPVSkinMarket.Owned>> owned = new HashMap<>();
      List<FLPVSkinMarket.Lot> lots = new ArrayList<>();
      Map<String, Long> payouts = new HashMap<>();
      Map<String, List<FLPVSkinMarket.Found>> found = new HashMap<>();
   }
}
