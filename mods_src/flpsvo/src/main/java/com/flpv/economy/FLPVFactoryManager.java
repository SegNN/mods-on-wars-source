package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.apps.FLPVBank;
import com.flpv.apps.FLPVJson;
import com.flpv.compat.MtsVehicleSpawnCompat;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.data.Zone;
import com.flpv.donate.FLPVDonate;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.hangar.FLPVHangarCatalog;
import com.flpv.hangar.FLPVHangarLogic;
import com.flpv.hangar.FLPVVehicleClass;
import com.flpv.industry.FLPVFactoryCobwebs;
import com.flpv.industry.FLPVIndustry;
import com.flpv.industry.FLPVIndustryQuality;
import com.flpv.ivf.IvfRules;
import com.flpv.kit.KitData;
import com.flpv.kpz.FLPVKpz;
import com.flpv.network.FLPVFactoryOpenS2CPacket;
import com.flpv.network.FLPVFactoryOrderC2SPacket;
import com.flpv.network.FLPVFactoryOrdersSyncS2CPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVNpcResultS2CPacket;
import com.flpv.org.FLPVOrgResearch;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVPosts;
import com.flpv.server.FLPVRecruitPath;
import com.flpv.server.FLPVRental;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.FLPVVehicleTerminalManager;
import com.flpv.server.FLPVWipeLaunch;
import com.flpv.server.FLPVZones;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogTypes;
import com.fpsvo.campaign.SvoPhases;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.BufferedReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent.Close;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVFactoryManager {
   public static final int PAY_PERSONAL = 0;
   public static final int PAY_FACTION = 1;
   public static final int PAY_TROPHY = 2;
   private static final double MAX_DIST_SQR = 36.0;
   public static final double PMC_DISCOUNT = 1.3;
   public static final double SSO_OVER_PMC = 1.07;
   private static final int MAX_LINES = 24;
   private static final int MAX_QTY_ITEM = 16;
   private static final int MAX_QTY_VEHICLE = 2;
   private static final int MAX_ACTIVE_PER_PLAYER = 6;
   private static final int MAX_ENTRIES_IN_PACKET = 500;
   private static final long CHEST_PROTECT_MS = 1800000L;
   private static final long GOODS_MS = 900000L;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final List<FLPVFactoryManager.Order> ORDERS = new ArrayList<>();
   private static final Map<UUID, Long> LAST_ORDER = new ConcurrentHashMap<>();
   private static final Map<String, String[]> CHEST_OWNERS = new ConcurrentHashMap<>();
   private static final List<FLPVFactoryManager.Goods> GOODS = new ArrayList<>();
   private static Path goodsFile;
   private static boolean loaded = false;
   private static Path file;
   private static long lastSyncTick = -1000L;
   private static boolean dirty = true;
   private static final int[][] OFFSETS = new int[][]{{0, 0}, {4, 0}, {-4, 0}, {0, 4}, {0, -4}, {4, 4}, {-4, -4}, {4, -4}, {-4, 4}};
   private static final int[][] RING = new int[][]{{8, 0}, {-8, 0}, {0, 8}, {0, -8}, {8, 8}, {-8, -8}, {8, -8}, {-8, 8}};
   private static final int MAX_BLOCKED_TRIES = 40;
   private static final long BLOCKED_RETRY_MS = 5000L;
   private static final String VANISH_TAG = "flpvDeliveryChest";
   private static final Set<String> VANISH = ConcurrentHashMap.newKeySet();

   private FLPVFactoryManager() {
   }

   public static boolean canPayFromFaction(ServerPlayer var0) {
      return FLPVBank.treasuryControl(var0);
   }

   public static FLPVFactoryManager.Pool poolOf(ServerPlayer var0, FLPVTeam var1) {
      if (canPayFromFaction(var0)) {
         return new FLPVFactoryManager.Pool(1, FLPVRanks.Subdivision.NONE, "ФРАКЦИИ", FLPVTreasury.dollars(var1), FLPVMaterials.faction(var1));
      } else {
         FLPVRanks.Subdivision var2 = FLPVUnits.commandedUnit(var0.getUUID(), var1);
         if (var2 != FLPVRanks.Subdivision.NONE) {
            return new FLPVFactoryManager.Pool(
               2,
               var2,
               "ПОДРАЗДЕЛЕНИЯ " + var2.getTag(),
               FLPVUnitTreasury.dollars(var1, var2),
               Math.min(FLPVMaterials.faction(var1), FLPVBank.orderTrophiesLeft(var1, var2))
            );
         } else {
            FLPVOrgs.Org var3 = FLPVOrgs.of(var0.getUUID());
            return var3 != null && var3.isPmc() && var0.getUUID().toString().equals(var3.leader)
               ? new FLPVFactoryManager.Pool(3, FLPVRanks.Subdivision.NONE, "ЧВК «" + var3.name + "»", Math.max(0L, var3.dollars), Math.max(0, var3.materials))
               : new FLPVFactoryManager.Pool(0, FLPVRanks.Subdivision.NONE, "", 0L, 0);
         }
      }
   }

   public static void refresh(ServerPlayer var0, FLPVDummyEntity var1) {
      if (var0 != null && var1 != null) {
         sendOpen(var0, var1.getId());
      }
   }

   public static void open(ServerPlayer var0, FLPVDummyEntity var1) {
      if (var0 != null && var1 != null) {
         FLPVTeam var2 = FLPVTeams.teamOf(var0);
         if (!var2.isPlayable()) {
            var0.sendSystemMessage(Component.literal("§c[Завод] Сначала вступите во фракцию (поговорите с вербовщиком)."));
         } else if (!servesPlayer(var1, var0, var2)) {
            var0.sendSystemMessage(Component.literal("§c[Завод] " + refusal(var1)));
         } else {
            sendOpen(var0, var1.getId());
            String var3 = FLPVFactoryCobwebs.closedReason((ServerLevel)var1.level(), var1.getX(), var1.getY(), var1.getZ(), var0);
            if (var3 != null) {
               reply(var0, false, var3);
            }

            double var4 = qualityOf(var1);
            if (var4 < 0.999) {
               reply(
                  var0,
                  FLPVIndustryQuality.percent(var4) > 0,
                  "Завод повреждён (качество "
                     + FLPVIndustryQuality.percent(var4)
                     + " %): цены выше на "
                     + (FLPVIndustryQuality.factoryPrice(1000, var4) - 1000) / 10
                     + " %, часть позиций недоступна, пока завод и промзону не отремонтируют."
               );
            }
         }
      }
   }

   public static boolean servesPlayer(FLPVDummyEntity var0, ServerPlayer var1, FLPVTeam var2) {
      if (var1.hasPermissions(2)) {
         return true;
      } else {
         String var3 = var0.pmcOrg();
         if (var3 != null && !var3.isEmpty()) {
            return var0.pmcAllows(var1);
         } else {
            FLPVTeam var4 = FLPVTeam.byId(var0.getFactionId());
            if (!var4.isPlayable()) {
               return false;
            } else {
               return FLPVPmcFaction.isMember(var1.getUUID()) ? false : var4 == var2;
            }
         }
      }
   }

   static String refusal(FLPVDummyEntity var0) {
      String var1 = var0.pmcOrg();
      if (var1 != null && !var1.isEmpty()) {
         FLPVOrgs.Org var3 = FLPVOrgs.byId(var1);
         return "Это заводчанин «" + (var3 == null ? "организации" : var3.name) + "»: он работает только со своими бойцами.";
      } else {
         FLPVTeam var2 = FLPVTeam.byId(var0.getFactionId());
         return !var2.isPlayable()
            ? "Этот заводчанин не закреплён за стороной: оператор ставит заводчанина своей стороны (/dummyzavod red|blue, ЧВК и ССО: /fp org npc plant <название>)."
            : "Это завод стороны «" + var2.label() + "»: чужим (и ЧВК) он ничего не продаёт.";
      }
   }

   private static double qualityOf(Entity var0) {
      return FLPVIndustry.qualityAt(var0.level().dimension().location().toString(), var0.getX(), var0.getY(), var0.getZ(), "factory");
   }

   public static int shopPrice(FLPVFactoryCatalog.Entry var0, int var1, double var2, boolean var4) {
      if (var0 != null && "VEHICLE".equals(var0.category) && var1 > 0 && var1 == var0.priceDollars) {
         int var5 = FLPVPriceBook.fleetPrice(var0.vehicleSub, var4);
         if (var5 > 0) {
            return FLPVIndustryQuality.factoryPrice(var5, var2);
         }

         int var6 = FLPVPriceBook.tigrFinal(var0.vehicleSub, var4);
         if (var6 > 0) {
            return var6;
         }
      }

      int var8 = var0 != null && "VEHICLE".equals(var0.category) && var1 > 0
         ? (int)Math.max(1L, Math.round(var1 * FLPVPriceBook.modelFactor(var0.vehicleRegistry, var0.vehicleSub)))
         : var1;
      int var9 = shopPrice(var8, var2, var4);
      if (var0 != null && var9 > 0 && isGear(var0)) {
         var9 = gearPrice(var9);
      }

      if (var0 != null && var4 && "VEHICLE".equals(var0.category) && var1 > 0) {
         int var7 = FLPVPriceBook.pinnedPmc(var0.vehicleSub);
         return var7 > 0 && var1 == var0.priceDollars
            ? (int)Math.max(1L, Math.round(var7 * FLPVPriceBook.factoryFactor()))
            : (int)Math.max(1L, Math.round(var9 * 1.15));
      } else {
         return var9;
      }
   }

   static boolean isGear(FLPVFactoryCatalog.Entry var0) {
      return "ARMOR".equals(var0.category) || "ATTACHMENT".equals(var0.category) || "WEAPON".equals(var0.category) && FLPVArsenal.of(var0) != null;
   }

   public static int gearPrice(int var0) {
      return var0 <= 0 ? var0 : (int)Math.max(1L, Math.round(var0 * FLPVPriceBook.gearFactor()));
   }

   public static int shopDollars(FLPVFactoryCatalog.Entry var0, double var1, boolean var3) {
      int var4 = FLPVFactoryPrices.dollars(var0.id);
      if (var4 < 0 && "gear:tow_rope".equals(var0.id)) {
         return var0.priceDollars;
      } else {
         return var4 >= 0 ? var4 : shopPrice(var0, var0.priceDollars, var1, var3);
      }
   }

   public static int dollarsFor(FLPVFactoryCatalog.Entry var0, double var1, boolean var3, boolean var4) {
      int var5 = shopDollars(var0, var1, var3);
      return var4 && !var3 ? ssoPrice(shopDollars(var0, var1, true), var5) : var5;
   }

   public static int ssoPrice(long var0, long var2) {
      return (int)(var0 <= 0L ? var2 : Math.min(var2, Math.max(1L, Math.round(var0 * 1.07))));
   }

   public static boolean isSso(ServerPlayer var0) {
      return FLPVDonate.ssoActive(var0, FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName()));
   }

   public static int shopMaterials(FLPVFactoryCatalog.Entry var0, double var1, boolean var3) {
      int var4 = FLPVFactoryPrices.materials(var0.id);
      return var4 >= 0 ? var4 : FLPVTrophies.factoryPrice(var0);
   }

   public static int shopPrice(int var0, double var1, boolean var3) {
      int var4 = FLPVPriceBook.scaleInt(FLPVIndustryQuality.factoryPrice(var0, var1));
      double var5 = FLPVPriceBook.factoryFactor();
      if (var4 > 0 && var5 != 1.0) {
         var4 = (int)Math.max(1L, Math.round(var4 * var5));
      }

      return var3 && var4 > 0 ? Math.max(1, (int)Math.round(var4 / 1.3)) : var4;
   }

   private static boolean pmcFree(FLPVFactoryCatalog.Entry var0, boolean var1) {
      return var1 && "ARMOR".equals(var0.category);
   }

   private static void sendOpen(ServerPlayer var0, int var1) {
      FLPVTeam var2 = FLPVTeams.teamOf(var0);
      Entity var3 = var0.level().getEntity(var1);
      double var4 = var3 == null ? 1.0 : qualityOf(var3);
      boolean var6 = FLPVPmcFaction.isMember(var0.getUUID());
      boolean var7 = isSso(var0);
      int var8 = FLPVLevels.getRankIndex(FLPVLevels.getLevel(var0.getUUID()));
      ArrayList var9 = new ArrayList();
      boolean var10 = var3 instanceof FLPVDummyEntity var11 && var11.isPlant();

      for (FLPVFactoryCatalog.Entry var12 : offered(var0, var2, var10)) {
         if (var9.size() >= 500) {
            break;
         }

         String var13 = "";
         if ("VEHICLE".equals(var12.category) && var12.minRank != null && !var12.minRank.isBlank()) {
            int var14 = FLPVVehicleTerminalManager.parseRank(var12.minRank);
            var13 = var14 > var8 && !var0.hasPermissions(2) && !FLPVWipeLaunch.open() && !FLPVOrgs.noLimits(var0.getUUID()) && !FLPVPosts.highPost(var0.getUUID())
               ? FLPVLevels.getRankNameForIndex(var14)
               : "";
         }

         if (!FLPVIndustryQuality.factoryAllows(var4, var12.category)) {
            var13 = "#" + FLPVIndustryQuality.factoryNote(var12.category);
         }

         if (!"VEHICLE".equals(var12.category)) {
            String var18 = FLPVUnitPerks.factoryRefusal(var0, var12.itemId, var12.nbt);
            if (var18 != null) {
               var13 = "#" + var18.toUpperCase(Locale.ROOT);
            }
         }

         var9.add(
            new FLPVFactoryOpenS2CPacket.Item(
               var12.id,
               categoryIndex("ARMOR".equals(var12.category) ? "GEAR" : var12.category),
               var12.name,
               var12.itemId,
               var12.nbt,
               var12.count,
               pmcFree(var12, var6) ? 0 : dollarsFor(var12, var4, var6, var7),
               pmcFree(var12, var6) ? 0 : shopMaterials(var12, var4, var6),
               var12.buildSeconds,
               var13,
               FLPVBattleCoins.exempt(var0) ? 0 : FLPVBattleCoins.priceQ(var12)
            )
         );
      }

      if (var10 || var3 instanceof FLPVDummyEntity) {
         var9.addAll(FLPVTrophyGear.offers(var0));
      }

      FLPVUserDataManager.UserData var16 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      FLPVFactoryManager.Pool var17 = poolOf(var0, var2);
      FLPVNetwork.CHANNEL
         .send(
            PacketDistributor.PLAYER.with(() -> var0),
            new FLPVFactoryOpenS2CPacket(
               var1,
               var16 != null ? var16.dollars : 0,
               FLPVMaterials.get(var0),
               var17.kind() >= 2 ? var17.materials() : FLPVMaterials.faction(var2),
               350000,
               var2.label(),
               var9,
               var17.kind() != 0,
               var17.kind() == 3 ? 2 : var17.kind(),
               var17.label(),
               var17.dollars()
            )
         );
      FLPVTreasury.sync(var0);
      FLPVBattleCoins.send(var0);
   }

   public static List<FLPVFactoryCatalog.Entry> offered(ServerPlayer var0, FLPVTeam var1, boolean var2) {
      ArrayList<FLPVFactoryCatalog.Entry> var3 = new ArrayList<>();
      HashSet var4 = new HashSet();

      for (FLPVFactoryCatalog.Entry var6 : FLPVFactoryCatalog.all()) {
         if (var6.enabled
            && !militaryShopOnly(var6)
            && (var6.post == null || !var6.post.startsWith("case:") || FLPVFractureArmor.postAllows(var0, var6.post))
            && (!var2 || !"VEHICLE".equals(var6.category) || IvfRules.isIvfRegistry(var6.vehicleRegistry))) {
            boolean var7 = sideAllowed(var6, var1) && FLPVResearch.entryUnlockedFor(var0, var1, var6);
            if (!var7 && FLPVFractureArmor.ssoGear(var0, var6)) {
               var7 = true;
            }

            if (!var7) {
               var7 = FLPVAmmoRules.sells(var0, var1, var6);
            }

            if ((var7 || FLPVOrgResearch.allows(var0, var6))
               && (!"AMMO".equals(var6.category) || var6.itemId == null || !var6.itemId.startsWith("ivf:") || var4.add(var6.itemId))
               && (FLPVArsenal.of(var6) == null || var4.add(FLPVArsenal.of(var6).gunId()))) {
               var3.add(var6);
            }
         }
      }

      return var3;
   }

   public static boolean militaryShopOnly(FLPVFactoryCatalog.Entry var0) {
      if (!"ARMOR".equals(var0.category)) {
         return false;
      } else {
         FLPVFractureArmor.Item var1 = FLPVFractureArmor.of(var0.id);
         return var1 == null || !var1.kind().equals("backpack") && !var1.kind().equals("plate") && !var1.id().startsWith("thermal_helmet");
      }
   }

   public static int categoryIndex(String var0) {
      return switch (var0) {
         case "VEHICLE" -> 0;
         case "WEAPON" -> 1;
         case "ARMOR" -> 2;
         case "ATTACHMENT" -> 4;
         case "GEAR" -> 5;
         default -> 3;
      };
   }

   private static boolean sideAllowed(FLPVFactoryCatalog.Entry var0, FLPVTeam var1) {
      if (FLPVFactoryCatalog.bannedFor(var0, var1)) {
         return false;
      } else {
         String var2 = var0.side == null ? "any" : var0.side.toLowerCase();
         return var2.equals("any") || var2.isEmpty() || var2.equals(var1.configName());
      }
   }

   public static void order(ServerPlayer var0, int var1, int var2, List<FLPVFactoryOrderC2SPacket.Line> var3) {
      if (var0 != null && var0.isAlive() && var3 != null && !var3.isEmpty() && var3.size() <= 24) {
         if (var0.level().getEntity(var1) instanceof FLPVDummyEntity var5
            && (var5.isFactory() || var5.isPlant())
            && !(var0.distanceToSqr(var5) > 36.0)
            && var5.pmcAllows(var0)) {
            FLPVTeam var6 = FLPVTeams.teamOf(var0);
            if (!var6.isPlayable()) {
               reply(var0, false, "Сначала вступите во фракцию.");
            } else if (!servesPlayer(var5, var0, var6)) {
               reply(var0, false, refusal(var5));
            } else if (var2 == 2) {
               long var59 = System.currentTimeMillis();
               Long var60 = LAST_ORDER.get(var0.getUUID());
               if (var60 == null || var59 - var60 >= 300L) {
                  LAST_ORDER.put(var0.getUUID(), var59);
                  int var61 = FLPVTrophyGear.sell(var0, var3);
                  sendOpen(var0, var1);
                  reply(var0, var61 > 0, var61 > 0 ? "Трофеи сданы: +" + var61 + " $." : "Здесь нечего сдать: трофеи — оружие и броня другой стороны.");
               }
            } else {
               double var7 = qualityOf(var5);
               boolean var9 = FLPVPmcFaction.isMember(var0.getUUID());
               boolean var10 = isSso(var0);
               String var11 = FLPVFactoryCobwebs.closedReason((ServerLevel)var5.level(), var5.getX(), var5.getY(), var5.getZ(), var0);
               if (var11 != null) {
                  reply(var0, false, var11);
               } else {
                  long var12 = System.currentTimeMillis();
                  Long var14 = LAST_ORDER.get(var0.getUUID());
                  if (var14 == null || var12 - var14 >= 700L) {
                     LAST_ORDER.put(var0.getUUID(), var12);
                     ensureLoaded();
                     synchronized (FLPVFactoryManager.class) {
                        int var16 = 0;

                        for (FLPVFactoryManager.Order var18 : ORDERS) {
                           if (var0.getUUID().toString().equals(var18.owner)) {
                              var16++;
                           }
                        }

                        LinkedHashMap<String, Integer> var62 = new LinkedHashMap<>();

                        for (FLPVFactoryOrderC2SPacket.Line var19 : var3) {
                           if (var19.qty() > 0 && var19.id() != null) {
                              var62.merge(var19.id(), Math.min(var19.qty(), 1000), Integer::sum);
                           }
                        }

                        if (var62.isEmpty()) {
                           reply(var0, false, "Корзина пуста.");
                        } else {
                           int var64 = FLPVLevels.getRankIndex(FLPVLevels.getLevel(var0.getUUID()));
                           long var65 = 0L;
                           long var21 = 0L;
                           int var23 = 1;
                           int var24 = 0;
                           int var25 = 0;
                           boolean var26 = false;
                           ArrayList<Object[]> var27 = new ArrayList<>();

                           for (Entry var29 : var62.entrySet()) {
                              FLPVFactoryCatalog.Entry var30 = FLPVFactoryCatalog.get((String)var29.getKey());
                              boolean var31 = var30 != null && (FLPVOrgResearch.allows(var0, var30) || FLPVAmmoRules.sells(var0, var6, var30));
                              String var32 = var30 != null && var30.enabled ? SvoPhases.saleBlocked(FLPVResearch.nodeOf(var30, var6)) : null;
                              if (var32 != null) {
                                 reply(var0, false, var32);
                                 return;
                              }

                              if (var30 == null || !var30.enabled || !sideAllowed(var30, var6) && !var31 && !FLPVFractureArmor.ssoGear(var0, var30)) {
                                 reply(var0, false, "Позиция недоступна: " + (String)var29.getKey());
                                 return;
                              }

                              if (militaryShopOnly(var30)) {
                                 reply(var0, false, "Броня продаётся только в военторге.");
                                 return;
                              }

                              if (!FLPVFractureArmor.postAllows(var0, var30.post)) {
                                 reply(var0, false, "«" + var30.name + "»: заказывать может только " + FLPVFractureArmor.postText(var30.post) + ".");
                                 return;
                              }

                              boolean var33 = "VEHICLE".equals(var30.category);
                              if (var33 && var5.isPlant() && !IvfRules.isIvfRegistry(var30.vehicleRegistry)) {
                                 reply(var0, false, "На заводе продают только технику IVF.");
                                 return;
                              }

                              if (!FLPVIndustryQuality.factoryAllows(var7, var30.category)) {
                                 reply(
                                    var0,
                                    false,
                                    "Цех повреждён ("
                                       + FLPVIndustryQuality.percent(var7)
                                       + " %): «"
                                       + var30.name
                                       + "» недоступно, нужно "
                                       + FLPVIndustryQuality.factoryMinPercent(var30.category)
                                       + " % прочности."
                                 );
                                 return;
                              }

                              if (!var31 && !FLPVFractureArmor.ssoGear(var0, var30) && !FLPVResearch.entryUnlockedFor(var0, var6, var30)) {
                                 reply(
                                    var0,
                                    false,
                                    FLPVResearch.isFpvBattery(var30.itemId)
                                       ? "«" + var30.name + "»: " + FLPVResearch.deniedFor(var30.itemId)
                                       : (
                                          var33
                                             ? "Вы ещё не изучили технику: " + var30.name + " (КПК, Фракция, ТЕХНИКА: личная прокачка за БО)."
                                             : "Фракция ещё не изучила: " + var30.name + " (КПК, Фракции, Прокачка)."
                                       )
                                 );
                                 return;
                              }

                              String var34 = var33 ? null : FLPVUnitPerks.factoryRefusal(var0, var30.itemId, var30.nbt);
                              if (var34 != null) {
                                 reply(var0, false, "«" + var30.name + "»: " + var34 + ".");
                                 return;
                              }

                              if (var33 && var30.vehicleRegistry != null && !var30.vehicleRegistry.isBlank()) {
                                 String var35 = IvfRules.isIvfRegistry(var30.vehicleRegistry)
                                    ? FLPVHangarCatalog.purchaseProblem(var0, var30.vehicleSub)
                                    : null;
                                 if (var35 != null) {
                                    reply(var0, false, var35);
                                    return;
                                 }

                                 String var36 = FLPVVehicleClass.check(var0, var30.vehicleRegistry, var30.vehicleSub);
                                 if (var36 != null) {
                                    reply(var0, false, var36);
                                    return;
                                 }
                              }

                              int var76 = Math.min((Integer)var29.getValue(), var33 ? 2 : 16);
                              if (var33
                                 && var30.minRank != null
                                 && !var30.minRank.isBlank()
                                 && var64 < FLPVVehicleTerminalManager.parseRank(var30.minRank)
                                 && !var0.hasPermissions(2)
                                 && !FLPVWipeLaunch.open()
                                 && !FLPVOrgs.noLimits(var0.getUUID())
                                 && !FLPVPosts.highPost(var0.getUUID())) {
                                 reply(var0, false, "Звание слишком низкое для: " + var30.name);
                                 return;
                              }

                              var65 += (long)(pmcFree(var30, var9) ? 0 : dollarsFor(var30, var7, var9, var10)) * var76;
                              var21 += (long)(pmcFree(var30, var9) ? 0 : shopMaterials(var30, var7, var9)) * var76;
                              var23 = Math.max(var23, var30.buildSeconds);
                              if (var33) {
                                 var24 += var76;
                              } else {
                                 ItemStack var78 = FLPVFactoryCatalog.buildStack(var30, 1);
                                 if (var78.isEmpty()) {
                                    reply(var0, false, "Позиция временно недоступна: " + var30.name);
                                    return;
                                 }

                                 int var37 = Math.max(1, var30.count) * var76;
                                 var25 += (var37 + var78.getMaxStackSize() - 1) / var78.getMaxStackSize();
                                 var26 = true;
                              }

                              var27.add(new Object[]{var30, var76});
                           }

                           int var66 = 0;
                           if (!FLPVBattleCoins.exempt(var0)) {
                              for (Object[] var70 : var27) {
                                 var66 += FLPVBattleCoins.lineCost(FLPVBattleCoins.priceQ((FLPVFactoryCatalog.Entry)var70[0]), (Integer)var70[1]);
                              }

                              int var68 = FLPVBattleCoins.balance(var0);
                              if (var66 > var68) {
                                 reply(var0, false, FLPVBattleCoins.shortage(var66, var68));
                                 return;
                              }
                           }

                           if (var25 > 27) {
                              reply(var0, false, "Слишком много предметов для одного сундука (максимум 27 слотов).");
                           } else {
                              int var69 = var24 + (var26 ? 1 : 0);
                              if (var16 + var69 > 6) {
                                 reply(var0, false, "Слишком много активных заказов (максимум 6).");
                              } else if (var65 <= 2147483647L && var21 <= 2147483647L) {
                                 FLPVUserDataManager.UserData var71 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
                                 if (var71 == null) {
                                    reply(var0, false, "Данные игрока недоступны.");
                                 } else {
                                    FLPVFactoryManager.Pool var72 = var2 == 1 ? poolOf(var0, var6) : null;
                                    if (var72 != null && var72.kind() == 0) {
                                       reply(
                                          var0,
                                          false,
                                          "Общими средствами платят лидер (казна фракции), командир подразделения (казна подразделения) и бойцы ЧВК (казна ЧВК)."
                                       );
                                    } else {
                                       boolean var73 = var72 != null && var72.kind() == 2;
                                       boolean var74 = var72 != null && var72.kind() == 1;
                                       boolean var75 = var72 != null && var72.kind() == 3;
                                       FLPVOrgs.Org var77 = var75 ? FLPVOrgs.of(var0.getUUID()) : null;
                                       if (var72 != null && (FLPVKpz.isCuffed(var0.getUUID()) || FLPVKpz.isJailed(var0.getUUID()))) {
                                          reply(var0, false, "Задержанный (в наручниках или в КПЗ) не распоряжается казной.");
                                       } else if (var75 && var77 == null) {
                                          reply(var0, false, "Вы не состоите в ЧВК.");
                                       } else {
                                          if (var75) {
                                             if (var72.dollars() < var65) {
                                                reply(var0, false, "Не хватает долларов в казне ЧВК: нужно " + var65 + " $.");
                                                return;
                                             }
                                          } else if (var73) {
                                             if (var72.dollars() < var65) {
                                                reply(
                                                   var0,
                                                   false,
                                                   "Не хватает долларов в казне подразделения " + var72.unit().getTag() + ": нужно " + var65 + " $."
                                                );
                                                return;
                                             }
                                          } else if (var74) {
                                             if (FLPVTreasury.dollars(var6) < var65) {
                                                reply(var0, false, "Не хватает долларов в казне фракции: нужно " + var65 + " $.");
                                                return;
                                             }
                                          } else if (var71.dollars < var65) {
                                             reply(var0, false, "Не хватает долларов: нужно " + var65 + " $.");
                                             return;
                                          }

                                          if (var72 != null && var72.materials() < var21) {
                                             int var80 = FLPVBank.config().commanderOrderTrophiesPerDay;
                                             reply(
                                                var0,
                                                false,
                                                var75
                                                   ? "Не хватает трофеев в казне ЧВК: нужно " + var21 + ", есть " + var72.materials() + "."
                                                   : (
                                                      var73 && FLPVMaterials.faction(var6) >= var21
                                                         ? "Подразделение берёт из фонда стороны до "
                                                            + Math.max(0, var80)
                                                            + " трофеев в сутки: осталось "
                                                            + var72.materials()
                                                            + ", нужно "
                                                            + var21
                                                            + "."
                                                         : "Не хватает трофеев в фонде стороны: нужно "
                                                            + var21
                                                            + ", есть "
                                                            + FLPVMaterials.faction(var6)
                                                            + ". Сдать свои можно в приложении «Банк»."
                                                   )
                                             );
                                          } else if (var72 == null && FLPVMaterials.get(var0) < var21) {
                                             reply(
                                                var0,
                                                false,
                                                "Не хватает ваших трофеев: нужно "
                                                   + var21
                                                   + ", у вас "
                                                   + FLPVMaterials.get(var0)
                                                   + ". Их дают за бой: убийства, технику, квадраты, поставки."
                                             );
                                          } else {
                                             String var79 = "заказ на заводе: " + brief(var27);
                                             boolean var81 = (var73 || var74) && var21 > 0L;
                                             if (var81 && !FLPVMaterials.takeFaction(var6, (int)var21)) {
                                                reply(var0, false, "Фонд стороны изменился: попробуйте ещё раз.");
                                             } else {
                                                if (var75) {
                                                   if (!FLPVOrgs.spendTreasury(var77.id, var65, (int)var21, var0.getGameProfile().getName(), var79)) {
                                                      reply(var0, false, "Казна ЧВК изменилась: попробуйте ещё раз.");
                                                      return;
                                                   }

                                                   FLPVActionLog.log(
                                                      FLPVLogTypes.Type.TREASURY_ORDER,
                                                      var0.getGameProfile().getName(),
                                                      "Казна ЧВК " + var77.name,
                                                      var0.getGameProfile().getName()
                                                         + " оформил заказ на заводе за счёт казны ЧВК "
                                                         + var77.name
                                                         + ": списано "
                                                         + var65
                                                         + " $ и "
                                                         + var21
                                                         + " троф. ("
                                                         + brief(var27)
                                                         + ")",
                                                      -var65,
                                                      "$"
                                                   );
                                                } else if (var73) {
                                                   if (!FLPVUnitTreasury.take(var6, var72.unit(), var65, 0)) {
                                                      if (var81) {
                                                         FLPVMaterials.addFaction(var6, (int)var21);
                                                      }

                                                      reply(var0, false, "Казна подразделения изменилась: попробуйте ещё раз.");
                                                      return;
                                                   }

                                                   FLPVBank.orderTrophies(var6, var72.unit(), (int)var21);
                                                   FLPVTreasuryLog.record(
                                                      var6, var72.unit(), FLPVTreasuryLog.Kind.SPEND, var0.getGameProfile().getName(), -var65, 0, var79
                                                   );
                                                   FLPVTreasuryLog.record(
                                                      var6,
                                                      0,
                                                      FLPVTreasuryLog.Kind.SPEND,
                                                      var0.getGameProfile().getName(),
                                                      0L,
                                                      (int)(-var21),
                                                      var72.unit().getTag() + ", " + var79
                                                   );
                                                   FLPVActionLog.log(
                                                      FLPVLogTypes.Type.TREASURY_ORDER,
                                                      var0.getGameProfile().getName(),
                                                      "Казна подразделения " + var72.unit().getTag(),
                                                      var0.getGameProfile().getName()
                                                         + " оформил заказ на заводе за счёт казны подразделения "
                                                         + var72.unit().getTag()
                                                         + " ("
                                                         + var6.label()
                                                         + "): списано "
                                                         + var65
                                                         + " $ и "
                                                         + var21
                                                         + " троф. ("
                                                         + brief(var27)
                                                         + ")",
                                                      -var65,
                                                      "$"
                                                   );
                                                } else if (var74) {
                                                   if (!FLPVTreasury.takeDollars(var6, var65)) {
                                                      if (var81) {
                                                         FLPVMaterials.addFaction(var6, (int)var21);
                                                      }

                                                      reply(var0, false, "Казна фракции изменилась: попробуйте ещё раз.");
                                                      return;
                                                   }

                                                   FLPVTreasuryLog.record(
                                                      var6, 0, FLPVTreasuryLog.Kind.SPEND, var0.getGameProfile().getName(), -var65, (int)(-var21), var79
                                                   );
                                                   FLPVTreasury.syncTeam(var0.server, var6);
                                                   FLPVActionLog.log(
                                                      FLPVLogTypes.Type.TREASURY_ORDER,
                                                      var0.getGameProfile().getName(),
                                                      "Казна " + var6.label(),
                                                      var0.getGameProfile().getName()
                                                         + " оформил заказ на заводе за счёт казны фракции "
                                                         + var6.label()
                                                         + ": списано "
                                                         + var65
                                                         + " $ и "
                                                         + var21
                                                         + " троф. ("
                                                         + brief(var27)
                                                         + ")",
                                                      -var65,
                                                      "$"
                                                   );
                                                } else {
                                                   FLPVBank.note(var0.getGameProfile().getName(), "Покупка на заводе");
                                                   var71.dollars -= (int)var65;
                                                   FLPVUserDataManager.saveUserData(var0.getUUID(), var71);
                                                }

                                                if (var66 > 0) {
                                                   FLPVBattleCoins.take(var0, var66);
                                                }

                                                if (var72 == null) {
                                                   FLPVMaterials.take(var0, (int)var21);
                                                } else {
                                                   FLPVMaterials.sync(var0);
                                                }

                                                ServerLevel var38 = var0.serverLevel();
                                                Vec3 var39 = var5.deliveryZone();
                                                long var40 = var12 + var23 * 1000L;
                                                int var42 = countAtZone(var38, var39);
                                                LinkedHashSet var43 = new LinkedHashSet();
                                                boolean var44 = false;
                                                ArrayList<FLPVFactoryManager.Line> var45 = new ArrayList<>();
                                                int var46 = 0;
                                                int var47 = 0;
                                                int var48 = 0;

                                                for (Object[] var50 : var27) {
                                                   FLPVFactoryCatalog.Entry var51 = (FLPVFactoryCatalog.Entry)var50[0];
                                                   int var52 = (Integer)var50[1];
                                                   if ("VEHICLE".equals(var51.category)) {
                                                      for (int var91 = 0; var91 < var52; var91++) {
                                                         FLPVFactoryManager.Order var54 = baseOrder(
                                                            var0,
                                                            var6,
                                                            var38,
                                                            var39,
                                                            var5.getYRot() + 180.0F,
                                                            var12,
                                                            var51.buildSeconds * 1000L,
                                                            var72,
                                                            var77
                                                         );
                                                         var54.kind = "VEHICLE";
                                                         var54.title = var51.name;
                                                         var54.vehRegistry = var51.vehicleRegistry;
                                                         var54.vehSub = var51.vehicleSub;
                                                         var54.paidDollars = pmcFree(var51, var9) ? 0 : dollarsFor(var51, var7, var9, var10);
                                                         var54.paidMaterials = pmcFree(var51, var9) ? 0 : shopMaterials(var51, var7, var9);
                                                         var54.paidBattle = FLPVBattleCoins.exempt(var0)
                                                            ? 0
                                                            : FLPVBattleCoins.lineCost(FLPVBattleCoins.priceQ(var51), 1);
                                                         FLPVDeliveryZones.Kind var55 = FLPVDeliveryZones.kindOfVehicle(var51.vehicleRegistry, var51.vehicleSub);
                                                         Zone var56 = zoneIn(var38, var55, var6, var0);
                                                         if (var56 != null && placeInZone(var38, var54, var56, var55)) {
                                                            var43.add(
                                                               (var55 == FLPVDeliveryZones.Kind.AIR ? "вертолёты" : "техника")
                                                                  + " - "
                                                                  + FLPVDeliveryZones.kindOf(var56).title
                                                            );
                                                         } else {
                                                            offsetPosition(var54, var42++);
                                                            var44 = true;
                                                         }

                                                         ORDERS.add(var54);
                                                      }
                                                   } else {
                                                      FLPVFactoryManager.Line var53 = new FLPVFactoryManager.Line();
                                                      var53.entryId = var51.id;
                                                      var53.name = var51.name;
                                                      var53.itemId = var51.itemId;
                                                      var53.nbt = var51.nbt == null ? "" : var51.nbt;
                                                      var53.count = Math.max(1, var51.count);
                                                      var53.qty = var52;
                                                      var53.free = pmcFree(var51, var9);
                                                      var45.add(var53);
                                                      var46 += (pmcFree(var51, var9) ? 0 : dollarsFor(var51, var7, var9, var10)) * var52;
                                                      var47 += (pmcFree(var51, var9) ? 0 : shopMaterials(var51, var7, var9)) * var52;
                                                      var48 += FLPVBattleCoins.exempt(var0)
                                                         ? 0
                                                         : FLPVBattleCoins.lineCost(FLPVBattleCoins.priceQ(var51), var52);
                                                   }
                                                }

                                                if (!var45.isEmpty()) {
                                                   FLPVFactoryManager.Order var83 = baseOrder(
                                                      var0, var6, var38, var39, var5.getYRot() + 180.0F, var12, var23 * 1000L, var72, var77
                                                   );
                                                   var83.kind = "CHEST";
                                                   var83.title = var45.size() == 1
                                                      ? ((FLPVFactoryManager.Line)var45.get(0)).name
                                                      : "Снаряжение (" + var45.size() + " поз.)";
                                                   var83.lines = var45;
                                                   var83.paidDollars = var46;
                                                   var83.paidMaterials = var47;
                                                   var83.paidBattle = var48;
                                                   Zone var85 = zoneIn(var38, FLPVDeliveryZones.Kind.CRATES, var6, var0);
                                                   BlockPos var87 = var85 == null
                                                      ? null
                                                      : FLPVDeliveryZones.chestSpot(var38, var85, var1x -> isChestOfOrder(var38, var1x));
                                                   BlockState var89 = Blocks.CHEST.defaultBlockState();
                                                   if (var87 != null) {
                                                      var83.zoneId = var85.id;
                                                      var83.x = var87.getX() + 0.5;
                                                      var83.y = var87.getY();
                                                      var83.z = var87.getZ() + 0.5;
                                                      var83.zoneX = (var85.minX + var85.maxX) / 2.0;
                                                      var83.zoneZ = (var85.minZ + var85.maxZ) / 2.0;
                                                      if (var85.facing != null) {
                                                         var89 = (BlockState)var89.setValue(ChestBlock.FACING, Direction.fromYRot(var85.facing.intValue()));
                                                      }

                                                      var43.add("ящики - " + FLPVDeliveryZones.kindOf(var85).title);
                                                   } else {
                                                      offsetPosition(var83, var42++);
                                                      var87 = findChestPos(var38, var83);
                                                      var44 = true;
                                                   }

                                                   var83.chestX = var87.getX();
                                                   var83.chestY = var87.getY();
                                                   var83.chestZ = var87.getZ();
                                                   var38.setBlock(var87, var89, 3);
                                                   var83.chestPlaced = true;
                                                   CHEST_OWNERS.put(
                                                      chestKey(var38, var87),
                                                      new String[]{var6.name(), var0.getUUID().toString(), String.valueOf(var40 + 1800000L)}
                                                   );
                                                   ORDERS.add(var83);
                                                }

                                                save();
                                                dirty = true;
                                                FLPVUserDataManager.triggerSync(var0);
                                                ArrayList<String[]> var84 = new ArrayList<>();

                                                for (FLPVFactoryManager.Line var88 : var45) {
                                                   FLPVFactoryCatalog.Entry var90 = FLPVFactoryCatalog.get(var88.entryId);
                                                   var84.add(new String[]{var88.entryId, var90 == null ? "" : var90.category, var88.nbt});
                                                }

                                                FLPVRecruitPath.onFactoryOrder(var0, var84);
                                                reply(
                                                   var0,
                                                   true,
                                                   "Заказ принят. Готовность через "
                                                      + var23
                                                      + " с. Оплачено: "
                                                      + var65
                                                      + " $ + "
                                                      + var21
                                                      + (
                                                         var74
                                                            ? " троф. из казны фракции"
                                                            : (
                                                               var73
                                                                  ? " троф. из казны " + var72.unit().getTag() + " и фонда стороны"
                                                                  : (var75 ? " троф. казны ЧВК" : " троф.")
                                                            )
                                                      )
                                                      + (var43.isEmpty() ? "" : " Выдача: " + String.join("; ", var43) + ".")
                                                      + (
                                                         var44 && !var5.hasDeliveryZone()
                                                            ? " Точка выдачи не задана админом (/fp factory zone set ... или /fp factory setzone): заказ появится рядом с терминалом."
                                                            : ""
                                                      )
                                                );
                                                sendOpen(var0, var1);
                                             }
                                          }
                                       }
                                    }
                                 }
                              } else {
                                 reply(var0, false, "Слишком большой заказ.");
                              }
                           }
                        }
                     }
                  }
               }
            }
         } else {
            reply(var0, false, "Подойдите к терминалу завода.");
         }
      }
   }

   private static String brief(List<Object[]> var0) {
      StringBuilder var1 = new StringBuilder();

      for (Object[] var3 : var0) {
         if (var1.length() > 0) {
            var1.append(", ");
         }

         var1.append(((FLPVFactoryCatalog.Entry)var3[0]).name);
         if ((Integer)var3[1] > 1) {
            var1.append(" ×").append(var3[1]);
         }
      }

      return var1.length() > 46 ? var1.substring(0, 45) + "…" : var1.toString();
   }

   private static FLPVFactoryManager.Order baseOrder(
      ServerPlayer var0, FLPVTeam var1, ServerLevel var2, Vec3 var3, float var4, long var5, long var7, FLPVFactoryManager.Pool var9, FLPVOrgs.Org var10
   ) {
      FLPVFactoryManager.Order var11 = new FLPVFactoryManager.Order();
      var11.id = UUID.randomUUID().toString();
      var11.owner = var0.getUUID().toString();
      var11.ownerName = var0.getGameProfile().getName();
      var11.team = var1.name();
      var11.createdMs = var5;
      var11.totalMs = var7;
      var11.readyAtMs = var5 + var7;
      var11.dim = var2.dimension().location().toString();
      var11.x = var3.x;
      var11.y = var3.y;
      var11.z = var3.z;
      var11.zoneX = var3.x;
      var11.zoneZ = var3.z;
      var11.zoneKnown = true;
      var11.yaw = var4;
      var11.paidFromFaction = var9 != null && var9.kind() == 1;
      var11.paidFromUnit = var9 != null && var9.kind() == 2 ? var9.unit().getId() : 0;
      var11.trophiesFromFund = var9 != null;
      var11.paidFromOrg = var10 == null ? "" : var10.id;
      return var11;
   }

   private static Zone zoneIn(ServerLevel var0, FLPVDeliveryZones.Kind var1, FLPVTeam var2, ServerPlayer var3) {
      Zone var4 = FLPVDeliveryZones.forOrder(var1, var2, var3 == null ? null : var3.getUUID());
      return var4 != null && var0.dimension().location().toString().equals(var4.dimension) ? var4 : null;
   }

   private static boolean placeInZone(ServerLevel var0, FLPVFactoryManager.Order var1, Zone var2, FLPVDeliveryZones.Kind var3) {
      List<double[]> var4 = FLPVDeliveryZones.spots(var0, var2, var3);
      if (var4.isEmpty()) {
         return false;
      } else {
         double[] var5 = null;

         for (double[] var7 : var4) {
            if (!spotTaken(var1.dim, var2.id, var7[0], var7[2], var3.step)) {
               var5 = var7;
               break;
            }
         }

         if (var5 == null) {
            var5 = (double[])var4.get(countInZone(var1.dim, var2.id) % var4.size());
         }

         var1.zoneId = var2.id;
         var1.x = var5[0];
         var1.y = var5[1];
         var1.z = var5[2];
         var1.zoneX = (var2.minX + var2.maxX) / 2.0;
         var1.zoneZ = (var2.minZ + var2.maxZ) / 2.0;
         var1.zoneKnown = true;
         if (var2.facing != null) {
            var1.yaw = var2.facing.intValue();
         }

         return true;
      }
   }

   private static boolean spotTaken(String var0, String var1, double var2, double var4, int var6) {
      for (FLPVFactoryManager.Order var8 : ORDERS) {
         if (var1.equals(var8.zoneId) && var0.equals(var8.dim) && Math.abs(var8.x - var2) < var6 * 0.9 && Math.abs(var8.z - var4) < var6 * 0.9) {
            return true;
         }
      }

      return false;
   }

   private static int countInZone(String var0, String var1) {
      int var2 = 0;

      for (FLPVFactoryManager.Order var4 : ORDERS) {
         if (var1.equals(var4.zoneId) && var0.equals(var4.dim)) {
            var2++;
         }
      }

      return var2;
   }

   private static List<double[]> spawnCandidates(ServerLevel var0, FLPVFactoryManager.Order var1) {
      ArrayList var2 = new ArrayList();
      Zone var3 = var1.zoneId != null && !var1.zoneId.isEmpty() ? FLPVZones.get(var1.zoneId) : null;
      FLPVDeliveryZones.Kind var4 = var3 == null ? null : FLPVDeliveryZones.kindOf(var3);
      if (var3 != null && var4 != null) {
         if (var3.contains(var1.dim, var1.x, var1.y + 0.5, var1.z)) {
            var2.add(new double[]{var1.x, var1.z, var1.y});
         }

         for (double[] var6 : FLPVDeliveryZones.spots(var0, var3, var4)) {
            if (Math.abs(var6[0] - var1.x) > 0.01 || Math.abs(var6[2] - var1.z) > 0.01) {
               var2.add(new double[]{var6[0], var6[2], var6[1]});
            }
         }

         if (!var2.isEmpty()) {
            return var2;
         }
      }

      var2.add(new double[]{var1.x, var1.z});
      if (!var1.zoneKnown) {
         return var2;
      } else {
         for (int[] var8 : OFFSETS) {
            double var9 = var1.zoneX + var8[0];
            double var11 = var1.zoneZ + var8[1];
            if (Math.abs(var9 - var1.x) > 0.01 || Math.abs(var11 - var1.z) > 0.01) {
               var2.add(new double[]{var9, var11});
            }
         }

         for (int[] var18 : RING) {
            var2.add(new double[]{var1.zoneX + var18[0], var1.zoneZ + var18[1]});
         }

         return var2;
      }
   }

   private static void offsetPosition(FLPVFactoryManager.Order var0, int var1) {
      int[] var2 = OFFSETS[Math.floorMod(var1, OFFSETS.length)];
      var0.x = var0.x + var2[0];
      var0.z = var0.z + var2[1];
   }

   private static int countAtZone(ServerLevel var0, Vec3 var1) {
      int var2 = 0;
      String var3 = var0.dimension().location().toString();

      for (FLPVFactoryManager.Order var5 : ORDERS) {
         if (var3.equals(var5.dim) && Math.abs(var5.x - var1.x) < 6.5 && Math.abs(var5.z - var1.z) < 6.5) {
            var2++;
         }
      }

      return var2;
   }

   public static List<BlockPos> placeGoodsChests(ServerLevel var0, Vec3 var1, FLPVTeam var2, UUID var3, List<ItemStack> var4) {
      ArrayList<BlockPos> var5 = new ArrayList<>();
      BlockPos var6 = BlockPos.containing(var1);
      int var7 = (var4.size() + 26) / 27;
      if (var7 >= 1 && var7 <= 8) {
         for (int var8 = 1; var8 <= 6 && var5.size() < var7; var8++) {
            for (int var9 = 1; var9 >= -3 && var5.size() < var7; var9--) {
               for (int var10 = -var8; var10 <= var8 && var5.size() < var7; var10++) {
                  for (int var11 = -var8; var11 <= var8 && var5.size() < var7; var11++) {
                     if (Math.max(Math.abs(var10), Math.abs(var11)) == var8) {
                        BlockPos var12 = var6.offset(var10, var9, var11);
                        if (!var5.contains(var12)
                           && var0.hasChunkAt(var12)
                           && var0.getBlockState(var12).canBeReplaced()
                           && var0.getBlockState(var12.below()).isSolid()
                           && !isChestOfOrder(var0, var12)
                           && var0.getBlockState(var12.above()).canBeReplaced()) {
                           var5.add(var12);
                        }
                     }
                  }
               }
            }
         }

         if (var5.size() < var7) {
            return new ArrayList<>();
         } else {
            ArrayList<BlockPos> var14 = new ArrayList<>();
            int var15 = 0;

            for (BlockPos var17 : var5) {
               var0.setBlock(var17, Blocks.CHEST.defaultBlockState(), 3);
               if (var0.getBlockEntity(var17) instanceof ChestBlockEntity var18) {
                  for (int var19 = 0; var19 < var18.getContainerSize() && var15 < var4.size(); var19++) {
                     var18.setItem(var19, (ItemStack)var4.get(var15++));
                  }

                  var18.setChanged();
                  markVanishing(var0, var17, var18);
                  CHEST_OWNERS.put(chestKey(var0, var17), new String[]{var2.name(), var3.toString(), String.valueOf(System.currentTimeMillis() + 1800000L)});
                  var14.add(var17);
               }
            }

            return var14;
         }
      } else {
         return var5;
      }
   }

   public static List<BlockPos> placeGoodsChestsScattered(ServerLevel var0, Vec3 var1, FLPVTeam var2, UUID var3, List<ItemStack> var4) {
      ArrayList<ItemStack> var5 = new ArrayList<>(var4);
      Collections.shuffle(var5, new Random(var0.getGameTime() ^ System.nanoTime()));
      int var6 = Math.max(1, (var5.size() + 26) / 27);
      ArrayList<ItemStack> var7 = new ArrayList<>();

      for (int var8 = 0; var8 < var6 * 27; var8++) {
         var7.add(var8 < var5.size() ? (ItemStack)var5.get(var8) : ItemStack.EMPTY);
      }

      Collections.shuffle(var7, new Random(System.nanoTime()));
      return placeGoodsChests(var0, var1, var2, var3, var7);
   }

   private static BlockPos findChestPos(ServerLevel var0, FLPVFactoryManager.Order var1) {
      BlockPos var2 = BlockPos.containing(var1.x, var1.y, var1.z);
      ArrayList<int[]> var3 = new ArrayList<>();

      for (int var4 = -4; var4 <= 4; var4++) {
         for (int var5 = -4; var5 <= 4; var5++) {
            var3.add(new int[]{var4, var5});
         }
      }

      Collections.shuffle(var3, new Random());

      for (int var8 = 0; var8 >= -3; var8--) {
         for (int[] var6 : var3) {
            BlockPos var7 = var2.offset(var6[0], var8, var6[1]);
            if (var0.hasChunkAt(var7) && var0.getBlockState(var7).canBeReplaced() && var0.getBlockState(var7.below()).isSolid() && !isChestOfOrder(var0, var7)) {
               return var7;
            }
         }
      }

      return var2;
   }

   private static void markVanishing(ServerLevel var0, BlockPos var1, ChestBlockEntity var2) {
      var2.getPersistentData().putBoolean("flpvDeliveryChest", true);
      var2.setChanged();
      VANISH.add(chestKey(var0, var1));
   }

   private static boolean isEmpty(ChestBlockEntity var0) {
      for (int var1 = 0; var1 < var0.getContainerSize(); var1++) {
         if (!var0.getItem(var1).isEmpty()) {
            return false;
         }
      }

      return true;
   }

   private static boolean vanishIfEmpty(ServerLevel var0, BlockPos var1) {
      if (!(var0.hasChunkAt(var1) && var0.getBlockEntity(var1) instanceof ChestBlockEntity var2)) {
         return false;
      } else if (var2.getPersistentData().getBoolean("flpvDeliveryChest") && isEmpty(var2)) {
         synchronized (FLPVFactoryManager.class) {
            if (isChestOfOrder(var0, var1)) {
               return false;
            }
         }

         takeAway(var0, var1);
         synchronized (FLPVFactoryManager.class) {
            if (GOODS.removeIf(var2x -> at(var2x, var0, var1))) {
               saveGoods();
               dirty = true;
            }

            return true;
         }
      } else {
         return false;
      }
   }

   private static void takeAway(ServerLevel var0, BlockPos var1) {
      var0.removeBlock(var1, false);
      var0.sendParticles(ParticleTypes.POOF, var1.getX() + 0.5, var1.getY() + 0.5, var1.getZ() + 0.5, 8, 0.25, 0.25, 0.25, 0.02);
      CHEST_OWNERS.remove(chestKey(var0, var1));
      VANISH.remove(chestKey(var0, var1));
   }

   private static boolean at(FLPVFactoryManager.Goods var0, ServerLevel var1, BlockPos var2) {
      return var0.x == var2.getX() && var0.y == var2.getY() && var0.z == var2.getZ() && var1.dimension().location().toString().equals(var0.dim);
   }

   private static String keyOf(FLPVFactoryManager.Goods var0) {
      return var0.dim + "|" + var0.x + "," + var0.y + "," + var0.z;
   }

   private static void lock(FLPVFactoryManager.Goods var0) {
      CHEST_OWNERS.put(keyOf(var0), new String[]{var0.team, var0.owner, String.valueOf(Long.MAX_VALUE), var0.ownerName});
   }

   private static void checkGoods(MinecraftServer var0) {
      if (!GOODS.isEmpty()) {
         long var1 = System.currentTimeMillis();
         boolean var3 = false;
         Iterator var4 = GOODS.iterator();

         while (var4.hasNext()) {
            FLPVFactoryManager.Goods var5 = (FLPVFactoryManager.Goods)var4.next();
            ServerPlayer var6 = var0.getPlayerList().getPlayer(UUID.fromString(var5.owner));
            if (!var5.warned && var5.until - var1 <= 300000L && var5.until > var1) {
               var3 = true;
               var5.warned = true;
               if (var6 != null) {
                  var6.sendSystemMessage(
                     Component.literal(
                        "§e[Завод] Заказ «" + var5.title + "» ждёт ещё 5 минут [" + var5.x + " " + var5.y + " " + var5.z + "], потом пропадёт."
                     )
                  );
               }
            }

            ServerLevel var7 = levelOf(var0, var5.dim);
            BlockPos var8 = new BlockPos(var5.x, var5.y, var5.z);
            LevelChunk var9 = var7 == null ? null : var7.getChunkSource().getChunkNow(var5.x >> 4, var5.z >> 4);
            if (var9 != null) {
               boolean var10 = var9.getBlockEntity(var8) instanceof ChestBlockEntity;
               if (!var10 || var1 >= var5.until) {
                  var4.remove();
                  var3 = true;
                  if (var10) {
                     ((ChestBlockEntity)var9.getBlockEntity(var8)).clearContent();
                     takeAway(var7, var8);
                     if (var6 != null) {
                        var6.sendSystemMessage(Component.literal("§c[Завод] Заказ «" + var5.title + "» пропал: за 15 минут его не забрали."));
                     }

                     FLPV.LOGGER.info("[FLPV] factory: the order {} of {} was not taken in time and is gone", var5.title, var5.ownerName);
                  } else {
                     CHEST_OWNERS.remove(keyOf(var5));
                     VANISH.remove(keyOf(var5));
                  }
               }
            }
         }

         if (var3) {
            saveGoods();
            dirty = true;
         }
      }
   }

   public static void marksChanged() {
      dirty = true;
   }

   public static synchronized void expireForTests(UUID var0, long var1) {
      for (FLPVFactoryManager.Goods var4 : GOODS) {
         if (var4.owner.equals(var0.toString())) {
            var4.until = System.currentTimeMillis() + var1;
         }
      }
   }

   @SubscribeEvent
   public static void onChestClosed(Close var0) {
      if (var0.getEntity().level() instanceof ServerLevel var1) {
         if (var0.getContainer() instanceof ChestMenu var5 && var5.getContainer() instanceof ChestBlockEntity var3) {
            vanishIfEmpty(var1, var3.getBlockPos());
         }
      }
   }

   private static void checkVanishing(MinecraftServer var0) {
      if (!VANISH.isEmpty()) {
         for (String var2 : new ArrayList<>(VANISH)) {
            int var3 = var2.indexOf(124);
            if (var3 < 0) {
               VANISH.remove(var2);
            } else {
               ServerLevel var4 = levelOf(var0, var2.substring(0, var3));
               String[] var5 = var2.substring(var3 + 1).split(",");
               if (var4 != null && var5.length == 3) {
                  BlockPos var6 = new BlockPos(Integer.parseInt(var5[0]), Integer.parseInt(var5[1]), Integer.parseInt(var5[2]));
                  if (var4.hasChunkAt(var6)) {
                     if (!var4.getBlockState(var6).is(Blocks.CHEST)) {
                        VANISH.remove(var2);
                     } else {
                        vanishIfEmpty(var4, var6);
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean isChestOfOrder(ServerLevel var0, BlockPos var1) {
      String var2 = var0.dimension().location().toString();

      for (FLPVFactoryManager.Order var4 : ORDERS) {
         if ("CHEST".equals(var4.kind)
            && var2.equals(var4.dim)
            && var4.chestX == var1.getX()
            && var4.chestY == var1.getY()
            && var4.chestZ == var1.getZ()) {
            return true;
         }
      }

      return false;
   }

   private static String chestKey(ServerLevel var0, BlockPos var1) {
      return var0.dimension().location() + "|" + var1.getX() + "," + var1.getY() + "," + var1.getZ();
   }

   private static void reply(ServerPlayer var0, boolean var1, String var2) {
      FLPVUserDataManager.UserData var3 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      FLPVTeam var4 = FLPVTeams.teamOf(var0);
      FLPVNetwork.CHANNEL
         .send(
            PacketDistributor.PLAYER.with(() -> var0),
            new FLPVNpcResultS2CPacket(
               var1, var2, var3 != null ? var3.dollars : 0, FLPVMaterials.get(var0), var4.isPlayable() ? FLPVMaterials.faction(var4) : 0
            )
         );
      FLPVTreasury.sync(var0);
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         MinecraftServer var1 = var0.getServer();
         long var2 = var1.getTickCount();
         if (var2 % 20L == 0L) {
            ensureLoaded();
            synchronized (FLPVFactoryManager.class) {
               long var5 = System.currentTimeMillis();
               Iterator var7 = ORDERS.iterator();
               boolean var8 = false;

               while (var7.hasNext()) {
                  FLPVFactoryManager.Order var9 = (FLPVFactoryManager.Order)var7.next();
                  if (var9.readyAtMs <= var5) {
                     boolean var10;
                     try {
                        var10 = complete(var1, var9);
                     } catch (Throwable var14) {
                        FLPV.LOGGER.error("Factory order {} failed", var9.title, var14);
                        var9.retries++;
                        var10 = var9.retries >= 3;
                        if (!var10) {
                           var9.readyAtMs = var5 + 10000L;
                        }
                     }

                     if (var10) {
                        var7.remove();
                        var8 = true;
                     }
                  }
               }

               if (var8) {
                  save();
                  dirty = true;
               }

               checkGoods(var1);
               if (dirty || var2 - lastSyncTick >= 100L) {
                  dirty = false;
                  lastSyncTick = var2;

                  try {
                     syncLabels(var1);
                  } catch (Throwable var13) {
                     FLPV.LOGGER.error("Factory label sync failed", var13);
                  }
               }
            }

            checkVanishing(var1);
            long var16 = System.currentTimeMillis();
            CHEST_OWNERS.values().removeIf(var2x -> Long.parseLong(var2x[2]) < var16);
         }
      }
   }

   private static boolean complete(MinecraftServer var0, FLPVFactoryManager.Order var1) {
      ServerLevel var2 = levelOf(var0, var1.dim);
      if (var2 == null) {
         return false;
      } else {
         ServerPlayer var3 = var0.getPlayerList().getPlayer(UUID.fromString(var1.owner));
         if ("VEHICLE".equals(var1.kind)) {
            if (var3 == null) {
               var1.waitNote = "ЖДЁТ ВЛАДЕЛЬЦА";
               return false;
            } else if (var3.level() != var2) {
               var1.waitNote = "ЖДЁТ ВЛАДЕЛЬЦА В МИРЕ ЗАВОДА";
               return false;
            } else {
               BlockPos var21 = BlockPos.containing(var1.x, var1.y, var1.z);
               if (!var2.hasChunkAt(var21)) {
                  var2.getChunk(var21.getX() >> 4, var21.getZ() >> 4);
                  if (!var2.hasChunkAt(var21)) {
                     var1.waitNote = "ЖДЁТ ЗАГРУЗКИ ЗОНЫ";
                     return false;
                  }
               }

               FLPVVehicleTerminalManager.VehicleConfig var22 = findVehicleConfig(var1.vehRegistry, var1.vehSub, var1.team);
               MtsVehicleSpawnCompat.SpawnResult var24 = null;
               double var28 = var1.x;
               double var30 = var1.z;
               double var31 = var1.y;
               Zone var13 = var1.zoneId != null && !var1.zoneId.isEmpty() ? FLPVZones.get(var1.zoneId) : null;
               float var14 = var13 != null && var13.facing != null ? var13.facing.intValue() : var1.yaw;
               String var15 = null;
               int var16 = 0;

               for (double[] var18 : spawnCandidates(var2, var1)) {
                  double var19 = var18.length > 2 ? var18[2] : var1.y;
                  var24 = MtsVehicleSpawnCompat.spawnVehicle(var3, var22, var1.vehRegistry, var1.vehSub, var18[0], var19, var18[1], var14);
                  var16++;
                  if (!var24.success() && var24.blocked() && var15 == null) {
                     var15 = var24.message();
                  }

                  if (var24.success()) {
                     var28 = var18[0];
                     var30 = var18[1];
                     var31 = var19;
                     break;
                  }

                  if (!var24.blocked()) {
                     break;
                  }
               }

               if (var24 != null && var24.success()) {
                  var1.waitNote = "";
                  var3.sendSystemMessage(
                     Component.literal(
                        "§a[Завод] Техника готова: §e"
                           + var1.title
                           + " §7(в зоне выдачи ["
                           + (int)Math.floor(var28)
                           + " "
                           + (int)Math.floor(var31)
                           + " "
                           + (int)Math.floor(var30)
                           + "])"
                     )
                  );
                  return true;
               } else if (var24 != null && var24.blocked()) {
                  var1.blockedTries++;
                  String var32 = (var15 != null ? var15 : var24.message()) + (var16 > 1 ? " (проверено точек зоны: " + var16 + ")" : "");
                  var1.waitNote = "ВЫДАЧА…";
                  FLPVHangarLogic.logRefusal(var3, "заказ завода «" + var1.title + "», попытка " + var1.blockedTries + ": " + var32);
                  if (var1.blockedTries >= 40) {
                     refund(var0, var1, var3, "Зона выдачи всё время занята: " + var32);
                     return true;
                  } else {
                     if (var1.blockedTries == 1) {
                        var3.sendSystemMessage(
                           Component.literal(
                              "§e[Завод] " + var32 + " Техника «" + var1.title + "» будет выдана, как только зона освободится (уйдите из зоны выдачи)."
                           )
                        );
                     }

                     var1.readyAtMs = System.currentTimeMillis() + 5000L;
                     return false;
                  }
               } else {
                  var1.retries++;
                  if (var1.retries >= 3) {
                     refund(var0, var1, var3, "Не удалось выдать технику: " + var24.message());
                     return true;
                  } else {
                     var1.waitNote = "ПОВТОР ВЫДАЧИ";
                     var1.readyAtMs = System.currentTimeMillis() + 10000L;
                     return false;
                  }
               }
            }
         } else {
            BlockPos var4 = new BlockPos(var1.chestX, var1.chestY, var1.chestZ);
            if (!var2.hasChunkAt(var4)) {
               return false;
            } else {
               ChestBlockEntity var5;
               if (var2.getBlockEntity(var4) instanceof ChestBlockEntity var6) {
                  var5 = var6;
               } else {
                  var2.setBlock(var4, Blocks.CHEST.defaultBlockState(), 3);
                  if (!(var2.getBlockEntity(var4) instanceof ChestBlockEntity var25)) {
                     refund(var0, var1, var3, "Сундук не удалось разместить");
                     return true;
                  }

                  var5 = var25;
               }

               int var23 = 0;

               for (FLPVFactoryManager.Line var29 : var1.lines) {
                  FLPVFactoryCatalog.Entry var9 = FLPVFactoryCatalog.get(var29.entryId);
                  ItemStack var10 = var9 != null ? FLPVFactoryCatalog.buildStack(var9, var29.qty) : ItemStack.EMPTY;

                  while (!var10.isEmpty() && var23 < var5.getContainerSize()) {
                     int var11 = Math.min(var10.getCount(), var10.getMaxStackSize());
                     ItemStack var12 = var10.copy();
                     var12.setCount(var11);
                     if (var29.free) {
                        KitData.markLocker(var12);
                     }

                     var5.setItem(var23++, var12);
                     var10.shrink(var11);
                  }
               }

               var5.setChanged();
               markVanishing(var2, var4, var5);
               FLPVFactoryManager.Goods var27 = new FLPVFactoryManager.Goods();
               var27.dim = var1.dim;
               var27.x = var4.getX();
               var27.y = var4.getY();
               var27.z = var4.getZ();
               var27.owner = var1.owner;
               var27.ownerName = var1.ownerName == null ? "" : var1.ownerName;
               var27.team = var1.team;
               var27.title = var1.title == null ? "Снаряжение" : var1.title;
               var27.until = System.currentTimeMillis() + 900000L;
               GOODS.removeIf(var2x -> at(var2x, var2, var4));
               GOODS.add(var27);
               saveGoods();
               lock(var27);
               if (var3 != null) {
                  var3.sendSystemMessage(
                     Component.literal(
                        "§a[Завод] Заказ готов: §e"
                           + var1.title
                           + " §7— сундук в зоне выдачи ["
                           + var1.chestX
                           + " "
                           + var1.chestY
                           + " "
                           + var1.chestZ
                           + "]. Открыть его можете только вы, метка на сундуке и на карте. Через 15 минут он пропадёт."
                     )
                  );
               }

               return true;
            }
         }
      }
   }

   public static synchronized List<FLPVFactoryManager.Order> ordersForTests(UUID var0) {
      ensureLoaded();
      ArrayList var1 = new ArrayList();

      for (FLPVFactoryManager.Order var3 : ORDERS) {
         if (var0.toString().equals(var3.owner)) {
            var1.add(var3);
         }
      }

      return var1;
   }

   public static synchronized void refundForTests(MinecraftServer var0, FLPVFactoryManager.Order var1) {
      if (ORDERS.remove(var1)) {
         refund(var0, var1, var0.getPlayerList().getPlayer(UUID.fromString(var1.owner)), "Проверка");
         save();
         dirty = true;
      }
   }

   private static void refund(MinecraftServer var0, FLPVFactoryManager.Order var1, ServerPlayer var2, String var3) {
      UUID var4 = UUID.fromString(var1.owner);
      FLPVTeam var5 = FLPVTeam.valueOf(var1.team);
      boolean var6 = var1.paidFromOrg != null && !var1.paidFromOrg.isEmpty();
      boolean var7 = var1.trophiesFromFund;
      int var8 = var7 && !var6 ? var1.paidMaterials : 0;
      FLPVRanks.Subdivision var9 = FLPVRanks.Subdivision.byId(var1.paidFromUnit);
      String var10 = "возврат за завод: " + (var1.title == null ? "" : var1.title);
      FLPVUserDataManager.UserData var11 = FLPVUserDataManager.getUserData(var4, var1.ownerName);
      if (var8 > 0) {
         FLPVMaterials.addFaction(var5, var8);
      }

      if (var6) {
         FLPVOrgs.refundTreasury(var1.paidFromOrg, var1.paidDollars, var7 ? var1.paidMaterials : 0, var10);
      } else if (var9 != FLPVRanks.Subdivision.NONE) {
         FLPVUnitTreasury.add(var5, var9, var1.paidDollars, 0);
         FLPVBank.orderTrophies(var5, var9, -var8);
         FLPVTreasuryLog.record(var5, var9, FLPVTreasuryLog.Kind.INCOME, var1.ownerName, var1.paidDollars, 0, var10);
         FLPVTreasuryLog.record(var5, 0, FLPVTreasuryLog.Kind.INCOME, var1.ownerName, 0L, var8, var9.getTag() + ", " + var10);
      } else if (var1.paidFromFaction) {
         FLPVTreasury.addDollars(var5, var1.paidDollars);
         FLPVTreasuryLog.record(var5, 0, FLPVTreasuryLog.Kind.INCOME, var1.ownerName, var1.paidDollars, var8, var10);
         FLPVTreasury.syncTeam(var0, var5);
      } else if (var11 != null) {
         FLPVBank.note(var1.ownerName, "Возврат за заказ на заводе");
         var11.dollars = (int)Math.min(2147483647L, (long)var11.dollars + var1.paidDollars);
         FLPVUserDataManager.saveUserData(var4, var11);
      }

      if (var7) {
         if (var2 != null) {
            FLPVMaterials.sync(var2);
         }
      } else if (var2 != null) {
         FLPVMaterials.add(var2, var1.paidMaterials);
      } else if (var11 != null) {
         var11.materials = Math.min(10000, var11.materials + var1.paidMaterials);
         FLPVUserDataManager.saveUserData(var4, var11);
      }

      if (var1.paidBattle > 0) {
         FLPVBattleCoins.refund(var4, var1.ownerName, var1.paidBattle);
         if (var2 != null) {
            FLPVBattleCoins.send(var2);
         }
      }

      if (var2 != null) {
         var2.sendSystemMessage(Component.literal("§c[Завод] " + var3 + ". Оплата возвращена" + (var7 ? " в казну." : ".")));
         FLPVUserDataManager.triggerSync(var2);
      }
   }

   private static FLPVVehicleTerminalManager.VehicleConfig findVehicleConfig(String var0, String var1, String var2) {
      for (FLPVVehicleTerminalManager.VehicleConfig var4 : FLPVVehicleTerminalManager.getConfiguredVehicles()) {
         if (var4.registryName.equalsIgnoreCase(var0)
            && var4.subName != null
            && var4.subName.equalsIgnoreCase(var1)
            && var4.side != null
            && var4.side.equalsIgnoreCase(var2)) {
            return var4;
         }
      }

      for (FLPVVehicleTerminalManager.VehicleConfig var6 : FLPVVehicleTerminalManager.getConfiguredVehicles()) {
         if (var6.registryName.equalsIgnoreCase(var0) && var6.subName != null && var6.subName.equalsIgnoreCase(var1)) {
            return var6;
         }
      }

      return null;
   }

   private static ServerLevel levelOf(MinecraftServer var0, String var1) {
      ResourceLocation var2 = ResourceLocation.tryParse(var1);
      return var2 == null ? null : var0.getLevel(ResourceKey.create(Registries.DIMENSION, var2));
   }

   private static void syncLabels(MinecraftServer var0) {
      long var1 = System.currentTimeMillis();

      for (ServerPlayer var4 : var0.getPlayerList().getPlayers()) {
         FLPVTeam var5 = FLPVTeams.teamOf(var4);
         ArrayList var6 = new ArrayList();
         String var7 = var4.getUUID().toString();

         for (int var8 = 0; var8 < 2; var8++) {
            for (FLPVFactoryManager.Order var10 : ORDERS) {
               boolean var11 = var7.equals(var10.owner);
               if (var11 == (var8 == 0)
                  && (var11 || var10.team.equals(var5.name()))
                  && var6.size() < 32
                  && var4.level().dimension().location().toString().equals(var10.dim)) {
                  var6.add(
                     new FLPVFactoryOrdersSyncS2CPacket.View(
                        var10.id.hashCode(),
                        var10.x,
                        var10.y,
                        var10.z,
                        "VEHICLE".equals(var10.kind) ? 0 : 1,
                        var10.title,
                        var10.ownerName,
                        (int)Math.max(0L, Math.min(2147483647L, var10.readyAtMs - var1)),
                        (int)Math.min(2147483647L, var10.totalMs),
                        var10.waitNote == null ? "" : var10.waitNote
                     )
                  );
               }
            }
         }

         String var12 = var4.level().dimension().location().toString();

         for (FLPVFactoryManager.Goods var15 : GOODS) {
            if (var1 < var15.until && var4.getUUID().toString().equals(var15.owner) && var15.dim.equals(var12)) {
               var6.add(
                  0,
                  new FLPVFactoryOrdersSyncS2CPacket.View(
                     var15.hashCode(),
                     var15.x + 0.5,
                     var15.y,
                     var15.z + 0.5,
                     2,
                     var15.title,
                     var15.ownerName,
                     (int)Math.min(var15.until - var1, 900000L),
                     900000
                  )
               );
            }
         }

         FLPVFactoryOrdersSyncS2CPacket.View var14 = FLPVRental.mark(var4, var1);
         if (var14 != null) {
            var6.add(0, var14);
         }

         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var4), new FLPVFactoryOrdersSyncS2CPacket(var6));
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onChestOpen(RightClickBlock var0) {
      if (!var0.getLevel().isClientSide()) {
         if (var0.getLevel() instanceof ServerLevel var1 && var0.getEntity() instanceof ServerPlayer var2) {
            if (!CHEST_OWNERS.isEmpty() || !ORDERS.isEmpty()) {
               BlockPos var10 = var0.getPos();
               String[] var4 = CHEST_OWNERS.get(chestKey(var1, var10));
               boolean var5;
               synchronized (FLPVFactoryManager.class) {
                  var5 = isChestOfOrder(var1, var10);
               }

               if (var4 != null || var5) {
                  boolean var11 = var0.getHand() == InteractionHand.MAIN_HAND;
                  if (var5) {
                     var0.setCanceled(true);
                     var0.setCancellationResult(InteractionResult.FAIL);
                     if (var11) {
                        var2.displayClientMessage(Component.literal("§e[Завод] Сборка ещё идёт."), true);
                     }
                  } else {
                     if (!chestAllowed(var2, var4)) {
                        var0.setCanceled(true);
                        var0.setCancellationResult(InteractionResult.FAIL);
                        if (var11) {
                           var2.displayClientMessage(
                              Component.literal(
                                 var4.length > 3
                                    ? "§c[Завод] Это заказ игрока " + var4[3] + ": открыть может только он"
                                    : "§c[Завод] Это сундук чужой фракции."
                              ),
                              true
                           );
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean chestAllowed(ServerPlayer var0, String[] var1) {
      return var0.getUUID().toString().equals(var1[1])
         || var0.hasPermissions(2) && (var1.length < 4 || var0.isCreative())
         || var1.length < 4 && FLPVTeams.teamOf(var0).name().equals(var1[0]);
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onChestBreak(BreakEvent var0) {
      if (var0.getLevel() instanceof ServerLevel var1 && var0.getPlayer() instanceof ServerPlayer var2) {
         if (!CHEST_OWNERS.isEmpty() || !ORDERS.isEmpty()) {
            BlockPos var10 = var0.getPos();
            String[] var4 = CHEST_OWNERS.get(chestKey(var1, var10));
            boolean var5;
            synchronized (FLPVFactoryManager.class) {
               var5 = isChestOfOrder(var1, var10);
            }

            if (var4 != null || var5) {
               if (!var2.hasPermissions(2) || !var2.isCreative()) {
                  if (var5 || !chestAllowed(var2, var4)) {
                     var0.setCanceled(true);
                     var2.displayClientMessage(Component.literal("§c[Завод] Этот сундук защищён."), true);
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onChestExplosion(Detonate var0) {
      if (var0.getLevel() instanceof ServerLevel var1) {
         if (!CHEST_OWNERS.isEmpty() || !ORDERS.isEmpty()) {
            synchronized (FLPVFactoryManager.class) {
               var0.getAffectedBlocks().removeIf(var1x -> CHEST_OWNERS.containsKey(chestKey(var1, var1x)) || isChestOfOrder(var1, var1x));
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      dirty = true;
   }

   public static synchronized int pendingCount() {
      ensureLoaded();
      return ORDERS.size();
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;

         try {
            Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv");
            Files.createDirectories(var0);
            file = var0.resolve("factory_orders.json");
            if (Files.exists(file)) {
               try (BufferedReader var1 = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                  List<FLPVFactoryManager.Order> var2 = GSON.fromJson(var1, (new TypeToken<List<FLPVFactoryManager.Order>>() {}).getType());
                  if (var2 != null) {
                     for (FLPVFactoryManager.Order var4 : var2) {
                        if (var4 != null && var4.id != null && var4.owner != null && var4.team != null && var4.dim != null && var4.kind != null) {
                           ORDERS.add(var4);
                        }
                     }
                  }
               }
            }
         } catch (Exception var10) {
            FLPV.LOGGER.error("Failed to load factory orders", var10);
         }

         try {
            goodsFile = FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("factory_goods.json");
            if (Files.exists(goodsFile)) {
               List<FLPVFactoryManager.Goods> var11;
               try (BufferedReader var12 = Files.newBufferedReader(goodsFile, StandardCharsets.UTF_8)) {
                  var11 = GSON.fromJson(var12, (new TypeToken<List<FLPVFactoryManager.Goods>>() {}).getType());
               }

               long var13 = System.currentTimeMillis() + 300000L;
               if (var11 != null) {
                  for (FLPVFactoryManager.Goods var15 : var11) {
                     if (var15 != null && var15.dim != null && var15.owner != null && var15.team != null && var15.title != null) {
                        if (var15.ownerName == null) {
                           var15.ownerName = "";
                        }

                        var15.until = Math.max(var15.until, var13);
                        GOODS.add(var15);
                        lock(var15);
                        VANISH.add(keyOf(var15));
                     }
                  }
               }
            }
         } catch (Exception var8) {
            FLPV.LOGGER.error("Failed to load the goods of the factory", var8);
         }
      }
   }

   private static void saveGoods() {
      if (goodsFile != null) {
         try {
            FLPVJson.writeText(goodsFile, GSON.toJson(GOODS));
         } catch (Exception var1) {
            FLPV.LOGGER.error("Failed to save the goods of the factory", var1);
         }
      }
   }

   private static void save() {
      if (file != null) {
         try {
            FLPVJson.writeText(file, GSON.toJson(ORDERS));
         } catch (Exception var1) {
            FLPV.LOGGER.error("Failed to save factory orders", var1);
         }
      }
   }

   public static final class Goods {
      public String dim;
      public String owner;
      public String ownerName;
      public String team;
      public String title;
      public int x;
      public int y;
      public int z;
      public long until;
      public boolean warned;
   }

   public static final class Line {
      public String entryId;
      public String name;
      public String itemId = "";
      public String nbt = "";
      public int count = 1;
      public int qty = 1;
      public boolean free;
   }

   public static final class Order {
      public String id;
      public String owner;
      public String ownerName;
      public String team;
      public String kind;
      public long createdMs;
      public long readyAtMs;
      public long totalMs;
      public String dim;
      public double x;
      public double y;
      public double z;
      public float yaw;
      public String title;
      public List<FLPVFactoryManager.Line> lines = new ArrayList<>();
      public String vehRegistry = "";
      public String vehSub = "";
      public int paidDollars;
      public int paidMaterials;
      public int paidBattle;
      public boolean paidFromFaction;
      public String paidFromOrg = "";
      public int retries;
      public double zoneX;
      public double zoneZ;
      public boolean zoneKnown;
      public int blockedTries;
      public String waitNote = "";
      public int chestX;
      public int chestY;
      public int chestZ;
      public boolean chestPlaced;
      public String zoneId = "";
      public int paidFromUnit;
      public boolean trophiesFromFund;
   }

   public record Pool(int kind, FLPVRanks.Subdivision unit, String label, long dollars, int materials) {
   }
}
