package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.apps.FLPVBank;
import com.flpv.contracts.FLPVJobUnits;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.industry.FLPVIndustry;
import com.flpv.industry.FLPVIndustryQuality;
import com.flpv.knock.FLPVKnockState;
import com.flpv.network.FLPVMineOpenS2CPacket;
import com.flpv.network.FLPVMineSellC2SPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVNpcResultS2CPacket;
import com.flpv.network.FLPVPacketLimiter;
import com.flpv.server.FLPVPromotion;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVMineManager {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final double MAX_DIST_SQR = 36.0;
   private static final int MAX_SELL_LINES = 24;
   private static final int MAX_SELL_PER_LINE = 100000;
   public static final List<String> ALLOWED = List.of("minecraft:diamond_ore", "minecraft:gold_ore", "minecraft:iron_ore", "minecraft:coal_ore");
   private static final Map<String, FLPVMineManager.OreOffer> OFFERS = new LinkedHashMap<>();
   private static boolean loaded = false;
   private static final Map<UUID, Long> LAST_SELL = new ConcurrentHashMap<>();
   public static final String APP = "mine";
   public static final int C_PICKAXE = 1;
   private static final String PICKAXE = "gear:pickaxe";
   public static final long HOUR_CAP = 1000L;
   static final Map<UUID, long[]> SOLD = new ConcurrentHashMap<>();

   private FLPVMineManager() {
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         Path var0 = null;
         boolean var1 = false;

         try {
            Path var2 = FMLPaths.CONFIGDIR.get().resolve("flpv");
            Files.createDirectories(var2);
            var0 = var2.resolve("mine_prices.json");
            if (Files.exists(var0)) {
               try (BufferedReader var3 = Files.newBufferedReader(var0, StandardCharsets.UTF_8)) {
                  FLPVMineManager.PriceFile var4 = (FLPVMineManager.PriceFile)GSON.fromJson(var3, FLPVMineManager.PriceFile.class);
                  if (var4 != null && var4.offers != null) {
                     for (FLPVMineManager.OreOffer var6 : var4.offers) {
                        if (var6 == null || var6.itemId == null) {
                           var1 = true;
                        } else if (ALLOWED.contains(var6.itemId) && var6.pricePerItem > 0) {
                           OFFERS.put(var6.itemId, var6);
                        } else {
                           var1 = true;
                        }
                     }

                     if (var4.version < 5) {
                        OFFERS.clear();
                        var1 = true;
                     }
                  } else {
                     var1 = true;
                  }
               } catch (Exception var13) {
                  OFFERS.clear();
                  var1 = true;
               }
            } else {
               var1 = true;
            }
         } catch (Exception var14) {
            FLPV.LOGGER.error("Failed to load mine prices", var14);
         }

         for (FLPVMineManager.OreOffer var17 : defaults()) {
            if (!OFFERS.containsKey(var17.itemId)) {
               OFFERS.put(var17.itemId, var17);
               var1 = true;
            }
         }

         LinkedHashMap var16 = new LinkedHashMap();

         for (String var20 : ALLOWED) {
            FLPVMineManager.OreOffer var22 = OFFERS.get(var20);
            if (var22 != null) {
               var16.put(var20, var22);
            }
         }

         OFFERS.clear();
         OFFERS.putAll(var16);
         if (var1 && var0 != null) {
            try {
               FLPVMineManager.PriceFile var19 = new FLPVMineManager.PriceFile();
               var19.offers.addAll(OFFERS.values());
               Path var21 = var0.resolveSibling("mine_prices.json.tmp");

               try (BufferedWriter var23 = Files.newBufferedWriter(var21, StandardCharsets.UTF_8)) {
                  GSON.toJson(var19, var23);
               }

               Files.move(var21, var0, StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception var11) {
               FLPV.LOGGER.error("Failed to write mine prices", var11);
            }
         }
      }
   }

   private static List<FLPVMineManager.OreOffer> defaults() {
      ArrayList var0 = new ArrayList();
      var0.add(new FLPVMineManager.OreOffer("minecraft:coal_ore", "Угольная руда", 10, "Руда"));
      var0.add(new FLPVMineManager.OreOffer("minecraft:iron_ore", "Железная руда", 20, "Руда"));
      var0.add(new FLPVMineManager.OreOffer("minecraft:gold_ore", "Золотая руда", 38, "Руда"));
      var0.add(new FLPVMineManager.OreOffer("minecraft:diamond_ore", "Алмазная руда", 95, "Руда"));
      return var0;
   }

   private static synchronized List<FLPVMineManager.OreOffer> offers() {
      ensureLoaded();
      return new ArrayList<>(OFFERS.values());
   }

   public static void open(ServerPlayer var0, FLPVDummyEntity var1) {
      if (var0 != null && var1 != null) {
         sendOpen(var0, var1.getId());
         double var2 = qualityOf(var1);
         if (var2 < 0.999) {
            int var4 = FLPVIndustryQuality.percent(var2);
            reply(
               var0,
               FLPVIndustryQuality.mineBuys(var2),
               FLPVIndustryQuality.mineBuys(var2)
                  ? "Шахта повреждена (" + var4 + " % прочности): руда оплачивается на " + (100 - var4) + " % ниже."
                  : "Шахта разрушена (" + var4 + " % прочности): руду не скупают до ремонта (нужно от 25 %)."
            );
         }
      }
   }

   private static double qualityOf(Entity var0) {
      return FLPVIndustry.qualityAt(var0.level().dimension().location().toString(), var0.getX(), var0.getY(), var0.getZ(), "mine");
   }

   private static void sendOpen(ServerPlayer var0, int var1) {
      Entity var2 = var0.level().getEntity(var1);
      double var3 = var2 == null ? 1.0 : qualityOf(var2);
      double var5 = FLPVUnitPerks.workMultiplier(var0) * FLPVJobIncome.moneyFactor();
      ArrayList var7 = new ArrayList();

      for (FLPVMineManager.OreOffer var9 : offers()) {
         if (ALLOWED.contains(var9.itemId)) {
            Item var10 = itemOf(var9.itemId);
            if (var10 != null) {
               var7.add(
                  new FLPVMineOpenS2CPacket.Entry(
                     var9.itemId,
                     var9.name != null ? var9.name : var9.itemId,
                     (int)Math.max(1L, Math.round(FLPVIndustryQuality.minePrice(var9.pricePerItem, var3) * var5)),
                     var9.group != null ? var9.group : "Руда",
                     countOf(var0, var10)
                  )
               );
            }
         }
      }

      FLPVUserDataManager.UserData var11 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      FLPVNetwork.CHANNEL
         .send(PacketDistributor.PLAYER.with(() -> var0), new FLPVMineOpenS2CPacket(var1, var11 != null ? var11.dollars : 0, var7, pickaxePrice()));
   }

   private static int pickaxePrice() {
      FLPVFactoryCatalog.Entry var0 = FLPVFactoryCatalog.get("gear:pickaxe");
      return var0 != null && var0.enabled ? Math.max(1, FLPVFactoryManager.shopDollars(var0, 1.0, false)) : 0;
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 1) {
         int var3 = var2.readInt();
         int var4 = var2.readVarInt();
         if (FLPVPacketLimiter.allow(var0, "minepick", 2.0, 4.0)) {
            if (var0.isAlive() && !FLPVKnockState.isKnocked(var0.getUUID())) {
               if (var0.level().getEntity(var3) instanceof FLPVDummyEntity var5 && var5.isMine() && !(var0.distanceToSqr(var5) > 36.0) && var5.pmcAllows(var0)) {
                  int var10 = pickaxePrice();
                  ItemStack var7 = var10 <= 0 ? ItemStack.EMPTY : FLPVFactoryCatalog.buildStack(FLPVFactoryCatalog.get("gear:pickaxe"), 1);
                  String var8 = var0.getGameProfile().getName();
                  FLPVUserDataManager.UserData var9 = FLPVUserDataManager.getUserData(var0.getUUID(), var8);
                  if (var7.isEmpty() || var9 == null) {
                     reply(var0, false, "Кирок сейчас нет.");
                  } else if (var10 != var4) {
                     reply(var0, false, "Цена изменилась: " + var10 + " $.");
                     sendOpen(var0, var3);
                  } else if (var0.getInventory().getFreeSlot() < 0) {
                     reply(var0, false, "Нет места в инвентаре.");
                  } else if (var9.dollars < var10) {
                     reply(var0, false, "Не хватает денег: нужно " + var10 + " $.");
                  } else {
                     FLPVBank.note(var8, "Шахтёр: кирка");
                     var9.dollars -= var10;
                     FLPVUserDataManager.saveUserData(var0.getUUID(), var9);
                     FLPVUserDataManager.triggerSync(var0);
                     var0.getInventory().add(var7);
                     var0.inventoryMenu.broadcastChanges();
                     FLPVActionLog.log(var8, "Шахтёр", "покупка", "Кирка за " + var10 + " $");
                     reply(var0, true, "Кирка куплена за " + var10 + " $.");
                     sendOpen(var0, var3);
                  }
               } else {
                  reply(var0, false, "Подойдите к шахтёру.");
               }
            }
         }
      }
   }

   public static void sell(ServerPlayer var0, int var1, List<FLPVMineSellC2SPacket.SellLine> var2) {
      if (var0 != null && var0.isAlive() && var2 != null && !var2.isEmpty() && var2.size() <= 24) {
         if (var0.level().getEntity(var1) instanceof FLPVDummyEntity var4 && var4.isMine() && !(var0.distanceToSqr(var4) > 36.0) && var4.pmcAllows(var0)) {
            long var5 = System.currentTimeMillis();
            Long var7 = LAST_SELL.get(var0.getUUID());
            if (var7 == null || var5 - var7 >= 250L) {
               LAST_SELL.put(var0.getUUID(), var5);
               double var8 = qualityOf(var4);
               if (!FLPVIndustryQuality.mineBuys(var8)) {
                  reply(var0, false, "Шахта разрушена (" + FLPVIndustryQuality.percent(var8) + " % прочности): руду не скупают до ремонта.");
               } else {
                  ensureLoaded();
                  double var10 = FLPVSkills.multiplier(var0.getUUID(), FLPVSkills.Skill.MINE);
                  double var12 = FLPVUnitPerks.workMultiplier(var0) * var10 * FLPVJobIncome.moneyFactor();
                  long var14 = FLPVJobIncome.cap(FLPVUnitPerks.mineCap(var0, 1000L) + FLPVSkills.limitBonus(var0.getUUID(), FLPVSkills.Skill.MINE));
                  long var16 = 0L;
                  int var18 = 0;
                  ArrayList<Object[]> var19 = new ArrayList<>();
                  LinkedHashMap<String, Integer> var20 = new LinkedHashMap<>();

                  for (FLPVMineSellC2SPacket.SellLine var22 : var2) {
                     if (var22.qty() > 0 && var22.qty() <= 100000) {
                        var20.merge(var22.itemId(), var22.qty(), Integer::sum);
                     }
                  }

                  for (Entry var29 : var20.entrySet()) {
                     if (ALLOWED.contains(var29.getKey())) {
                        FLPVMineManager.OreOffer var23 = OFFERS.get(var29.getKey());
                        Item var24 = var23 == null ? null : itemOf(var23.itemId);
                        if (var24 != null) {
                           int var25 = countOf(var0, var24);
                           int var26 = Math.min((Integer)var29.getValue(), var25);
                           if (var26 > 0) {
                              var19.add(new Object[]{var24, var26});
                              var16 += Math.round((double)var26 * FLPVIndustryQuality.minePrice(var23.pricePerItem, var8) * var12);
                              var18 += var26;
                           }
                        }
                     }
                  }

                  if (var19.isEmpty()) {
                     reply(var0, false, "Нечего продавать.");
                  } else {
                     long var28 = var14 - soldInHour(var0.getUUID());
                     boolean var30 = false;
                     if (var16 > Math.max(0L, var28)) {
                        long var31 = Math.max(0L, var28);
                        var16 = var31 + Math.round((var16 - var31) * 0.3);
                        var30 = true;
                     }

                     FLPVUserDataManager.UserData var32 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
                     if (var32 != null && var16 + var32.dollars <= 2147483647L) {
                        addSold(var0.getUUID(), var16);

                        for (Object[] var34 : var19) {
                           removeItems(var0, (Item)var34[0], (Integer)var34[1]);
                        }

                        FLPVBank.note(var0.getGameProfile().getName(), "Продажа руды");
                        var32.dollars += (int)var16;
                        FLPVUserDataManager.saveUserData(var0.getUUID(), var32);
                        FLPVPromotion.addEarnings(var0.getUUID(), var16);
                        FLPVUserDataManager.triggerSync(var0);
                        var0.containerMenu.broadcastChanges();
                        FLPVJobUnits.done(var0, FLPVJobUnits.Job.ORE, var18);
                        reply(
                           var0,
                           true,
                           "Продано: "
                              + var18
                              + " шт. Получено: "
                              + var16
                              + " $"
                              + (var30 ? " (лимит " + var14 + " $ в час выбран: сверх него " + FLPVJobIncome.overCapPercent() + " %)" : "")
                        );
                        sendOpen(var0, var1);
                     } else {
                        reply(var0, false, "Баланс долларов переполнен.");
                     }
                  }
               }
            }
         } else {
            reply(var0, false, "Подойдите к терминалу шахты.");
         }
      }
   }

   private static long soldInHour(UUID var0) {
      long[] var1 = SOLD.get(var0);
      return var1 != null && System.currentTimeMillis() - var1[0] <= 3600000L ? var1[1] : 0L;
   }

   private static void addSold(UUID var0, long var1) {
      long var3 = System.currentTimeMillis();
      SOLD.compute(var0, (var4, var5) -> var5 != null && var3 - var5[0] <= 3600000L ? new long[]{var5[0], var5[1] + var1} : new long[]{var3, var1});
   }

   public static void testResetSold() {
      SOLD.clear();
   }

   private static void reply(ServerPlayer var0, boolean var1, String var2) {
      FLPVUserDataManager.UserData var3 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      FLPVNetwork.CHANNEL
         .send(
            PacketDistributor.PLAYER.with(() -> var0),
            new FLPVNpcResultS2CPacket(
               var1,
               var2,
               var3 != null ? var3.dollars : 0,
               FLPVMaterials.get(var0),
               FLPVTeams.teamOf(var0).isPlayable() ? FLPVMaterials.faction(FLPVTeams.teamOf(var0)) : 0
            )
         );
   }

   private static Item itemOf(String var0) {
      if (var0 == null) {
         return null;
      } else {
         ResourceLocation var1 = ResourceLocation.tryParse(var0);
         if (var1 == null) {
            return null;
         } else {
            Item var2 = (Item)BuiltInRegistries.ITEM.get(var1);
            return var2 == Items.AIR ? null : var2;
         }
      }
   }

   private static int countOf(ServerPlayer var0, Item var1) {
      int var2 = 0;
      Inventory var3 = var0.getInventory();

      for (int var4 = 0; var4 < var3.getContainerSize(); var4++) {
         ItemStack var5 = var3.getItem(var4);
         if (!var5.isEmpty() && var5.getItem() == var1) {
            var2 += var5.getCount();
         }
      }

      return var2;
   }

   private static void removeItems(ServerPlayer var0, Item var1, int var2) {
      Inventory var3 = var0.getInventory();
      int var4 = var2;

      for (int var5 = 0; var5 < var3.getContainerSize() && var4 > 0; var5++) {
         ItemStack var6 = var3.getItem(var5);
         if (!var6.isEmpty() && var6.getItem() == var1) {
            int var7 = Math.min(var4, var6.getCount());
            var6.shrink(var7);
            var4 -= var7;
         }
      }

      var3.setChanged();
   }

   public static void onPlayerLeave(UUID var0) {
      LAST_SELL.remove(var0);
   }

   public static final class OreOffer {
      public String itemId;
      public String name;
      public int pricePerItem;
      public String group = "Руда";

      public OreOffer() {
      }

      public OreOffer(String var1, String var2, int var3, String var4) {
         this.itemId = var1;
         this.name = var2;
         this.pricePerItem = var3;
         this.group = var4;
      }
   }

   private static final class PriceFile {
      int version = 5;
      List<FLPVMineManager.OreOffer> offers = new ArrayList<>();
   }
}
