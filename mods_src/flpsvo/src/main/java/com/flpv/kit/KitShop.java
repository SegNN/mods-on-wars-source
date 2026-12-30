package com.flpv.kit;

import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVBank;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVFactoryCatalog;
import com.flpv.economy.FLPVFactoryManager;
import com.flpv.economy.FLPVFractureArmor;
import com.flpv.economy.FLPVPriceBook;
import com.flpv.economy.FLPVTreasury;
import com.flpv.economy.FLPVTreasuryLog;
import com.flpv.faction.FLPVFactionApp;
import com.flpv.kpz.FLPVKpz;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.server.FLPVRecruitPath;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogTypes;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public final class KitShop {
   public static final int C_STATE = 10;
   public static final int C_BUY = 11;
   public static final int S_STATE = 10;
   public static final int MAX_QTY = 10;
   private static final int S_RESULT = 2;
   private static final Map<UUID, Long> LAST_BUY = new ConcurrentHashMap<>();
   private static final int CURRENT = 3;
   private static KitShop.Config config;

   private KitShop() {
   }

   private static Map<String, Integer> defaults() {
      LinkedHashMap var0 = new LinkedHashMap();
      var0.put(KitSlot.HEADGEAR.name(), 250);
      var0.put(KitSlot.VEST.name(), 400);
      var0.put(KitSlot.VGHILLIE.name(), 120);
      var0.put(KitSlot.GLOVES.name(), 60);
      var0.put(KitSlot.WATCH.name(), 80);
      var0.put(KitSlot.FACE.name(), 40);
      var0.put(KitSlot.PANTS.name(), 50);
      var0.put(KitSlot.NVG.name(), 220);
      return var0;
   }

   private static Map<String, Integer> itemDefaults() {
      LinkedHashMap var0 = new LinkedHashMap();
      var0.put("flpv:kit_gaiter_skull", 200);
      var0.put("flpv:kit_nvg_pvs14", 100);
      var0.put("flpv:kit_nvg_pvs31", 220);
      var0.put("flpv:kit_nvg_gpnvg", 350);
      return var0;
   }

   private static Map<String, Integer> startPrices() {
      Map var0 = itemDefaults();
      var0.putAll(KitFpSets.prices());
      return var0;
   }

   private static Path file() {
      return FLPVJson.dir().resolve("kit_shop.json");
   }

   public static synchronized KitShop.Config config() {
      if (config != null) {
         return config;
      } else {
         KitShop.Config var0 = FLPVJson.read(file(), KitShop.Config.class);
         boolean var1 = var0 == null;
         if (var0 == null) {
            var0 = new KitShop.Config();
         }

         if (var0.slotPrices == null) {
            var0.slotPrices = new LinkedHashMap<>();
         }

         if (var0.itemPrices == null) {
            var0.itemPrices = new LinkedHashMap<>();
         }

         if (var0.version < 2) {
            for (Entry var3 : itemDefaults().entrySet()) {
               var0.itemPrices.putIfAbsent((String)var3.getKey(), (Integer)var3.getValue());
            }
         }

         if (var0.version < 3) {
            for (Entry var6 : KitFpSets.prices().entrySet()) {
               var0.itemPrices.putIfAbsent((String)var6.getKey(), (Integer)var6.getValue());
            }
         }

         if (var0.version < 3) {
            var0.version = 3;
            var1 = true;
         }

         for (Entry var7 : defaults().entrySet()) {
            if (var0.slotPrices.putIfAbsent((String)var7.getKey(), (Integer)var7.getValue()) == null) {
               var1 = true;
            }
         }

         if (var1) {
            FLPVJson.write(file(), var0, true);
         }

         config = var0;
         return var0;
      }
   }

   public static KitFaction side(ServerPlayer var0) {
      return !var0.hasPermissions(2) && !var0.isCreative() ? KitServer.sideOf(var0) : KitFaction.ANY;
   }

   public static boolean mayHave(ServerPlayer var0, KitCatalog.Entry var1) {
      if (var0 != null && var1 != null && var1.item() != null) {
         return !KitCatalog.openTo(var1, side(var0), KitServer.pmc(var0)) ? false : fpAllowed(var0, KitCatalog.fp(var1.id()));
      } else {
         return false;
      }
   }

   private static boolean beretAllowed(ServerPlayer var0, FLPVFractureArmor.Item var1) {
      if (!var0.hasPermissions(2) && !FLPVFactionApp.isLeader(var0)) {
         UUID var2 = var0.getUUID();
         return FLPVUnits.commandedUnit(var2, FLPVTeams.teamOf(var0)) != FLPVRanks.Subdivision.NONE
            ? true
            : "beret_vp".equals(var1.id()) && FLPVUnits.getUnit(var2) == FLPVRanks.Subdivision.VP;
      } else {
         return true;
      }
   }

   public static boolean fpAllowed(ServerPlayer var0, FLPVFractureArmor.Item var1) {
      if (var1 == null) {
         return true;
      } else if (KitCatalog.BERETS.contains(var1.id())) {
         return beretAllowed(var0, var1);
      } else if (var0.hasPermissions(2)) {
         return true;
      } else if (FLPVFractureArmor.ISIS_GEAR.contains(var1.itemId())) {
         return false;
      } else {
         String var2 = var1.side() == null ? "" : var1.side().toLowerCase(Locale.ROOT);
         FLPVOrgs.Org var3 = FLPVOrgs.of(var0.getUUID());
         if (!"pmc".equals(var2) || var3 != null && var3.isPmc()) {
            return "sso".equals(var2) && !FLPVFractureArmor.ssoLine(var0, var1) ? false : FLPVFractureArmor.postAllows(var0, var1.post());
         } else {
            return false;
         }
      }
   }

   public static boolean pmcFree(KitCatalog.Entry var0) {
      return var0 != null && KitCatalog.counted(var0) && var0.slot() != KitSlot.NVG && !KitFpSets.vision(var0.id());
   }

   static boolean freeFor(ServerPlayer var0, KitCatalog.Entry var1) {
      return pmcFree(var1) && FLPVPmcFaction.isMember(var0.getUUID());
   }

   public static List<KitCatalog.Entry> offers(ServerPlayer var0) {
      ArrayList var1 = new ArrayList();

      for (KitCatalog.Entry var3 : KitCatalog.countedLines()) {
         if (mayHave(var0, var3) && !freeFor(var0, var3) && price(var0, var3) > 0) {
            var1.add(var3);
         }
      }

      return var1;
   }

   public static int price(ServerPlayer var0, KitCatalog.Entry var1) {
      KitShop.Config var2 = config();
      Integer var3 = var2.itemPrices.get(var1.id().toString());
      if (var3 != null) {
         return Math.max(0, var3);
      } else {
         FLPVFractureArmor.Item var4 = KitCatalog.fp(var1.id());
         if (var4 == null) {
            Integer var10 = var2.slotPrices.get(var1.slot().name());
            return var10 == null ? 0 : Math.max(0, var10);
         } else {
            boolean var5 = FLPVPmcFaction.isMember(var0.getUUID());
            boolean var6 = !var5 && FLPVFactoryManager.isSso(var0);
            FLPVFactoryCatalog.Entry var7 = FLPVFactoryCatalog.get(var4.entryId());
            if (var7 != null && !var7.enabled) {
               return 0;
            } else if (var7 != null) {
               return FLPVFactoryManager.dollarsFor(var7, 1.0, var5, var6);
            } else {
               int var8 = FLPVFractureArmor.price(var4, FLPVPriceBook.config());
               int var9 = FLPVFactoryManager.gearPrice(FLPVFactoryManager.shopPrice(var8, 1.0, var5));
               return var6 ? FLPVFactoryManager.ssoPrice(FLPVFactoryManager.gearPrice(FLPVFactoryManager.shopPrice(var8, 1.0, true)), var9) : var9;
            }
         }
      }
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 10) {
         sendState(var0);
      } else if (var1 == 20 || var1 == 21) {
         KitDonate.handle(var0, var1, var2);
      } else if (var1 == 11) {
         String var3 = var2.readUtf(80);
         String var4 = var2.readUtf(32);
         int var5 = var2.readVarInt();
         boolean var6 = var2.isReadable() && var2.readBoolean();
         long var7 = System.currentTimeMillis();
         Long var9 = LAST_BUY.get(var0.getUUID());
         if (var9 == null || var7 - var9 >= 400L) {
            LAST_BUY.put(var0.getUUID(), var7);
            String var10 = buy(var0, var3, var4, var5, var6);
            FLPVApps.send(var0, "mask", 2, var1x -> {
               var1x.writeBoolean(var10 == null);
               var1x.writeUtf(var10 == null ? "Куплено! Вещь в шкафчике: надевается в раздевалке (СНАРЯЖЕНИЕ)." : var10, 120);
            });
            sendState(var0);
            if (var10 == null) {
               KitServer.syncStock(var0);
               FLPVRecruitPath.onKitBought(var0);
            }
         }
      }
   }

   private static KitShop.Purse purse(ServerPlayer var0) {
      FLPVOrgs.Org var1 = FLPVOrgs.of(var0.getUUID());
      if (var1 != null && var1.isPmc()) {
         return var0.getUUID().toString().equals(var1.leader) ? new KitShop.Purse(FLPVTeam.NONE, FLPVRanks.Subdivision.NONE, var1) : null;
      } else {
         FLPVRanks.Subdivision var2 = FLPVBank.purseOf(var0);
         return var2 == null ? null : new KitShop.Purse(FLPVTeams.teamOf(var0), var2, null);
      }
   }

   private static String payCommon(ServerPlayer var0, KitShop.Purse var1, long var2, String var4) {
      if (var1 == null) {
         return "Казной платят генерал, его заместители и командиры подразделений.";
      } else if (!FLPVKpz.isCuffed(var0.getUUID()) && !FLPVKpz.isJailed(var0.getUUID())) {
         if (var1.dollars() < var2) {
            return "Не хватает денег в казне: нужно " + var2 + " $, есть " + var1.dollars() + " $.";
         } else {
            int var5 = var1.left();
            if (var2 > var5) {
               return "Лимит подразделения на броню из казны " + FLPVBank.config().commanderArmourPerDay + " $ в сутки, осталось " + var5 + " $.";
            } else {
               String var6 = var0.getGameProfile().getName();
               String var7 = "военторг: " + var4;
               if (var1.org() != null) {
                  if (!FLPVOrgs.spendTreasury(var1.org().id, var2, 0, var6, var7)) {
                     return "Казна ЧВК изменилась: попробуйте ещё раз.";
                  }
               } else {
                  if (!FLPVTreasury.takeDollars(var1.team(), var2)) {
                     return "Казна изменилась: попробуйте ещё раз.";
                  }

                  FLPVBank.armour(var1.team(), var1.unit(), var2);
                  boolean var8 = var1.unit() != FLPVRanks.Subdivision.NONE;
                  FLPVTreasuryLog.record(var1.team(), 0, FLPVTreasuryLog.Kind.SPEND, var6, -var2, 0, (var8 ? var1.unit().getTag() + ", " : "") + var7);
                  FLPVTreasury.syncTeam(var0.server, var1.team());
               }

               FLPVActionLog.log(
                  FLPVLogTypes.Type.TREASURY_ORDER,
                  var6,
                  var1.org() != null ? "Казна ЧВК " + var1.org().name : "Казна " + var1.team().label(),
                  var6 + " купил снаряжение в военторге за счёт казны: " + var4 + ", списано " + var2 + " $",
                  -var2,
                  "$"
               );
               return null;
            }
         }
      } else {
         return "Задержанный (в наручниках или в КПЗ) не распоряжается казной.";
      }
   }

   public static String buy(ServerPlayer var0, String var1, String var2, int var3) {
      return buy(var0, var1, var2, var3, false);
   }

   public static String buy(ServerPlayer var0, String var1, String var2, int var3, boolean var4) {
      if (var3 >= 1 && var3 <= 10) {
         ResourceLocation var5 = ResourceLocation.tryParse(var1 == null ? "" : var1);
         KitCatalog.Entry var6 = var5 == null ? null : KitCatalog.findCounted(var5);
         if (var6 != null && var6.item() != null) {
            String var7 = FLPVRecruitPath.shopRefusal(var0, var6.slot());
            if (var7 != null) {
               return var7;
            } else if (!mayHave(var0, var6)) {
               return "Это снаряжение не для вас: его носит другая сторона или должность.";
            } else if (freeFor(var0, var6)) {
               return "Для ЧВК это бесплатно: наденьте в шкафчике, раздел СНАРЯЖЕНИЕ.";
            } else {
               KitCamo var8 = null;
               KitPiece var9 = var6.piece();
               if (var9 != null && !var9.camos().isEmpty()) {
                  var8 = KitCamo.byId(var2);
                  if (var8 == null || !KitCatalog.camos(var6, side(var0), KitServer.pmc(var0)).contains(var8)) {
                     return "Такого цвета у этой вещи нет.";
                  }
               }

               int var10 = price(var0, var6);
               long var11 = (long)var10 * var3;
               if (var10 > 0 && var11 <= 2147483647L) {
                  String var13 = KitStock.key(var6.id(), var8);
                  if (KitStock.count(var0.getUUID(), var13) + var3 > 999) {
                     return "В шкафчике уже слишком много таких вещей.";
                  } else {
                     String var14 = var0.getGameProfile().getName();
                     String var15 = var6.item().getDescription().getString() + (var8 == null ? "" : " (" + var8.title.toLowerCase(Locale.ROOT) + ")");
                     if (var4) {
                        String var20 = payCommon(var0, purse(var0), var11, var15 + " ×" + var3);
                        if (var20 == null) {
                           KitStock.add(var0.getUUID(), var13, var3);
                        }

                        return var20;
                     } else {
                        synchronized (FLPVUserDataManager.class) {
                           FLPVUserDataManager.UserData var17 = FLPVUserDataManager.getUserData(var0.getUUID(), var14);
                           if (var17 == null) {
                              return "Данные игрока недоступны.";
                           }

                           if (var17.dollars < var11) {
                              return "Не хватает денег: нужно " + var11 + " $, у вас " + var17.dollars + " $.";
                           }

                           FLPVBank.note(var14, "Военторг: снаряжение");
                           var17.dollars -= (int)var11;
                           FLPVUserDataManager.saveUserData(var0.getUUID(), var17);
                           KitStock.add(var0.getUUID(), var13, var3);
                        }

                        FLPVUserDataManager.triggerSync(var0);
                        FLPVActionLog.log(var14, "Военторг", "покупка", var15 + " ×" + var3 + " за " + var11 + " $ (в шкафчик)");
                        return null;
                     }
                  }
               } else {
                  return "Сейчас это не продаётся.";
               }
            }
         } else {
            return "Такого товара нет.";
         }
      } else {
         return "Количество: от 1 до 10.";
      }
   }

   public static void sendState(ServerPlayer var0) {
      KitFaction var1 = side(var0);
      FLPVUserDataManager.UserData var2 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      int var3 = var2 == null ? 0 : var2.dollars;
      List<KitCatalog.Entry> var4 = offers(var0);
      ArrayList<Integer> var5 = new ArrayList<>();

      for (KitCatalog.Entry var7 : var4) {
         var5.add(price(var0, var7));
      }

      Map var8 = KitStock.all(var0.getUUID());
      KitShop.Purse var9 = purse(var0);
      FLPVApps.send(var0, "mask", 10, var7x -> {
         var7x.writeByte(var1.ordinal());
         var7x.writeInt(var3);
         var7x.writeVarInt(var4.size());

         for (int var8x = 0; var8x < var4.size(); var8x++) {
            KitCatalog.Entry var9x = (KitCatalog.Entry)var4.get(var8x);
            var7x.writeUtf(var9x.id().toString(), 80);
            var7x.writeVarInt(var9x.slot().ordinal());
            var7x.writeVarInt((Integer)var5.get(var8x));
         }

         KitNetwork.writeStock(var7x, var8);
         var7x.writeBoolean(KitServer.pmc(var0));
         var7x.writeUtf(var9 == null ? "" : var9.label(), 40);
         var7x.writeLong(var9 == null ? 0L : var9.dollars());
         var7x.writeInt(var9 == null ? 0 : var9.left());
      });
   }

   public static void testReset() {
      LAST_BUY.clear();
      config = null;
   }

   public static final class Config {
      public int version = 3;
      public Map<String, Integer> slotPrices = KitShop.defaults();
      public Map<String, Integer> itemPrices = KitShop.startPrices();
   }

   private record Purse(FLPVTeam team, FLPVRanks.Subdivision unit, FLPVOrgs.Org org) {
      String label() {
         return this.org != null ? "КАЗНА ЧВК" : "КАЗНА ФРАКЦИИ";
      }

      long dollars() {
         return Math.max(0L, this.org != null ? this.org.dollars : FLPVTreasury.dollars(this.team));
      }

      int left() {
         return this.org != null ? Integer.MAX_VALUE : FLPVBank.armourLeft(this.team, this.unit);
      }
   }
}
