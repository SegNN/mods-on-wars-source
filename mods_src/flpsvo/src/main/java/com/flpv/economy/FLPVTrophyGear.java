package com.flpv.economy;

import com.flpv.apps.FLPVBank;
import com.flpv.contracts.FLPVJobUnits;
import com.flpv.data.FLPVTeam;
import com.flpv.gunsmith.FLPVRangeGun;
import com.flpv.kit.KitData;
import com.flpv.network.FLPVFactoryOpenS2CPacket;
import com.flpv.network.FLPVFactoryOrderC2SPacket;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.raid.SquareBots;
import com.flpv.server.FLPVPromotion;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogTypes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public final class FLPVTrophyGear {
   public static final double SHARE = 0.3;
   public static final int CATEGORY = 6;
   public static final String PREFIX = "trophy:";
   public static final String ALL = "trophy:all";

   private FLPVTrophyGear() {
   }

   private static String keyOf(CompoundTag var0) {
      if (var0 == null) {
         return "";
      } else {
         for (String var4 : new String[]{"GunId", "AmmoId", "AttachmentId"}) {
            if (var0.contains(var4, 8)) {
               return var4 + "=" + var0.getString(var4);
            }
         }

         return "";
      }
   }

   private static String keyOf(String var0) {
      if (var0 != null && !var0.isBlank()) {
         try {
            return keyOf(TagParser.parseTag(var0));
         } catch (Exception var2) {
            return "";
         }
      } else {
         return "";
      }
   }

   private static List<FLPVFactoryCatalog.Entry> linesOf(ItemStack var0, Map<String, List<FLPVFactoryCatalog.Entry>> var1) {
      if (var0 != null && !var0.isEmpty()) {
         ResourceLocation var2 = BuiltInRegistries.ITEM.getKey(var0.getItem());
         if (var2 == null) {
            return List.of();
         } else {
            List var3 = (List)var1.get(var2 + "|" + keyOf(var0.getTag()));
            return var3 == null ? List.of() : var3;
         }
      } else {
         return List.of();
      }
   }

   private static Map<String, List<FLPVFactoryCatalog.Entry>> index() {
      HashMap<String, List<FLPVFactoryCatalog.Entry>> var0 = new HashMap<>();

      for (FLPVFactoryCatalog.Entry var2 : FLPVFactoryCatalog.allUnfiltered()) {
         if (var2 != null && var2.itemId != null && !var2.itemId.isBlank() && ("WEAPON".equals(var2.category) || "ARMOR".equals(var2.category))) {
            var0.computeIfAbsent(var2.itemId + "|" + keyOf(var2.nbt), var0x -> new ArrayList<>()).add(var2);
         }
      }

      return var0;
   }

   static FLPVFactoryCatalog.Entry trophyLine(ItemStack var0, FLPVTeam var1, Map<String, List<FLPVFactoryCatalog.Entry>> var2) {
      if ((var1 == null || var1.isPlayable()) && !FLPVRangeGun.is(var0)) {
         if (SquareBots.isRaidLoot(var0)) {
            return null;
         } else if (KitData.fromLocker(var0)) {
            return null;
         } else {
            FLPVFactoryCatalog.Entry var3 = null;

            for (FLPVFactoryCatalog.Entry var5 : linesOf(var0, var2)) {
               FLPVTeam var6 = FLPVTeam.parse(var5.side);
               if (!var6.isPlayable() || var6 == var1) {
                  return null;
               }

               if (var3 == null || var5.enabled && !var3.enabled || var5.enabled == var3.enabled && var5.priceDollars > var3.priceDollars) {
                  var3 = var5;
               }
            }

            return var3;
         }
      } else {
         return null;
      }
   }

   public static int pricePerPiece(FLPVFactoryCatalog.Entry var0) {
      if (var0 == null) {
         return 0;
      } else {
         double var1 = Math.min(var0.priceDollars * 0.3 * FLPVJobIncome.earnMoney(), FLPVFactoryManager.shopDollars(var0, 1.0, true) * 0.6);
         return Math.max(1, (int)Math.floor(var1 / Math.max(1, var0.count)));
      }
   }

   public static boolean isTrophy(ServerPlayer var0, ItemStack var1) {
      return trophyLine(var1, FLPVTeams.teamOf(var0), index()) != null;
   }

   public static List<FLPVTrophyGear.Offer> traderOffers(ServerPlayer var0, double var1) {
      ArrayList var3 = new ArrayList();
      FLPVTeam var4 = FLPVPmcFaction.isMember(var0.getUUID()) ? null : FLPVTeams.teamOf(var0);
      if (var4 != null && !var4.isPlayable()) {
         return var3;
      } else {
         Map var5 = index();
         Inventory var6 = var0.getInventory();

         for (int var7 = 0; var7 < var6.items.size(); var7++) {
            ItemStack var8 = var6.getItem(var7);
            FLPVFactoryCatalog.Entry var9 = trophyLine(var8, var4, var5);
            if (var9 != null) {
               double var10 = var9.priceDollars * var1 * FLPVJobIncome.earnMoney();
               double var12 = FLPVFactoryManager.shopDollars(var9, 1.0, true) * var1;
               int var14 = (int)Math.min(1000000L, Math.round(Math.min(var10, var12) / Math.max(1, var9.count) * var8.getCount()));
               if (var14 > 0) {
                  var3.add(new FLPVTrophyGear.Offer(var7, var9, var8.getCount(), var14));
               }
            }
         }

         return var3;
      }
   }

   public static int sellToTrader(ServerPlayer var0, List<FLPVTrophyGear.Offer> var1) {
      long var2 = 0L;
      int var4 = 0;
      StringBuilder var5 = new StringBuilder();
      String var6 = var0.getGameProfile().getName();
      FLPVUserDataManager.UserData var7 = FLPVUserDataManager.getUserData(var0.getUUID(), var6);
      if (var7 == null) {
         return 0;
      } else {
         for (FLPVTrophyGear.Offer var9 : var1) {
            var0.getInventory().setItem(var9.slot(), ItemStack.EMPTY);
            var2 += var9.price();
            var4 += var9.count();
            if (var5.length() < 300) {
               var5.append(var5.length() == 0 ? "" : ", ").append(var9.entry().name).append(var9.count() > 1 ? " ×" + var9.count() : "");
            }
         }

         if (var2 <= 0L) {
            return 0;
         } else {
            int var10 = (int)Math.min(2147483647L, var2);
            FLPVBank.note(var6, "Сдача трофеев торговцу");
            var7.dollars = (int)Math.min(2147483647L, (long)var7.dollars + var10);
            FLPVUserDataManager.saveUserData(var0.getUUID(), var7);
            FLPVPromotion.addEarnings(var0.getUUID(), var10);
            FLPVJobUnits.task(var0, FLPVJobUnits.Job.TROPHY, var4);
            FLPVUserDataManager.triggerSync(var0);
            var0.getInventory().setChanged();
            var0.inventoryMenu.broadcastChanges();
            FLPVActionLog.log(
               FLPVLogTypes.Type.TROPHY_GEAR, var6, "Трофей", "Сдал снаряжение торговцу: " + var5 + " (" + var4 + " шт.). Выплата " + var10 + " $.", var10, "$"
            );
            return var10;
         }
      }
   }

   public static List<FLPVFactoryOpenS2CPacket.Item> offers(ServerPlayer var0) {
      ArrayList var1 = new ArrayList();
      FLPVTeam var2 = FLPVTeams.teamOf(var0);
      if (!var2.isPlayable()) {
         return var1;
      } else {
         Map var3 = index();
         Inventory var4 = var0.getInventory();

         for (int var5 = 0; var5 < var4.getContainerSize(); var5++) {
            ItemStack var6 = var4.getItem(var5);
            FLPVFactoryCatalog.Entry var7 = trophyLine(var6, var2, var3);
            if (var7 != null) {
               String var8 = var6.hasTag() && var6.getTag() != null ? var6.getTag().toString() : "";
               if (var8.length() > 2000) {
                  var8 = "";
               }

               String var9 = "trophy:" + var5 + ":" + Integer.toHexString((var7.id + "|" + var6.getCount()).hashCode());
               var1.add(new FLPVFactoryOpenS2CPacket.Item(var9, 6, var7.name, var7.itemId, var8, var6.getCount(), pricePerPiece(var7), 0, 0, "", 0));
            }
         }

         return var1;
      }
   }

   public static int sell(ServerPlayer var0, List<FLPVFactoryOrderC2SPacket.Line> var1) {
      FLPVTeam var2 = FLPVTeams.teamOf(var0);
      if (var2.isPlayable() && var1 != null) {
         Map<String, List<FLPVFactoryCatalog.Entry>> var3 = index();
         Inventory var4 = var0.getInventory();
         long var5 = 0L;
         int var7 = 0;
         StringBuilder var8 = new StringBuilder();
         LinkedHashSet<Integer> var9 = new LinkedHashSet<>();

         for (FLPVFactoryOrderC2SPacket.Line var11 : var1) {
            if (var11 != null && var11.id() != null && var11.id().startsWith("trophy:")) {
               if (var11.id().equals("trophy:all")) {
                  for (int var20 = 0; var20 < var4.getContainerSize(); var20++) {
                     var9.add(var20);
                  }
               } else {
                  try {
                     String var12 = var11.id().substring("trophy:".length());
                     int var13 = var12.indexOf(58);
                     var9.add(Integer.parseInt(var13 < 0 ? var12 : var12.substring(0, var13)));
                  } catch (NumberFormatException var15) {
                  }
               }
            }
         }

         for (int var18 : var9) {
            if (var18 >= 0 && var18 < var4.getContainerSize()) {
               ItemStack var21 = var4.getItem(var18);
               FLPVFactoryCatalog.Entry var22 = trophyLine(var21, var2, var3);
               if (var22 != null) {
                  int var14 = var21.getCount();
                  var5 += (long)pricePerPiece(var22) * var14;
                  var7 += var14;
                  if (var8.length() < 300) {
                     var8.append(var8.length() == 0 ? "" : ", ").append(var22.name).append(var14 > 1 ? " ×" + var14 : "");
                  }

                  var4.setItem(var18, ItemStack.EMPTY);
               }
            }
         }

         if (var5 <= 0L) {
            return 0;
         } else {
            int var17 = (int)Math.min(2147483647L, var5);
            FLPVUserDataManager.UserData var19 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
            if (var19 != null) {
               FLPVBank.note(var0.getGameProfile().getName(), "Сдача трофеев");
               var19.dollars = (int)Math.min(2147483647L, (long)var19.dollars + var17);
               FLPVUserDataManager.saveUserData(var0.getUUID(), var19);
               FLPVPromotion.addEarnings(var0.getUUID(), var17);
               FLPVJobUnits.task(var0, FLPVJobUnits.Job.TROPHY, var7);
            }

            FLPVUserDataManager.triggerSync(var0);
            var0.getInventory().setChanged();
            FLPVActionLog.log(
               FLPVLogTypes.Type.TROPHY_GEAR,
               var0.getGameProfile().getName(),
               "Трофей",
               "Сдал трофеи на заводе: " + var8 + " (" + var7 + " шт.). Выплата " + var17 + " $.",
               var17,
               "$"
            );
            return var17;
         }
      } else {
         return 0;
      }
   }

   public record Offer(int slot, FLPVFactoryCatalog.Entry entry, int count, int price) {
      public String key() {
         return "s:" + this.slot + ":" + Integer.toHexString((this.entry.id + "|" + this.count).hashCode());
      }
   }
}
