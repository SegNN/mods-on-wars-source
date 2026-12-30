package com.flpv.supplier;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.contracts.FLPVJobUnits;
import com.flpv.convoy.FLPVConvoys;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVAmmoRules;
import com.flpv.economy.FLPVArsenal;
import com.flpv.economy.FLPVBattleCoins;
import com.flpv.economy.FLPVFactoryCatalog;
import com.flpv.economy.FLPVFactoryManager;
import com.flpv.economy.FLPVFractureArmor;
import com.flpv.economy.FLPVJobIncome;
import com.flpv.economy.FLPVMaterials;
import com.flpv.economy.FLPVPriceBook;
import com.flpv.economy.FLPVResearch;
import com.flpv.economy.FLPVTreasury;
import com.flpv.economy.FLPVTreasuryLog;
import com.flpv.economy.FLPVTrophies;
import com.flpv.economy.FLPVUnitPerks;
import com.flpv.economy.FLPVUnitTreasury;
import com.flpv.entity.FLPVCrateEntity;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.haul.FLPVHaul;
import com.flpv.org.FLPVOrgCommands;
import com.flpv.org.FLPVOrgResearch;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVAreas;
import com.flpv.server.FLPVCommandRoles;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.admin.FLPVActionLog;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

public final class FLPVSupplier {
   public static final String APP = "sup";
   static final int OP_OPEN = 1;
   static final int OP_ORDER = 2;
   static final int OP_REFRESH = 3;
   static final int OP_CANCEL = 4;
   public static final int S_CATALOG = 1;
   public static final int S_MARKS = 2;
   public static final int S_ORDERS = 3;
   public static final int S_RESULT = 4;
   public static final String PENDING = "PENDING";
   public static final String WORLD = "WORLD";
   public static final String DELIVERED = "DELIVERED";
   public static final String LOST = "LOST";
   public static final String CANCELLED = "CANCELLED";
   private static final Set<String> WARNED_OUTSIDE = ConcurrentHashMap.newKeySet();
   private static long lastNeutralAt;
   static final String ORDER_DENIED = "Заказывать поставки могут командир и заместители (от лейтенанта) подразделения, командир ССО или генерал фракции";
   private static FLPVSupplier.Config config;
   private static boolean loaded;
   private static boolean dirty;
   private static int nextId = 1;
   private static final List<FLPVSupplier.Order> ORDERS = new ArrayList<>();
   private static final Map<UUID, Long> LAST_ORDER = new HashMap<>();
   private static final Map<UUID, Integer> LAST_MARKS = new HashMap<>();
   private static final Set<UUID> HAS_MARKS = new HashSet<>();
   public static final int NEUTRAL_FACTION_MATERIALS = 100;
   public static final int NEUTRAL_PLAYER_DOLLARS = 500;
   public static final int NEUTRAL_PLAYER_MATERIALS = 500;
   public static final long REVIVE_MS = 259200000L;
   public static final long NEUTRAL_BURN_MS = 3600000L;
   public static final double PMC_MARGIN = 50.0;

   private FLPVSupplier() {
   }

   public static synchronized FLPVSupplier.Config config() {
      if (config == null) {
         Path var0 = FLPVJson.dir().resolve("supplier.json");
         config = FLPVJson.read(var0, FLPVSupplier.Config.class);
         if (config == null) {
            config = new FLPVSupplier.Config();
            FLPVJson.write(var0, config, true);
         }
      }

      return config;
   }

   private static Path file() {
      return FLPVJson.dir().resolve("supply_orders.json");
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         FLPVSupplier.FileState var0 = FLPVJson.read(file(), FLPVSupplier.FileState.class);
         if (var0 != null) {
            nextId = Math.max(1, var0.nextId);
            lastNeutralAt = var0.lastNeutralAt;
            if (var0.orders != null) {
               for (FLPVSupplier.Order var2 : var0.orders) {
                  if (var2 != null && var2.state != null) {
                     ORDERS.add(var2);
                  }
               }
            }
         }
      }
   }

   public static synchronized void flush() {
      FLPVSupplierCatalog.flush();
      if (loaded && dirty) {
         FLPVSupplier.FileState var0 = new FLPVSupplier.FileState();
         var0.nextId = nextId;
         var0.lastNeutralAt = lastNeutralAt;
         ArrayList var1 = new ArrayList();
         int var2 = 0;

         for (int var3 = ORDERS.size() - 1; var3 >= 0; var3--) {
            FLPVSupplier.Order var4 = ORDERS.get(var3);
            boolean var5 = var4.state.equals("PENDING") || var4.state.equals("WORLD") || recentlyLost(var4, System.currentTimeMillis());
            if (var5 || var2++ < 40) {
               var1.add(0, var4);
            }
         }

         var0.orders = var1;
         ORDERS.clear();
         ORDERS.addAll(var1);
         FLPVJson.write(file(), var0, false);
         dirty = false;
      }
   }

   public static synchronized void resetForTests() {
      loaded = true;
      dirty = false;
      nextId = 1;
      ORDERS.clear();
      LAST_ORDER.clear();
      LAST_MARKS.clear();
      config = new FLPVSupplier.Config();
      lastNeutralAt = System.currentTimeMillis();
   }

   public static synchronized List<FLPVSupplier.Order> orders() {
      ensureLoaded();
      return new ArrayList<>(ORDERS);
   }

   public static synchronized FLPVSupplier.Order order(int var0) {
      ensureLoaded();

      for (FLPVSupplier.Order var2 : ORDERS) {
         if (var2.id == var0) {
            return var2;
         }
      }

      return null;
   }

   public static boolean isFactionHead(UUID var0, FLPVTeam var1) {
      return var0 != null && var1 != null && var1.isPlayable() ? FLPVCommandRoles.isGeneral(var0, var1) : false;
   }

   public static FLPVSupplier.Buyer buyerOf(ServerPlayer var0) {
      FLPVTeam var1 = FLPVTeams.teamOf(var0);
      if (!var1.isPlayable()) {
         return null;
      } else if (isFactionHead(var0.getUUID(), var1)) {
         return new FLPVSupplier.Buyer(var1, FLPVRanks.Subdivision.NONE, var1.label().toUpperCase(Locale.ROOT));
      } else {
         FLPVRanks.Subdivision var2 = FLPVUnits.getUnit(var0.getUUID());
         return var2 != FLPVRanks.Subdivision.NONE && var0.getUUID().equals(FLPVUnits.getCommander(var1, var2))
            ? new FLPVSupplier.Buyer(var1, var2, var2.getFullName())
            : null;
      }
   }

   public static FLPVSupplier.Buyer supplierBuyerOf(ServerPlayer var0) {
      FLPVSupplier.Buyer var1 = buyerOf(var0);
      if (var1 != null) {
         return var1;
      } else {
         FLPVTeam var2 = FLPVTeams.teamOf(var0);
         if (!var2.isPlayable()) {
            return null;
         } else {
            FLPVOrgs.Org var3 = FLPVOrgs.of(var0.getUUID());
            if (var3 != null && var3.isPmc()) {
               return new FLPVSupplier.Buyer(var2, FLPVRanks.Subdivision.NONE, "ЧВК «" + var3.name + "»", var3.id);
            } else {
               FLPVRanks.Subdivision var4 = FLPVUnits.deputyUnit(var0.getUUID(), var2);
               if (var4 != FLPVRanks.Subdivision.NONE) {
                  return new FLPVSupplier.Buyer(var2, var4, var4.getFullName());
               } else {
                  return var3 != null && var0.getUUID().toString().equals(var3.leader) && var3.side() == var2
                     ? new FLPVSupplier.Buyer(var2, FLPVRanks.Subdivision.NONE, "ССО «" + var3.name + "»", var3.id)
                     : null;
               }
            }
         }
      }
   }

   static long discounted(FLPVSupplier.Buyer var0, long var1) {
      if (var0 != null && var0.pmc()) {
         return var1 > 0L ? Math.max(1L, Math.round(var1 / 1.3)) : var1;
      } else if (var0 != null && var0.org() && !var0.pmc()) {
         return var1 <= 0L ? var1 : FLPVFactoryManager.ssoPrice(Math.max(1L, Math.round(var1 / 1.3)), var1);
      } else {
         return var1;
      }
   }

   static long dollarsOf(FLPVSupplier.Buyer var0) {
      if (var0.org()) {
         return Math.max(0L, FLPVOrgs.treasuryDollars(var0.orgId()));
      } else {
         return var0.faction() ? FLPVTreasury.dollars(var0.team()) : FLPVUnitTreasury.dollars(var0.team(), var0.unit());
      }
   }

   static int materialsOf(FLPVSupplier.Buyer var0) {
      if (var0.org()) {
         return FLPVOrgs.treasuryMaterials(var0.orgId());
      } else {
         return var0.faction() ? FLPVMaterials.faction(var0.team()) : FLPVUnitTreasury.materials(var0.team(), var0.unit());
      }
   }

   private static synchronized boolean take(FLPVSupplier.Buyer var0, long var1, int var3, String var4) {
      if (dollarsOf(var0) < var1 || materialsOf(var0) < var3) {
         return false;
      } else if (var0.org()) {
         return FLPVOrgs.spendTreasury(var0.orgId(), var1, var3, var4, "заказ у поставщика");
      } else {
         if (var0.faction()) {
            FLPVTreasury.takeDollars(var0.team(), var1);
            FLPVMaterials.takeFaction(var0.team(), var3);
         } else {
            FLPVUnitTreasury.take(var0.team(), var0.unit(), var1, var3);
         }

         return true;
      }
   }

   private static synchronized void give(FLPVTeam var0, FLPVRanks.Subdivision var1, long var2, int var4) {
      if (var1 == FLPVRanks.Subdivision.NONE) {
         FLPVTreasury.addDollars(var0, var2);
         FLPVMaterials.addFaction(var0, var4);
      } else {
         FLPVUnitTreasury.add(var0, var1, var2, var4);
      }
   }

   private static void syncMoney(MinecraftServer var0, FLPVTeam var1) {
      FLPVTreasury.syncTeam(var0, var1);
   }

   static boolean inGroup(ServerPlayer var0, FLPVSupplier.Order var1) {
      if (var1.neutral) {
         return false;
      } else if (var1.org != null && !var1.org.isEmpty()) {
         FLPVOrgs.Org var2 = FLPVOrgs.of(var0.getUUID());
         return var2 != null && var2.id.equals(var1.org);
      } else {
         return !FLPVTeams.teamOf(var0).configName().equals(var1.team) ? false : var1.unit == 0 || FLPVUnits.getUnit(var0.getUUID()).getId() == var1.unit;
      }
   }

   public static boolean isOwnerGroup(ServerPlayer var0, int var1) {
      FLPVSupplier.Order var2 = order(var1);
      return var2 != null && inGroup(var0, var2);
   }

   private static List<ServerPlayer> groupOf(MinecraftServer var0, FLPVSupplier.Order var1) {
      ArrayList var2 = new ArrayList();

      for (ServerPlayer var4 : var0.getPlayerList().getPlayers()) {
         if (inGroup(var4, var1)) {
            var2.add(var4);
         }
      }

      return var2;
   }

   private static void tell(MinecraftServer var0, FLPVSupplier.Order var1, String var2) {
      if (var1.neutral) {
         for (ServerPlayer var6 : var0.getPlayerList().getPlayers()) {
            if (FLPVTeams.teamOf(var6).isPlayable()) {
               var6.sendSystemMessage(Component.literal(var2));
            }
         }
      } else {
         for (ServerPlayer var4 : groupOf(var0, var1)) {
            var4.sendSystemMessage(Component.literal(var2));
         }
      }
   }

   private static FLPVTeam teamOf(FLPVSupplier.Order var0) {
      return FLPVTeam.parse(var0.team);
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      ensureLoaded();
      switch (var1) {
         case 1:
            sendCatalog(var0);
            sendOrders(var0);
            LAST_MARKS.remove(var0.getUUID());
            sendMarks(var0, System.currentTimeMillis(), true);
            break;
         case 2:
            int var8 = var2.readVarInt();
            if (var8 < 1 || var8 > 64) {
               return;
            }

            LinkedHashMap<String, Integer> var4 = new LinkedHashMap<>();

            for (int var5 = 0; var5 < var8; var5++) {
               String var6 = var2.readUtf(80);
               int var7 = var2.readVarInt();
               var4.merge(var6, var7, Integer::sum);
            }

            String var9 = place(var0, var4);
            result(var0, var9 == null, var9 == null ? "Заказ оформлен. Поставка появится в нейтральном квадрате." : var9);
            sendCatalog(var0);
            sendOrders(var0);
            break;
         case 3:
            sendOrders(var0);
            LAST_MARKS.remove(var0.getUUID());
            sendMarks(var0, System.currentTimeMillis(), true);
            break;
         case 4:
            String var3 = cancel(var0, var2.readInt());
            result(var0, var3 == null, var3 == null ? "Заказ отменён, деньги возвращены" : var3);
            sendCatalog(var0);
            sendOrders(var0);
      }
   }

   private static void result(ServerPlayer var0, boolean var1, String var2) {
      FLPVApps.send(var0, "sup", 4, var2x -> {
         var2x.writeBoolean(var1);
         var2x.writeUtf(var2, 200);
      });
   }

   static boolean pmcAllows(ServerPlayer var0, FLPVSupplierCatalog.Entry var1) {
      if ("ATTACHMENT".equals(var1.category)) {
         return FLPVOrgResearch.attachmentOpen(var0, var1.nbt);
      } else if ("DRONE".equals(var1.category)) {
         return FLPVResearch.isFpvBattery(var1.itemId)
            ? FLPVOrgResearch.fpvDroneOpen(FLPVOrgResearch.pmcOf(var0.getUUID()), var1.itemId)
            : FLPVOrgResearch.weaponOpen(var0, var1.itemId, var1.nbt);
      } else if (!"AMMO".equals(var1.category)) {
         return !"WEAPON".equals(var1.category) && !"AT".equals(var1.category) ? false : FLPVOrgResearch.weaponOpen(var0, var1.itemId, var1.nbt);
      } else {
         FLPVOrgs.Org var2 = FLPVOrgResearch.pmcOf(var0.getUUID());
         return var2 != null && FLPVOrgResearch.ammoOpen(var2, var1.itemId, var1.nbt);
      }
   }

   static boolean researched(FLPVTeam var0, FLPVSupplierCatalog.Entry var1) {
      if ("ATTACHMENT".equals(var1.category)) {
         return FLPVResearch.attachmentUnlocked(var0, var1.nbt);
      } else if ("AMMO".equals(var1.category)) {
         return FLPVAmmoRules.allowedTo(var0, var1.itemId, var1.nbt);
      } else if ("DRONE".equals(var1.category)) {
         return FLPVResearch.isFpvBattery(var1.itemId) ? FLPVResearch.followerUnlocked(var0, var1.itemId) : FLPVResearch.droneItemUnlocked(var0, var1.itemId);
      } else if (!"WEAPON".equals(var1.category) && !"AT".equals(var1.category)) {
         return FLPVResearch.weaponUnlocked(var0, var1.itemId, var1.nbt);
      } else if (config().blockGunsOutsideTree
         && "WEAPON".equals(var1.category)
         && var1.nbt != null
         && var1.nbt.contains("GunId")
         && !FLPVResearch.gunInTree(var0, var1.itemId, var1.nbt)) {
         if (WARNED_OUTSIDE.add(var1.id)) {
            FLPV.LOGGER
               .warn("[FLPV] supplier: the gun {} is not in the research tree of {}: not sold (supplier.json blockGunsOutsideTree)", var1.id, var0.configName());
         }

         return false;
      } else {
         return FLPVResearch.weaponUnlocked(var0, var1.itemId, var1.nbt);
      }
   }

   static void sendCatalog(ServerPlayer var0) {
      FLPVSupplier.Buyer var1 = supplierBuyerOf(var0);
      FLPVTeam var2 = FLPVTeams.teamOf(var0);
      boolean var3 = FLPVOrgs.ssoRights(var0.getUUID());
      ArrayList<FLPVSupplierCatalog.Entry> var4 = new ArrayList<>();
      if (var2.isPlayable()) {
         FLPVRanks.Subdivision var5 = var1 != null ? var1.unit() : FLPVUnits.getUnit(var0.getUUID());
         HashSet var6 = new HashSet();

         for (FLPVSupplierCatalog.Entry var8 : FLPVSupplierCatalog.all()) {
            if (var8.enabled
               && (FLPVSupplierCatalog.sideAllowed(var8, var2) && researched(var2, var8) || pmcAllows(var0, var8))
               && FLPVUnitPerks.supplierAllows(var0, var5, var8.itemId, var8.nbt)
               && FLPVFractureArmor.postAllows(var0, var8.post)
               && (FLPVArsenal.ofSupplier(var8) == null || var6.add(FLPVArsenal.ofSupplier(var8).gunId()))) {
               var4.add(var8);
            }
         }
      }

      try {
         FLPVApps.send(
            var0,
            "sup",
            1,
            var5x -> {
               var5x.writeBoolean(var1 != null);
               var5x.writeUtf(var1 != null ? var1.title() : (var2.isPlayable() ? "ПОСТАВЩИК" : "НЕТ ФРАКЦИИ"), 60);
               var5x.writeUtf(
                  var1 != null ? "" : "Заказывать поставки могут командир и заместители (от лейтенанта) подразделения, командир ССО или генерал фракции", 120
               );
               var5x.writeLong(var1 == null ? 0L : dollarsOf(var1));
               var5x.writeInt(var1 == null ? 0 : materialsOf(var1));
               var5x.writeVarInt(var4.size());

               for (FLPVSupplierCatalog.Entry var7 : var4) {
                  var5x.writeUtf(var7.id, 80);
                  var5x.writeUtf(var7.category, 16);
                  var5x.writeUtf(var7.name == null ? var7.id : var7.name, 60);
                  var5x.writeUtf(var7.itemId == null ? "" : var7.itemId, 80);
                  var5x.writeUtf(var7.nbt != null && var7.nbt.length() <= 700 ? var7.nbt : "", 700);
                  var5x.writeInt(Math.max(1, var7.count));
                  var5x.writeInt((int)discounted(var1, FLPVSupplierCatalog.priceDollars(var7)));
                  var5x.writeInt((int)discounted(var1, FLPVSupplierCatalog.priceMaterials(var7)));
                  var5x.writeInt(FLPVSupplierCatalog.stock(var7.id));
                  var5x.writeInt(!FLPVBattleCoins.exempt(var0) && !var3 ? FLPVBattleCoins.priceQSupplier(var7.category, var7.priceDollars) : 0);
               }
            }
         );
      } catch (Throwable var9) {
         FLPV.LOGGER.warn("Supplier: the catalog could not be sent to {}: {}", var0.getGameProfile().getName(), var9.toString());
      }
   }

   static void sendOrders(ServerPlayer var0) {
      long var1 = System.currentTimeMillis();
      ArrayList<FLPVSupplier.Order> var3 = new ArrayList<>();

      for (FLPVSupplier.Order var5 : ORDERS) {
         if (inGroup(var0, var5) && (var5.state.equals("PENDING") || var5.state.equals("WORLD") || var1 - var5.created <= 1800000L)) {
            var3.add(var5);
         }
      }

      int var6 = Math.max(0, var3.size() - 10);
      List<FLPVSupplier.Order> var7 = var3.subList(var6, var3.size());
      FLPVApps.send(var0, "sup", 3, var3x -> {
         var3x.writeVarInt(var7.size());

         for (FLPVSupplier.Order var5x : var7) {
            var3x.writeInt(var5x.id);
            var3x.writeUtf(var5x.state, 12);
            var3x.writeLong(var5x.state.equals("PENDING") ? Math.max(0L, (var5x.spawnAt - var1) / 1000L) : 0L);
            var3x.writeUtf(var5x.cell == null ? "" : var5x.cell, 8);
            int var6x = 0;

            for (FLPVSupplier.Line var8 : var5x.lines) {
               var6x += var8.qty;
            }

            var3x.writeInt(var6x);
            var3x.writeUtf(var5x.buyerTitle, 60);
         }
      });
   }

   private static void notifyOrdersChanged(MinecraftServer var0, FLPVSupplier.Order var1) {
      for (ServerPlayer var3 : groupOf(var0, var1)) {
         sendOrders(var3);
      }
   }

   public static synchronized String place(ServerPlayer var0, Map<String, Integer> var1) {
      ensureLoaded();
      FLPVSupplier.Config var2 = config();
      FLPVSupplier.Buyer var3 = supplierBuyerOf(var0);
      if (var3 == null) {
         return "Заказывать поставки могут командир и заместители (от лейтенанта) подразделения, командир ССО или генерал фракции";
      } else {
         long var4 = System.currentTimeMillis();
         Long var6 = LAST_ORDER.get(var0.getUUID());
         if (var6 != null && var4 - var6 < var2.orderCooldownSeconds * 1000L) {
            return "Не так быстро, подождите пару секунд";
         } else if (var1 != null && !var1.isEmpty()) {
            if (var1.size() > var2.maxLinesPerOrder) {
               return "Слишком много позиций (максимум " + var2.maxLinesPerOrder + ")";
            } else {
               int var7 = 0;

               for (FLPVSupplier.Order var9 : ORDERS) {
                  if ((var9.state.equals("PENDING") || var9.state.equals("WORLD"))
                     && (
                        var3.org()
                           ? var3.orgId().equals(var9.org)
                           : (var9.org == null || var9.org.isEmpty()) && var9.team.equals(var3.team().configName()) && var9.unit == var3.unit().getId()
                     )) {
                     var7++;
                  }
               }

               if (var7 >= var2.maxActivePerBuyer) {
                  return "У вас уже " + var7 + " активных поставки: дождитесь их доставки на завод";
               } else {
                  long var21 = 0L;
                  long var10 = 0L;
                  int var12 = 0;
                  int var13 = 0;
                  ArrayList<FLPVSupplier.Line> var14 = new ArrayList<>();

                  for (Entry var24 : var1.entrySet()) {
                     FLPVSupplierCatalog.Entry var17 = FLPVSupplierCatalog.get((String)var24.getKey());
                     int var18 = var24.getValue() == null ? 0 : (Integer)var24.getValue();
                     boolean var19 = var17 != null && pmcAllows(var0, var17);
                     if (var17 != null && var17.enabled && (FLPVSupplierCatalog.sideAllowed(var17, var3.team()) || var19)) {
                        if (!var19 && !researched(var3.team(), var17)) {
                           return FLPVResearch.isFpvBattery(var17.itemId)
                              ? "«" + var17.name + "»: " + FLPVResearch.deniedFor(var17.itemId)
                              : "Фракция ещё не изучила: " + var17.name + " (КПК, Фракции, Прокачка)";
                        }

                        String var20 = FLPVUnitPerks.supplierRefusal(var0, var3.unit(), var17.itemId, var17.nbt);
                        if (var20 != null) {
                           return "«" + var17.name + "»: " + var20;
                        }

                        if (!FLPVFractureArmor.postAllows(var0, var17.post)) {
                           return "«" + var17.name + "»: заказывать может только " + FLPVFractureArmor.postText(var17.post);
                        }

                        if (var18 >= 1 && var18 <= var2.maxQtyPerLine) {
                           if (FLPVSupplierCatalog.stock(var17.id) < var18) {
                              return "Нет на складе: " + var17.name + " (в наличии " + FLPVSupplierCatalog.stock(var17.id) + ")";
                           }

                           if (FLPVSupplierCatalog.buildStack(var17, 1).isEmpty()) {
                              return "Позиция временно недоступна: " + var17.name;
                           }

                           var21 += discounted(var3, FLPVSupplierCatalog.priceDollars(var17)) * var18;
                           var10 += discounted(var3, FLPVSupplierCatalog.priceMaterials(var17)) * var18;
                           var12 += var18;
                           var13 += FLPVSupplier.FLPVBattleCoinsHook.cost(var0, var17, var18);
                           var14.add(new FLPVSupplier.Line(var17.id, var18));
                           continue;
                        }

                        return "Количество в строке: от 1 до " + var2.maxQtyPerLine;
                     }

                     return "Позиция недоступна: " + (String)var24.getKey();
                  }

                  if (var12 > var2.maxItemsPerOrder) {
                     return "Слишком большой заказ (максимум " + var2.maxItemsPerOrder + " предметов)";
                  } else if (var21 > 2147483647L || var10 > 2147483647L) {
                     return "Слишком большая сумма";
                  } else if (dollarsOf(var3) < var21) {
                     return "В казне не хватает долларов: нужно " + var21 + " $, есть " + dollarsOf(var3) + " $";
                  } else if (materialsOf(var3) < var10) {
                     return "В казне не хватает трофеев: нужно " + var10 + ", есть " + materialsOf(var3);
                  } else if (var13 > 0 && FLPVBattleCoins.balance(var0) < var13) {
                     return FLPVBattleCoins.shortage(var13, FLPVBattleCoins.balance(var0));
                  } else if (!take(var3, var21, (int)var10, var3.pmc() ? var0.getGameProfile().getName() : var3.title())) {
                     return "Не удалось списать средства";
                  } else {
                     if (var13 > 0) {
                        FLPVBattleCoins.take(var0, var13);
                     }

                     if (!var3.org()) {
                        FLPVTreasuryLog.record(
                           var3.team(),
                           var3.faction() ? 0 : var3.unit().getId(),
                           FLPVTreasuryLog.Kind.SPEND,
                           var0.getGameProfile().getName(),
                           -var21,
                           -((int)var10),
                           "заказ у поставщика"
                        );
                     }

                     for (FLPVSupplier.Line var16 : var14) {
                        FLPVSupplierCatalog.takeStock(var16.id, var16.qty);
                     }

                     FLPVSupplier.Order var23 = new FLPVSupplier.Order();
                     var23.id = nextId++;
                     var23.team = var3.team().configName();
                     var23.unit = var3.unit().getId();
                     var23.org = var3.orgId() == null ? "" : var3.orgId();
                     var23.buyerTitle = var3.title();
                     var23.ownerUuid = var0.getUUID().toString();
                     var23.ownerName = var0.getGameProfile().getName();
                     var23.created = var4;
                     var23.spawnAt = var4 + var2.deliveryDelaySeconds * 1000L;
                     var23.lines = var14;
                     var23.paidDollars = var21;
                     var23.paidMaterials = (int)var10;
                     var23.paidBattle = var13;
                     var23.tier = var12 <= 6 ? 1 : (var12 <= 16 ? 2 : 3);
                     ORDERS.add(var23);
                     LAST_ORDER.put(var0.getUUID(), var4);
                     dirty = true;
                     syncMoney(var0.server, var3.team());
                     flush();
                     FLPVActionLog.log(
                        var23.ownerName, "Поставщик", "заказ №" + var23.id, var3.title() + ": -" + var21 + "$ -" + var10 + " троф., " + var12 + " предм."
                     );
                     tell(
                        var0.server,
                        var23,
                        "§6[Поставка] §fЗаказ №"
                           + var23.id
                           + " оформлен ("
                           + var3.title()
                           + "). Ящик появится в нейтральном квадрате через "
                           + Math.max(1, var2.deliveryDelaySeconds / 60)
                           + " мин."
                     );
                     notifyOrdersChanged(var0.server, var23);
                     return null;
                  }
               }
            }
         } else {
            return "Корзина пуста";
         }
      }
   }

   public static synchronized String cancel(ServerPlayer var0, int var1) {
      FLPVSupplier.Order var2 = order(var1);
      if (var2 != null && inGroup(var0, var2)) {
         FLPVSupplier.Buyer var3 = supplierBuyerOf(var0);
         boolean var4 = var2.org != null && !var2.org.isEmpty();
         if (var3 != null
            && (
               var4
                  ? var3.org() && var2.org.equals(var3.orgId())
                  : !var3.org() && var2.team.equals(var3.team().configName()) && var2.unit == var3.unit().getId()
            )) {
            if (!var2.state.equals("PENDING")) {
               return "Поставка уже на карте: отменить нельзя";
            } else if (var4 && var3.pmc() && !FLPVOrgs.commands(var0.getUUID()) && !var0.getUUID().toString().equals(var2.ownerUuid)) {
               return "Отменить заказ может только заказчик, командир или зам ЧВК";
            } else {
               refund(var0.server, var2, "отменён заказчиком");
               var2.state = "CANCELLED";
               return null;
            }
         } else {
            return "Отменить заказ может только заказчик";
         }
      } else {
         return "Заказ не найден";
      }
   }

   private static void refund(MinecraftServer var0, FLPVSupplier.Order var1, String var2) {
      if (var1.neutral) {
         var1.state = "CANCELLED";
         dirty = true;
         flush();
      } else {
         boolean var3 = var1.org != null && !var1.org.isEmpty();
         if (var3) {
            FLPVOrgs.refundTreasury(var1.org, var1.paidDollars, var1.paidMaterials, "возврат заказа №" + var1.id);
         } else {
            give(teamOf(var1), FLPVRanks.Subdivision.byId(var1.unit), var1.paidDollars, var1.paidMaterials);
         }

         if (var1.paidBattle > 0) {
            try {
               FLPVBattleCoins.refund(UUID.fromString(var1.ownerUuid), var1.ownerName, var1.paidBattle);
            } catch (IllegalArgumentException var6) {
            }
         }

         if (!var3) {
            FLPVTreasuryLog.record(
               teamOf(var1), var1.unit, FLPVTreasuryLog.Kind.INCOME, "Поставщик", var1.paidDollars, var1.paidMaterials, "возврат заказа №" + var1.id
            );
         }

         for (FLPVSupplier.Line var5 : var1.lines) {
            FLPVSupplierCatalog.giveBack(var5.id, var5.qty);
         }

         var1.state = "CANCELLED";
         dirty = true;
         flush();
         syncMoney(var0, teamOf(var1));
         tell(var0, var1, "§6[Поставка] §fЗаказ №" + var1.id + " " + var2 + ", деньги возвращены в казну.");
         notifyOrdersChanged(var0, var1);
      }
   }

   public static void tick(MinecraftServer var0) {
      if (var0 != null) {
         ensureLoaded();
         int var1 = var0.getTickCount();
         long var2 = System.currentTimeMillis();
         if (var1 % 200 == 0) {
            neutralTick(var0, var2);
         }

         if (var1 % 20 == 0 && !ORDERS.isEmpty()) {
            processOrders(var0, var2);
         }

         if (var1 % 40 == 0) {
            sendAllMarks(var0, var2);
         }

         if (var1 % 1200 == 0) {
            FLPVSupplierCatalog.tickRestock(var2);
         }
      }
   }

   private static void neutralTick(MinecraftServer var0, long var1) {
      int var3 = config().neutralDropHours;
      if (var3 > 0 && var0.getPlayerList().getPlayerCount() != 0) {
         if (lastNeutralAt <= 0L) {
            lastNeutralAt = var1;
            dirty = true;
            flush();
         } else if (var1 - lastNeutralAt >= var3 * 3600000L) {
            for (FLPVSupplier.Order var5 : ORDERS) {
               if (var5.neutral && (var5.state.equals("PENDING") || var5.state.equals("WORLD"))) {
                  return;
               }
            }

            makeNeutral(var0, var1);
         }
      }
   }

   public static synchronized FLPVSupplier.Order makeNeutral(MinecraftServer var0, long var1) {
      ensureLoaded();
      Random var3 = new Random(var1 ^ 25214903917L);
      FLPVSupplier.Order var4 = new FLPVSupplier.Order();
      var4.id = nextId++;
      var4.neutral = true;
      var4.team = "";
      var4.buyerTitle = "Нейтральная поставка";
      var4.created = var1;
      var4.spawnAt = var1;
      var4.tier = 3;
      ArrayList<ItemStack> var5 = new ArrayList<>();
      addStack(var5, "minecraft:baked_potato", 48 + var3.nextInt(17));
      addStack(var5, "minecraft:apple", 32 + var3.nextInt(17));
      ArrayList<FLPVFactoryCatalog.Entry> var6 = new ArrayList<>();
      HashSet var7 = new HashSet();

      for (FLPVFactoryCatalog.Entry var9 : FLPVFactoryCatalog.all()) {
         if (var9 != null
            && var9.enabled
            && "AMMO".equals(var9.category)
            && !FLPVPriceBook.isRocket(var9)
            && var7.add(var9.itemId + "|" + (var9.nbt == null ? "" : var9.nbt))) {
            var6.add(var9);
         }
      }

      Collections.shuffle(var6, var3);
      int var11 = Math.min(var6.size(), 6 + var3.nextInt(4));

      for (int var12 = 0; var12 < var11; var12++) {
         ItemStack var10 = FLPVFactoryCatalog.buildStack((FLPVFactoryCatalog.Entry)var6.get(var12), 1);
         if (!var10.isEmpty()) {
            var10.setCount(var10.getMaxStackSize());
            var5.add(var10);
            var5.add(var10.copy());
         }
      }

      addStack(var5, "flpv:cigarette", 30 + var3.nextInt(11));
      addStack(var5, "flpv:lighter", 5);

      for (ItemStack var14 : var5) {
         var4.goods.add(var14.save(new CompoundTag()).toString());
      }

      lastNeutralAt = var1;
      ORDERS.add(var4);
      dirty = true;
      flush();
      FLPVActionLog.log("Поставщик", "Нейтральная поставка №" + var4.id, "создана", var5.size() + " стаков");
      return var4;
   }

   public static synchronized int makeConvoyCrate(MinecraftServer var0, ServerLevel var1, Vec3 var2, List<ItemStack> var3, String var4) {
      return makeLyingCrate(var0, var1, var2, var3, var4, false);
   }

   public static synchronized int makeCrashCrate(MinecraftServer var0, ServerLevel var1, Vec3 var2, List<ItemStack> var3) {
      return makeLyingCrate(var0, var1, var2, var3, "Ми-8", true);
   }

   private static int makeLyingCrate(MinecraftServer var0, ServerLevel var1, Vec3 var2, List<ItemStack> var3, String var4, boolean var5) {
      ensureLoaded();
      long var6 = System.currentTimeMillis();
      FLPVSupplier.Order var8 = new FLPVSupplier.Order();
      var8.id = nextId++;
      var8.neutral = true;
      var8.convoy = true;
      var8.team = "";
      var8.crash = var5;
      var8.buyerTitle = var5 ? "Груз сбитого Ми-8" : "Конвой " + var4;
      var8.created = var6;
      var8.spawnAt = var6;
      var8.tier = 2;

      for (ItemStack var10 : var3) {
         var8.goods.add(var10.save(new CompoundTag()).toString());
      }

      ORDERS.add(var8);
      if (!spawnAt(var0, var1, var8, var2, var6)) {
         ORDERS.remove(var8);
         dirty = true;
         return 0;
      } else {
         FLPVActionLog.log("Поставщик", "Ящик конвоя №" + var8.id, "создан", var3.size() + " стаков, " + var4);
         return var8.id;
      }
   }

   public static synchronized boolean isConvoyOrder(int var0) {
      FLPVSupplier.Order var1 = order(var0);
      return var1 != null && var1.convoy;
   }

   public static synchronized boolean convoyCrateFree(int var0) {
      FLPVSupplier.Order var1 = order(var0);
      if (var1 != null && var1.convoy && var1.state.equals("WORLD")) {
         FLPVCrateEntity var2 = crateOf(var1);
         return var2 != null && var2.getCarrierId() < 0 && var2.getVehicleId() < 0 && !var2.isPassenger();
      } else {
         return false;
      }
   }

   public static synchronized int convoyCrateState(int var0) {
      FLPVSupplier.Order var1 = order(var0);
      if (var1 != null && var1.convoy && var1.state.equals("WORLD")) {
         FLPVCrateEntity var2 = crateOf(var1);
         if (var2 == null) {
            return 1;
         } else {
            return var2.getCarrierId() < 0 && var2.getVehicleId() < 0 && !var2.isPassenger() ? 1 : 2;
         }
      } else {
         return 0;
      }
   }

   public static synchronized boolean removeConvoyCrate(MinecraftServer var0, int var1) {
      FLPVSupplier.Order var2 = order(var1);
      if (var2 != null && var2.convoy && var2.state.equals("WORLD")) {
         FLPVCrateEntity var3 = crateOf(var2);
         var2.state = "CANCELLED";
         if (var3 != null) {
            var3.discard();
         }

         dirty = true;
         flush();
         FLPVActionLog.log("Поставщик", "Ящик конвоя №" + var2.id, "убран", "конвой ушёл, ящик никто не взял");
         notifyOrdersChanged(var0, var2);
         LAST_MARKS.clear();
         sendAllMarks(var0, System.currentTimeMillis());
         return true;
      } else {
         return false;
      }
   }

   public static synchronized List<String> convoyGoodsForTests(int var0) {
      FLPVSupplier.Order var1 = order(var0);
      return (List<String>)(var1 == null ? List.of() : new ArrayList<>(var1.goods));
   }

   private static void addStack(List<ItemStack> var0, String var1, int var2) {
      ResourceLocation var3 = ResourceLocation.tryParse(var1);
      if (var3 != null && BuiltInRegistries.ITEM.containsKey(var3)) {
         Item var4 = (Item)BuiltInRegistries.ITEM.get(var3);
         int var5 = var2;

         while (var5 > 0) {
            ItemStack var6 = new ItemStack(var4);
            int var7 = Math.min(var5, var6.getMaxStackSize());
            var6.setCount(var7);
            var0.add(var6);
            var5 -= var7;
         }
      }
   }

   static List<ItemStack> goodsOf(FLPVSupplier.Order var0) {
      ArrayList var1 = new ArrayList();

      for (String var3 : var0.goods) {
         try {
            ItemStack var4 = ItemStack.of(TagParser.parseTag(var3));
            if (!var4.isEmpty()) {
               var1.add(var4);
            }
         } catch (Exception var5) {
         }
      }

      return var1;
   }

   static boolean recentlyLost(FLPVSupplier.Order var0, long var1) {
      return var0.state.equals("LOST") && var1 - Math.max(var0.seenAt, var0.created) < 259200000L;
   }

   private static void revive(MinecraftServer var0, FLPVSupplier.Order var1, long var2) {
      FLPVCrateEntity var4 = crateOf(var1);
      if (var4 != null) {
         var1.state = "WORLD";
         var1.missing = 0;
         var1.seenAt = var2;
         var1.x = var4.getX();
         var1.y = var4.getY();
         var1.z = var4.getZ();
         var1.cell = FLPVGrid.cellAt(var1.x, var1.z).code();
         dirty = true;
         flush();
         tell(var0, var1, "§6[Поставка] §aЯщик заказа №" + var1.id + " снова найден в квадрате §e" + var1.cell + "§a: поставку можно везти на завод.");
         FLPVActionLog.log("Поставщик", "Заказ №" + var1.id, "ящик снова найден", var1.cell);
         notifyOrdersChanged(var0, var1);
         LAST_MARKS.clear();
      }
   }

   private static void processOrders(MinecraftServer var0, long var1) {
      boolean var3 = false;

      for (FLPVSupplier.Order var5 : new ArrayList<>(ORDERS)) {
         if (recentlyLost(var5, var1)) {
            revive(var0, var5, var1);
         } else if (var5.state.equals("PENDING") && var1 >= var5.spawnAt && var1 >= var5.nextTryAt) {
            if (!var3) {
               var3 = true;
               trySpawn(var0, var5, var1);
            }
         } else if (var5.state.equals("WORLD")) {
            track(var0, var5);
            if (var5.neutral && var5.state.equals("WORLD")) {
               burnIfLeft(var0, var5, var1);
            }
         }
      }
   }

   private static void burnIfLeft(MinecraftServer var0, FLPVSupplier.Order var1, long var2) {
      if (var1.landedAt <= 0L) {
         var1.landedAt = var2;
         var1.landX = var1.x;
         var1.landZ = var1.z;
         dirty = true;
      } else if (var2 - var1.landedAt >= 3600000L) {
         FLPVCrateEntity var4 = crateOf(var1);
         if (var4 != null) {
            double var5 = var4.getX() - var1.landX;
            double var7 = var4.getZ() - var1.landZ;
            if (var4.getCarrierId() < 0 && !var4.isPassenger() && var4.getVehicleId() < 0 && !(var5 * var5 + var7 * var7 > 36.0)) {
               String var9 = var1.cell != null && !var1.cell.isEmpty() ? " в квадрате §e" + var1.cell + "§7" : "";
               var1.state = "CANCELLED";
               if (var4 != null) {
                  var4.discard();
               }

               dirty = true;
               flush();
               tell(var0, var1, "§6[Поставка] §7Нейтральная поставка" + var9 + " была увезена неизвестной фракцией.");
               FLPVActionLog.log("Поставщик", "Нейтральная поставка №" + var1.id, "сгорела", "никто не забрал за 60 минут");
               notifyOrdersChanged(var0, var1);
               LAST_MARKS.clear();
               sendAllMarks(var0, var2);
            }
         }
      }
   }

   public static synchronized void ageNeutralForTests(int var0, long var1) {
      FLPVSupplier.Order var3 = order(var0);
      if (var3 != null) {
         var3.landedAt -= var1;
      }
   }

   public static synchronized void processNowForTests(MinecraftServer var0) {
      processOrders(var0, System.currentTimeMillis());
   }

   private static void trySpawn(MinecraftServer var0, FLPVSupplier.Order var1, long var2) {
      FLPVSupplier.Config var4 = config();
      ServerLevel var5 = var0.overworld();
      var1.attempts++;
      boolean var6 = var2 - var1.spawnAt >= var4.groundFallbackAfterSeconds * 1000L;
      FLPVGrid.Cell var7 = var1.neutral ? FLPVGrid.randomIn(var4.dropFrom, var4.dropTo) : FLPVGrid.randomNeutral();
      if (var7 == null) {
         var7 = FLPVGrid.randomIn(var4.dropFrom, var4.dropTo);
      }

      FLPVSupplySpawner.Site var8 = var7 == null ? null : FLPVSupplySpawner.tryLoadedChunk(var5, FLPVGrid.area(var7), var5.random, var6);
      if (var8 != null && var1.neutral && FLPVAreas.nearPmc(var5.dimension().location().toString(), var8.x(), var8.z(), 50.0)) {
         var8 = null;
      }

      if (var8 == null) {
         var1.nextTryAt = var2 + 700L;
         if (var2 - var1.spawnAt > var4.giveUpAfterSeconds * 1000L) {
            refund(var0, var1, "отменён: не нашлось места для ящика");
         }
      } else {
         spawnAt(var0, var5, var1, var8.pos(), var2);
      }
   }

   static boolean spawnAt(MinecraftServer var0, ServerLevel var1, FLPVSupplier.Order var2, Vec3 var3, long var4) {
      FLPVCrateEntity var6 = FLPVHaul.spawnSupplyCrate(var1, var3, teamOf(var2), var2.tier, var2.id);
      if (var6 == null) {
         var2.nextTryAt = var4 + 5000L;
         return false;
      } else {
         var2.state = "WORLD";
         var2.crateUuid = var6.getUUID().toString();
         var2.x = var3.x;
         var2.y = var3.y;
         var2.z = var3.z;
         var2.landedAt = var4;
         var2.landX = var3.x;
         var2.landZ = var3.z;
         var2.cell = FLPVGrid.cellAt(var3.x, var3.z).code();
         var2.savedX = var3.x;
         var2.savedZ = var3.z;
         var2.seenAt = var4;
         dirty = true;
         flush();
         if (var2.crash) {
            tell(
               var0,
               var2,
               "§6[Ми-8] §fГруз разбившегося вертолёта лежит в квадрате §e"
                  + var2.cell
                  + "§f: оружие, патроны, плиты и снаряжение. Его охраняют мародёры. Вскройте и сдайте в зоне сдачи своей стороны. Метка на карте КПК."
            );
         } else if (var2.convoy) {
            tell(
               var0,
               var2,
               "§6[Конвой] §fЯщик конвоя лежит в квадрате §e"
                  + var2.cell
                  + "§f: оружие, патроны, сигареты и еда. Вскройте и сдайте в зоне сдачи своей стороны. Метка на карте КПК."
            );
         } else if (var2.neutral) {
            tell(
               var0,
               var2,
               "§6[Поставка] §e§lНейтральная поставка §r§fупала в квадрате §e"
                  + var2.cell
                  + "§f: еда, патроны разных калибров, сигареты и зажигалки. Ящик ничей: кто вскроет и сдаст его в зоне сдачи своей стороны, тому и груз. Метка на карте КПК."
            );
         } else {
            tell(
               var0,
               var2,
               "§6[Поставка] §aЗаказ №" + var2.id + " доставлен в квадрат §e" + var2.cell + "§a. Заберите ящик, погрузите в грузовик и отвезите на завод."
            );
         }

         FLPVActionLog.log(
            "Поставщик", "Заказ №" + var2.id, "ящик в мире", var2.cell + " " + (int)var3.x + " " + (int)var3.y + " " + (int)var3.z
         );
         notifyOrdersChanged(var0, var2);
         LAST_MARKS.clear();
         return true;
      }
   }

   public static boolean forceSpawn(MinecraftServer var0, int var1, Vec3 var2) {
      FLPVSupplier.Order var3 = order(var1);
      return var3 != null && var3.state.equals("PENDING") ? spawnAt(var0, var0.overworld(), var3, var2, System.currentTimeMillis()) : false;
   }

   public static FLPVCrateEntity crateOf(FLPVSupplier.Order var0) {
      for (FLPVCrateEntity var2 : FLPVHaul.crates()) {
         if (var2.getSupplyId() == var0.id && !var2.isRemoved()) {
            return var2;
         }
      }

      return null;
   }

   private static void track(MinecraftServer var0, FLPVSupplier.Order var1) {
      FLPVCrateEntity var2 = crateOf(var1);
      long var3 = System.currentTimeMillis();
      if (var2 != null) {
         var1.missing = 0;
         if (var3 - var1.seenAt > 300000L) {
            dirty = true;
         }

         var1.seenAt = var3;
         var1.x = var2.getX();
         var1.y = var2.getY();
         var1.z = var2.getZ();
         String var10 = FLPVGrid.cellAt(var1.x, var1.z).code();
         if (!var10.equals(var1.cell)) {
            var1.cell = var10;
            dirty = true;
         }

         double var11 = var1.x - var1.savedX;
         double var8 = var1.z - var1.savedZ;
         if (var11 * var11 + var8 * var8 > 256.0) {
            var1.savedX = var1.x;
            var1.savedZ = var1.z;
            dirty = true;
         }
      } else {
         ServerLevel var5 = var0.overworld();
         ChunkPos var6 = new ChunkPos(BlockPos.containing(var1.x, var1.y, var1.z));
         if (var3 - var1.seenAt > 43200000L && var5.hasChunk(var6.x, var6.z) && var5.areEntitiesLoaded(var6.toLong())) {
            if (++var1.missing >= 60) {
               lost(var0, var1, "ящик не найден (потерян при сбое)");
            }
         } else if (var1.seenAt != 0L && var3 - var1.seenAt > 259200000L) {
            lost(var0, var1, "ящик не найден за трое суток");
         }
      }
   }

   private static void lost(MinecraftServer var0, FLPVSupplier.Order var1, String var2) {
      if (var1.state.equals("WORLD")) {
         var1.state = "LOST";
         dirty = true;
         flush();
         tell(var0, var1, "§6[Поставка] §cЗаказ №" + var1.id + " потерян: " + var2 + ".");
         notifyOrdersChanged(var0, var1);
         LAST_MARKS.clear();
         sendAllMarks(var0, System.currentTimeMillis());
      }
   }

   public static void onCrateRemoved(FLPVCrateEntity var0) {
      FLPVSupplier.Order var1 = order(var0.getSupplyId());
      if (var1 != null && var0.level().getServer() != null) {
         lost(var0.level().getServer(), var1, "ящик удалён");
      }
   }

   public static void onCrateDestroyed(FLPVCrateEntity var0, String var1) {
      FLPVSupplier.Order var2 = order(var0.getSupplyId());
      if (var2 != null && var0.level().getServer() != null) {
         lost(var0.level().getServer(), var2, "ящик уничтожен (" + var1 + ")");
      }
   }

   public static boolean deliver(ServerPlayer var0, FLPVDummyEntity var1, FLPVCrateEntity var2) {
      return deliverAt(var0, var1.position(), var2);
   }

   public static boolean deliverAt(ServerPlayer var0, Vec3 var1, FLPVCrateEntity var2) {
      FLPVSupplier.Order var3 = order(var2.getSupplyId());
      ServerLevel var4 = var0.serverLevel();
      if (var3 != null && (var3.state.equals("WORLD") || var3.state.equals("LOST"))) {
         FLPVTeam var5 = FLPVTeams.teamOf(var0);
         ArrayList var6 = new ArrayList<>(var3.neutral ? goodsOf(var3) : List.of());

         for (FLPVSupplier.Line var8 : var3.lines) {
            FLPVSupplierCatalog.Entry var9 = FLPVSupplierCatalog.get(var8.id);
            ItemStack var10 = FLPVSupplierCatalog.buildStack(var9, var8.qty);

            while (!var10.isEmpty()) {
               int var11 = Math.min(var10.getCount(), var10.getMaxStackSize());
               ItemStack var12 = var10.copy();
               var12.setCount(var11);
               var6.add(var12);
               var10.shrink(var11);
            }
         }

         List var15 = var3.neutral
            ? FLPVFactoryManager.placeGoodsChestsScattered(var4, var1, var5, var0.getUUID(), var6)
            : FLPVFactoryManager.placeGoodsChests(var4, var1, var5, var0.getUUID(), var6);
         if (var15.isEmpty()) {
            var0.sendSystemMessage(Component.literal("§c[Завод] Нет места для сундука с поставкой: освободите площадку рядом."));
            return false;
         } else {
            var4.sendParticles(ParticleTypes.HAPPY_VILLAGER, var2.getX(), var2.getY() + 0.5, var2.getZ(), 10, 0.3, 0.3, 0.3, 0.0);
            var3.state = "DELIVERED";
            var3.deliveredBy = var0.getGameProfile().getName();
            dirty = true;
            flush();
            var2.discard();
            MinecraftServer var16 = var0.server;
            String var17 = ((BlockPos)var15.get(0)).getX() + " " + ((BlockPos)var15.get(0)).getY() + " " + ((BlockPos)var15.get(0)).getZ();
            var0.sendSystemMessage(Component.literal("§a[Завод] Поставка №" + var3.id + " распакована: сундуков " + var15.size() + " у завода [" + var17 + "]."));
            if (var3.neutral) {
               FLPVOrgs.Org var18 = FLPVOrgs.of(var0.getUUID());
               if (var18 != null && !var18.isPmc()) {
                  var18 = null;
               }

               String var19 = var18 != null ? "ЧВК «" + var18.name + "»" : "сторона «" + var5.label() + "§f»";
               if (var5.isPlayable() || var18 != null) {
                  int var20 = FLPVJobIncome.money(500);
                  FLPVUnitPerks.payNowExact(var0, var20, "нейтральная поставка №" + var3.id, "§6[Поставка]");
                  FLPVJobUnits.done(var0, FLPVJobUnits.Job.NEUTRAL, 1);
                  int var13 = FLPVTrophies.onSupply(var0, var3.convoy);
                  var0.sendSystemMessage(
                     Component.literal("§a[Поставка] §fВам за доставку: §a+" + var20 + " $§f и §e+" + var13 + " трофеев§f, столько же трофеев в фонд.")
                  );
                  FLPVActionLog.log(var3.deliveredBy, "Поставка", "доставил нейтральную поставку №" + var3.id, "+" + var20 + " $, +" + var13 + " троф.");
               }

               long var21 = 0L;
               if (var3.convoy && var18 != null) {
                  FLPVConvoys.Config var22 = FLPVConvoys.config();
                  var21 = FLPVJobIncome.money((long)Math.max(0, var22.crateRewardDollars));
                  FLPVOrgs.income(var18, var3.deliveredBy, var21, 0, (var3.crash ? "груз Ми-8 №" : "ящик конвоя №") + var3.id);
                  if (var21 > 0L) {
                     var0.sendSystemMessage(
                        Component.literal(
                           (var3.crash ? "§a[Ми-8] §fЗа груз вертолёта" : "§a[Конвой] §fЗа ящик конвоя") + " ЧВК начислено §a" + var21 + " $§f."
                        )
                     );
                  }
               } else if (var3.convoy && var5.isPlayable()) {
                  FLPVConvoys.Config var14 = FLPVConvoys.config();
                  if (var14.crateRewardDollars > 0) {
                     var21 = FLPVTreasury.addDollars(var5, FLPVJobIncome.money((long)var14.crateRewardDollars));
                  }

                  if (var21 > 0L) {
                     FLPVTreasuryLog.record(
                        var5, 0, FLPVTreasuryLog.Kind.INCOME, var3.deliveredBy, var21, 0, (var3.crash ? "груз Ми-8 №" : "ящик конвоя №") + var3.id
                     );
                     FLPVTreasury.syncTeam(var16, var5);
                     var0.sendSystemMessage(
                        Component.literal(
                           (var3.crash ? "§a[Ми-8] §fЗа груз вертолёта" : "§a[Конвой] §fЗа ящик конвоя") + " стороне начислено §a" + var21 + " $§f."
                        )
                     );
                  }
               }

               tell(
                  var16,
                  var3,
                  "§6[Поставка] §fНейтральную поставку забрала "
                     + var19
                     + " ("
                     + var3.deliveredBy
                     + ")"
                     + (var21 > 0L ? ": +" + var21 + " $" + (var18 != null ? " ЧВК" : " стороне") : "")
                     + "."
               );
            } else if (var5 != teamOf(var3)) {
               tell(var16, var3, "§6[Поставка] §cЗаказ №" + var3.id + " перехвачен противником и распакован на его заводе!");
            } else {
               tell(var16, var3, "§6[Поставка] §aЗаказ №" + var3.id + " доставлен на завод (" + var3.deliveredBy + "): сундук [" + var17 + "].");
            }

            FLPVActionLog.log(var3.deliveredBy, "Поставщик", "распаковал заказ №" + var3.id, var5.label() + " " + var17);
            notifyOrdersChanged(var16, var3);
            LAST_MARKS.clear();
            sendAllMarks(var16, System.currentTimeMillis());
            return true;
         }
      } else {
         var2.discard();
         var0.sendSystemMessage(Component.literal("§c[Завод] Эта поставка уже недействительна."));
         return true;
      }
   }

   static List<FLPVSupplier.Mark> marksFor(ServerPlayer var0, long var1) {
      ArrayList var3 = new ArrayList();
      FLPVTeam var4 = FLPVTeams.teamOf(var0);
      if (!var4.isPlayable()) {
         return var3;
      } else {
         FLPVSupplier.Config var5 = config();

         for (FLPVSupplier.Order var7 : ORDERS) {
            if (var7.state.equals("WORLD")) {
               if (var7.neutral) {
                  var3.add(new FLPVSupplier.Mark(var7.id, var7.x, var7.y, var7.z, 2, var7.cell == null ? "" : var7.cell, var7.tier));
               } else {
                  FLPVTeam var8 = teamOf(var7);
                  boolean var9 = inGroup(var0, var7);
                  byte var11 = 0;
                  boolean var10;
                  if (var9) {
                     var10 = true;
                  } else if (var8 != var4) {
                     var11 = 1;
                     FLPVTeam var12 = FLPVGrid.ownerAt(var7.x, var7.z);
                     if (var12 == var8) {
                        var10 = false;
                     } else if (var12 == var4) {
                        var10 = true;
                     } else {
                        long var13 = (var1 - var7.created) / 1000L % Math.max(1, var5.enemyCycleSeconds);
                        var10 = var13 < var5.enemyVisibleSeconds;
                     }
                  } else {
                     var10 = false;
                  }

                  if (var10) {
                     var3.add(new FLPVSupplier.Mark(var7.id, var7.x, var7.y, var7.z, var11, var7.cell == null ? "" : var7.cell, var7.tier));
                  }
               }
            }
         }

         return var3;
      }
   }

   public static void testSendMarks(ServerPlayer var0) {
      sendMarks(var0, System.currentTimeMillis(), false);
   }

   public static List<int[]> testMarks(ServerPlayer var0, long var1) {
      ArrayList var3 = new ArrayList();

      for (FLPVSupplier.Mark var5 : marksFor(var0, var1)) {
         var3.add(new int[]{var5.id(), var5.kind()});
      }

      return var3;
   }

   public static void testTrySpawn(MinecraftServer var0, int var1) {
      FLPVSupplier.Order var2 = order(var1);
      if (var2 != null && var2.state.equals("PENDING")) {
         trySpawn(var0, var2, System.currentTimeMillis());
      }
   }

   public static synchronized FLPVSupplier.Order testWorldOrder(FLPVTeam var0, String var1, int var2) {
      ensureLoaded();
      FLPVSupplier.Order var3 = new FLPVSupplier.Order();
      var3.id = nextId++;
      var3.team = var0.configName();
      var3.state = "WORLD";
      var3.created = System.currentTimeMillis();
      var3.lines.add(new FLPVSupplier.Line(var1, var2));
      ORDERS.add(var3);
      return var3;
   }

   public static void testSetCreated(int var0, long var1) {
      FLPVSupplier.Order var3 = order(var0);
      if (var3 != null) {
         var3.created = var1;
      }
   }

   public static void onLogout(ServerPlayer var0) {
      HAS_MARKS.remove(var0.getUUID());
      LAST_MARKS.remove(var0.getUUID());
      LAST_ORDER.remove(var0.getUUID());
   }

   public static void onLogin(ServerPlayer var0) {
      HAS_MARKS.remove(var0.getUUID());
      LAST_MARKS.remove(var0.getUUID());
   }

   private static void sendAllMarks(MinecraftServer var0, long var1) {
      for (ServerPlayer var4 : var0.getPlayerList().getPlayers()) {
         sendMarks(var4, var1, false);
      }
   }

   static void sendMarks(ServerPlayer var0, long var1, boolean var3) {
      List<FLPVSupplier.Mark> var4 = marksFor(var0, var1);
      int var5 = 17;

      for (FLPVSupplier.Mark var7 : var4) {
         var5 = var5 * 31 + var7.id();
         var5 = var5 * 31 + var7.kind();
         var5 = var5 * 31 + (int)Math.floor(var7.x() / 2.0) * 7 + (int)Math.floor(var7.z() / 2.0);
         var5 = var5 * 31 + (int)Math.floor(var7.y());
      }

      Integer var11 = LAST_MARKS.get(var0.getUUID());
      if (var3 || var11 == null || var11 != var5) {
         if (!var3 && var4.isEmpty() && !HAS_MARKS.contains(var0.getUUID())) {
            LAST_MARKS.put(var0.getUUID(), var5);
         } else {
            LAST_MARKS.put(var0.getUUID(), var5);
            if (var4.isEmpty()) {
               HAS_MARKS.remove(var0.getUUID());
            } else {
               HAS_MARKS.add(var0.getUUID());
            }

            FLPVApps.send(var0, "sup", 2, var1x -> {
               var1x.writeVarInt(var4.size());

               for (FLPVSupplier.Mark var3x : var4) {
                  var1x.writeInt(var3x.id());
                  var1x.writeFloat((float)var3x.x());
                  var1x.writeFloat((float)var3x.y());
                  var1x.writeFloat((float)var3x.z());
                  var1x.writeByte(var3x.kind());
                  var1x.writeUtf(var3x.cell(), 8);
                  var1x.writeByte(var3x.tier());
               }
            });
         }
      }
   }

   public static void register(CommandDispatcher<CommandSourceStack> var0) {
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                              "supplier"
                           )
                           .requires(var0x -> var0x.hasPermission(2)))
                        .then(
                           Commands.literal("list")
                              .executes(
                                 var0x -> {
                                    long var1 = System.currentTimeMillis();
                                    StringBuilder var3 = new StringBuilder("§6[Поставщик] §fзаказы:");
                                    int var4 = 0;

                                    for (FLPVSupplier.Order var6 : orders()) {
                                       if (var6.state.equals("PENDING") || var6.state.equals("WORLD")) {
                                          var4++;
                                          var3.append("\n§7№")
                                             .append(var6.id)
                                             .append(" §f")
                                             .append(var6.buyerTitle)
                                             .append(" §7")
                                             .append(var6.state)
                                             .append(
                                                var6.state.equals("PENDING")
                                                   ? " (через " + Math.max(0L, (var6.spawnAt - var1) / 1000L) + " с)"
                                                   : " " + var6.cell + " " + (int)var6.x + " " + (int)var6.y + " " + (int)var6.z
                                             );
                                       }
                                    }

                                    if (var4 == 0) {
                                       var3.append(" нет активных");
                                    }

                                    String var7 = var3.toString();
                                    ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal(var7), false);
                                    return 1;
                                 }
                              )
                        ))
                     .then(
                        Commands.literal("spawn")
                           .then(
                              Commands.argument("order", IntegerArgumentType.integer(1))
                                 .executes(
                                    var0x -> {
                                       FLPVSupplier.Order var1 = order(IntegerArgumentType.getInteger(var0x, "order"));
                                       if (var1 != null && var1.state.equals("PENDING")) {
                                          var1.spawnAt = 0L;
                                          var1.nextTryAt = 0L;
                                          ((CommandSourceStack)var0x.getSource())
                                             .sendSuccess(
                                                () -> Component.literal("§a[Поставщик] Заказ №" + var1.id + " будет доставлен в ближайшую секунду"), true
                                             );
                                          return 1;
                                       } else {
                                          ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("Нет такого ожидающего заказа"));
                                          return 0;
                                       }
                                    }
                                 )
                           )
                     ))
                  .then(Commands.literal("remove").then(Commands.argument("order", IntegerArgumentType.integer(1)).executes(var0x -> {
                     FLPVSupplier.Order var1 = order(IntegerArgumentType.getInteger(var0x, "order"));
                     if (var1 != null && (var1.state.equals("PENDING") || var1.state.equals("WORLD"))) {
                        FLPVCrateEntity var2 = var1.state.equals("WORLD") ? crateOf(var1) : null;
                        if (var1.state.equals("PENDING")) {
                           refund(((CommandSourceStack)var0x.getSource()).getServer(), var1, "отменён администратором");
                        } else {
                           var1.state = "CANCELLED";
                           dirty = true;
                           flush();
                           tell(((CommandSourceStack)var0x.getSource()).getServer(), var1, "§6[Поставка] §cЗаказ №" + var1.id + " снят администратором.");
                           notifyOrdersChanged(((CommandSourceStack)var0x.getSource()).getServer(), var1);
                           LAST_MARKS.clear();
                        }

                        if (var2 != null) {
                           var2.discard();
                        }

                        ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§a[Поставщик] Заказ №" + var1.id + " снят"), true);
                        return 1;
                     } else {
                        ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("Нет такого активного заказа"));
                        return 0;
                     }
                  }))))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("neutral")
                        .executes(
                           var0x -> {
                              FLPVSupplier.Order var1 = makeNeutral(((CommandSourceStack)var0x.getSource()).getServer(), System.currentTimeMillis());
                              ((CommandSourceStack)var0x.getSource())
                                 .sendSuccess(
                                    () -> Component.literal(
                                       "§a[Поставщик] Нейтральная поставка №"
                                          + var1.id
                                          + " создана: стаков "
                                          + var1.goods.size()
                                          + ", упадёт в нейтральный квадрат в ближайшие секунды."
                                    ),
                                    true
                                 );
                              return 1;
                           }
                        ))
                     .then(
                        Commands.literal("hours")
                           .then(
                              Commands.argument("hours", IntegerArgumentType.integer(0, 72))
                                 .executes(
                                    var0x -> {
                                       int var1 = IntegerArgumentType.getInteger(var0x, "hours");
                                       config().neutralDropHours = var1;
                                       FLPVJson.write(FLPVJson.dir().resolve("supplier.json"), config(), true);
                                       ((CommandSourceStack)var0x.getSource())
                                          .sendSuccess(
                                             () -> Component.literal(
                                                "§a[Поставщик] Нейтральная поставка: " + (var1 == 0 ? "выключена" : "раз в " + var1 + " ч")
                                             ),
                                             true
                                          );
                                       return 1;
                                    }
                                 )
                           )
                     )
               ))
            .then(
               Commands.literal("reloadcatalog")
                  .executes(
                     var0x -> {
                        FLPVSupplierCatalog.reload(true);
                        ((CommandSourceStack)var0x.getSource())
                           .sendSuccess(() -> Component.literal("§a[Поставщик] Каталог создан заново: позиций " + FLPVSupplierCatalog.all().size()), true);
                        return 1;
                     }
                  )
            )
      );
      FLPVGrid.register(var0);
      FLPVUnitTreasury.register(var0);
      FLPVOrgCommands.registerRoot(var0);
   }

   public record Buyer(FLPVTeam team, FLPVRanks.Subdivision unit, String title, String orgId) {
      public Buyer(FLPVTeam var1, FLPVRanks.Subdivision var2, String var3) {
         this(var1, var2, var3, "");
      }

      public boolean org() {
         return this.orgId != null && !this.orgId.isEmpty();
      }

      public boolean faction() {
         return !this.org() && this.unit == FLPVRanks.Subdivision.NONE;
      }

      public boolean pmc() {
         if (!this.org()) {
            return false;
         } else {
            FLPVOrgs.Org var1 = FLPVOrgs.byId(this.orgId);
            return var1 != null && var1.isPmc();
         }
      }
   }

   public static final class Config {
      public int version = 1;
      public int deliveryDelaySeconds = 180;
      public int maxItemsPerOrder = 30;
      public int maxLinesPerOrder = 12;
      public int maxQtyPerLine = 20;
      public int maxActivePerBuyer = 3;
      public int orderCooldownSeconds = 3;
      public int enemyVisibleSeconds = 30;
      public int enemyCycleSeconds = 180;
      public int groundFallbackAfterSeconds = 300;
      public int giveUpAfterSeconds = 900;
      public int neutralDropHours = 3;
      public String dropFrom = "B3";
      public String dropTo = "G6";
      public boolean blockGunsOutsideTree = true;
   }

   private static final class FLPVBattleCoinsHook {
      static int cost(ServerPlayer var0, FLPVSupplierCatalog.Entry var1, int var2) {
         return !FLPVBattleCoins.exempt(var0) && !FLPVOrgs.ssoRights(var0.getUUID())
            ? FLPVBattleCoins.lineCost(FLPVBattleCoins.priceQSupplier(var1.category, var1.priceDollars), var2)
            : 0;
      }
   }

   private static final class FileState {
      int nextId = 1;
      List<FLPVSupplier.Order> orders = new ArrayList<>();
      long lastNeutralAt;
   }

   public static final class Line {
      public String id;
      public int qty;

      Line(String var1, int var2) {
         this.id = var1;
         this.qty = var2;
      }
   }

   private record Mark(int id, double x, double y, double z, int kind, String cell, int tier) {
   }

   public static final class Order {
      public int id;
      public String team = "";
      public int unit;
      public String org = "";
      public String buyerTitle = "";
      public String ownerUuid = "";
      public String ownerName = "";
      public long created;
      public long spawnAt;
      public String state = "PENDING";
      public List<FLPVSupplier.Line> lines = new ArrayList<>();
      public long paidDollars;
      public int paidMaterials;
      public int paidBattle;
      public int tier = 1;
      public String crateUuid = "";
      public double x;
      public double y;
      public double z;
      public String cell = "";
      public int attempts;
      public long nextTryAt;
      public String deliveredBy = "";
      public long seenAt;
      public boolean neutral;
      public List<String> goods = new ArrayList<>();
      public boolean convoy;
      public boolean crash;
      public long landedAt;
      public double landX;
      public double landZ;
      transient double savedX;
      transient double savedZ;
      transient int missing;
   }
}
