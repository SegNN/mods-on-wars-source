package com.flpv.economy;

import com.flpv.apps.FLPVBank;
import com.flpv.apps.FLPVJson;
import com.flpv.compat.FLPVVehicleResupplyCompat;
import com.flpv.contracts.FLPVJobUnits;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.hangar.FLPVHangarStore;
import com.flpv.hangar.FLPVVehicleClass;
import com.flpv.industry.FLPVIndustry;
import com.flpv.ivf.IvfFleet;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVPromotion;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.FLPVWipeLaunch;
import com.flpv.supplier.FLPVSupplierCatalog;
import com.flpv.vehicledmg.VehicleProfiles;
import com.flpv.vehicledmg.VehicleState;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.resource.index.CommonGunIndex;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import mcinterface1201.InterfaceInterface;
import mcinterface1201.WrapperEntity;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.mcinterface.IWrapperEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVUnitPerks {
   public static final double RB_FOG_FACTOR = 1.3;
   public static final int KIND_VEHICLE = 0;
   public static final int KIND_INDUSTRY = 1;
   public static final int KIND_SQUARE = 2;
   public static final int KIND_DRONE = 3;
   private static final Pattern GUN_ID = Pattern.compile("GunId\\s*:\\s*\"([^\"]+)\"");
   private static final Pattern ATTACHMENT_ID = Pattern.compile("AttachmentId\\s*:\\s*\"([^\"]+)\"");
   private static final String[] DRONE_WORDS = new String[]{"drone", "shahed", "fpv", "geran", "lancet", "kamikaze", "uav", "flamingo", "дрон"};
   private static FLPVUnitPerks.Config config;
   private static final Map<String, FLPVUnitPerks.Gate> GATES = new ConcurrentHashMap<>();
   private static final Map<UUID, Double> BATTLE_CARRY = new ConcurrentHashMap<>();
   private static final Map<String, Long> KILLS = new ConcurrentHashMap<>();
   static final Map<UUID, long[]> HITS = new ConcurrentHashMap<>();
   private static final Map<UUID, Integer> SQUARE_FIGHTERS = new ConcurrentHashMap<>();
   public static boolean testIgnoreOp;
   public static final long PERSONAL_BOUNTY_COOLDOWN_MS = 7200000L;
   private static final Map<String, Long> PERSONAL_BOUNTY = new ConcurrentHashMap<>();
   private static final Set<String> DRONE_CLASSES = Set.of(
      "ShahedDroneEntity", "Shahed238DroneEntity", "FpvDroneEntity", "Geran5Entity", "Fp5FlamingoEntity", "Rpg26RocketEntity"
   );

   private FLPVUnitPerks() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("unit_perks.json");
   }

   public static synchronized FLPVUnitPerks.Config config() {
      if (config == null) {
         FLPVUnitPerks.Config var0 = FLPVJson.read(file(), FLPVUnitPerks.Config.class);
         if (var0 == null) {
            var0 = new FLPVUnitPerks.Config();
            FLPVJson.write(file(), var0, true);
         }

         fill(var0);
         config = var0;
      }

      return config;
   }

   private static void fill(FLPVUnitPerks.Config var0) {
      FLPVUnitPerks.Config var1 = new FLPVUnitPerks.Config();
      if (var0.droneUnits == null) {
         var0.droneUnits = var1.droneUnits;
      }

      if (var0.sniperSupplierUnits == null) {
         var0.sniperSupplierUnits = var1.sniperSupplierUnits;
      }

      if (var0.suppressorSupplierUnits == null) {
         var0.suppressorSupplierUnits = var1.suppressorSupplierUnits;
      }

      if (var0.scopeSupplierUnits == null) {
         var0.scopeSupplierUnits = var1.scopeSupplierUnits;
      }

      if (var0.sniperFactoryDeniedUnits == null) {
         var0.sniperFactoryDeniedUnits = var1.sniperFactoryDeniedUnits;
      }

      if (var0.warehouseTakeUnits == null) {
         var0.warehouseTakeUnits = var1.warehouseTakeUnits;
      }

      if (var0.sniperWords == null) {
         var0.sniperWords = var1.sniperWords;
      }

      if (var0.suppressorWords == null) {
         var0.suppressorWords = var1.suppressorWords;
      }

      if (var0.scopeWords == null) {
         var0.scopeWords = var1.scopeWords;
      }
   }

   public static synchronized void setConfigForTests(FLPVUnitPerks.Config var0) {
      config = var0 == null ? new FLPVUnitPerks.Config() : var0;
      fill(config);
      resetForTests();
   }

   public static void resetForTests() {
      GATES.clear();
      BATTLE_CARRY.clear();
      KILLS.clear();
      HITS.clear();
      SQUARE_FIGHTERS.clear();
      FLPVShadedWar.resetForTests();
   }

   public static FLPVRanks.Subdivision unitOf(UUID var0) {
      return var0 == null ? FLPVRanks.Subdivision.NONE : FLPVUnits.getUnit(var0);
   }

   public static boolean isUnit(UUID var0, FLPVRanks.Subdivision var1) {
      return unitOf(var0) == var1;
   }

   private static boolean listed(List<String> var0, FLPVRanks.Subdivision var1) {
      if (var0 != null && var1 != null && var1 != FLPVRanks.Subdivision.NONE) {
         for (String var3 : var0) {
            if (var3 != null && (var3.trim().equalsIgnoreCase(var1.name()) || var3.trim().equalsIgnoreCase(var1.getTag()))) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static String droneUseRefusal(ServerPlayer var0, boolean var1) {
      if (var0 != null && config().enabled && !bypass(var0) && !pmcAbilities(var0)) {
         FLPVRanks.Subdivision var2 = unitOf(var0.getUUID());
         boolean var3 = var1
            ? var2 == FLPVRanks.Subdivision.RB || var2 == FLPVRanks.Subdivision.SB
            : var2 == FLPVRanks.Subdivision.RB
               || var2 == FLPVRanks.Subdivision.SB
               || var2 == FLPVRanks.Subdivision.VP
               || var2 == FLPVRanks.Subdivision.TB
               || var2 == FLPVRanks.Subdivision.VS;
         if (var3) {
            return null;
         } else {
            return var1 ? "Mavic доступен только РБ и ШБ." : "FPV-дроны доступны только ШБ, РБ, ВП, ТБ и ВС.";
         }
      } else {
         return null;
      }
   }

   private static boolean bypass(ServerPlayer var0) {
      return var0 != null && (!testIgnoreOp && var0.hasPermissions(2) || FLPVOrgs.ssoRights(var0.getUUID()) || FLPVWipeLaunch.open());
   }

   private static boolean pmcAbilities(ServerPlayer var0) {
      return var0 != null && FLPVOrgs.isMemberOf(var0.getUUID(), "pmc");
   }

   public static void payNow(ServerPlayer var0, int var1, String var2) {
      payNow(var0, var1, var2, "§6[Подразделение]");
   }

   public static void payNow(ServerPlayer var0, int var1, String var2, String var3) {
      payNowExact(var0, FLPVJobIncome.money(var1), var2, var3);
   }

   public static void payNowExact(ServerPlayer var0, int var1, String var2, String var3) {
      if (var0 != null && var1 > 0) {
         FLPVUserDataManager.UserData var4 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
         if (var4 != null) {
            var4.dollars = (int)Math.min(2147483647L, (long)var4.dollars + var1);
            FLPVUserDataManager.saveUserData(var0.getUUID(), var4);
            FLPVPromotion.addEarnings(var0.getUUID(), var1);
            FLPVUserDataManager.triggerSync(var0);
            var0.displayClientMessage(Component.literal(var3 + " §a+" + var1 + " $ §7(" + var2 + ")"), true);

            try {
               FLPVBank.note(var0.getGameProfile().getName(), (var3.contains("Подразделение") ? "Бонус подразделения: " : "") + var2);
            } catch (Throwable var6) {
            }
         }
      }
   }

   private static String subOf(EntityVehicleF_Physics var0) {
      try {
         return var0.subDefinition != null && var0.subDefinition.subName != null ? var0.subDefinition.subName : "";
      } catch (Throwable var2) {
         return "";
      }
   }

   public static FLPVVehicleClass.Kind kindOf(EntityVehicleF_Physics var0) {
      return var0 != null && var0.definition != null ? FLPVVehicleClass.of(VehicleProfiles.modelId(var0), subOf(var0)) : FLPVVehicleClass.Kind.LIGHT;
   }

   public static EntityVehicleF_Physics ridden(ServerPlayer var0) {
      try {
         return FLPVVehicleResupplyCompat.getPlayerVehicle(var0);
      } catch (Throwable var2) {
         return null;
      }
   }

   public static boolean inAircraft(ServerPlayer var0) {
      EntityVehicleF_Physics var1 = ridden(var0);
      return var1 != null && kindOf(var1) == FLPVVehicleClass.Kind.AIR;
   }

   public static void onPlayerKill(ServerPlayer var0, ServerPlayer var1) {
      FLPVUnitPerks.Config var2 = config();
      if (var2.enabled && var2.vsKillPlayer > 0 && var0 != null && var1 != null && var0 != var1) {
         if (isUnit(var0.getUUID(), FLPVRanks.Subdivision.VS) && inAircraft(var0)) {
            String var3 = var0.getUUID() + ">" + var1.getUUID();
            long var4 = System.currentTimeMillis();
            Long var6 = KILLS.get(var3);
            if (var6 == null || var4 - var6 >= var2.killRepeatMs) {
               KILLS.put(var3, var4);
               payNow(var0, var2.vsKillPlayer, "убийство с воздуха");
            }
         }
      }
   }

   public static List<ServerPlayer> crewOf(EntityVehicleF_Physics var0) {
      ArrayList<ServerPlayer> var1 = new ArrayList<>();
      if (var0 == null) {
         return var1;
      } else {
         ArrayList<IWrapperEntity> var2 = new ArrayList<>();

         try {
            if (var0.rider != null) {
               var2.add(var0.rider);
            }

            for (APart var4 : new ArrayList<>(var0.allParts)) {
               if (var4 != null && var4.rider != null) {
                  var2.add(var4.rider);
               }
            }
         } catch (Throwable var9) {
         }

         for (IWrapperEntity var11 : var2) {
            try {
               if (var11 instanceof WrapperEntity var5 && InterfaceInterface.toExternal(var5) instanceof ServerPlayer var6 && !var1.contains(var6)) {
                  var1.add(var6);
               }
            } catch (Throwable var8) {
            }
         }

         return var1;
      }
   }

   public static List<ServerPlayer> crewAround(ServerPlayer var0) {
      EntityVehicleF_Physics var1 = ridden(var0);
      if (var1 != null) {
         return crewOf(var1);
      } else {
         try {
            return IvfFleet.crewOf(IvfFleet.ridden(var0));
         } catch (Throwable var3) {
            return new ArrayList<>();
         }
      }
   }

   static boolean personalBountyCooling(UUID var0) {
      String var1 = FLPVHangarStore.ownerOfEntity(var0.toString());
      if (var1 == null) {
         return false;
      } else {
         long var2 = System.currentTimeMillis();
         Long var4 = PERSONAL_BOUNTY.get(var1);
         if (var4 != null && var2 - var4 < 7200000L) {
            return true;
         } else {
            PERSONAL_BOUNTY.put(var1, var2);
            return false;
         }
      }
   }

   public static void resetPersonalBountyForTests() {
      PERSONAL_BOUNTY.clear();
   }

   public static void onVehicleDestroyed(ServerPlayer var0, EntityVehicleF_Physics var1) {
      if (var1 != null) {
         try {
            Entity var2 = VehicleState.of(var1).builder();
            if (var2 != null && personalBountyCooling(var2.getUUID())) {
               return;
            }
         } catch (Throwable var3) {
         }

         onVehicleDestroyed(var0, FLPVServerEvents.VEHICLE_TEAMS.get(var1.uniqueUUID), kindOf(var1), var1.uniqueUUID);
      }
   }

   public static void onVehicleDestroyed(ServerPlayer var0, FLPVTeam var1, FLPVVehicleClass.Kind var2) {
      onVehicleDestroyed(var0, var1, var2, null);
   }

   public static void onVehicleDestroyed(ServerPlayer var0, FLPVTeam var1, FLPVVehicleClass.Kind var2, UUID var3) {
      FLPVUnitPerks.Config var4 = config();
      if (var4.enabled && var0 != null && var2 != null) {
         FLPVTeam var5 = FLPVTeams.teamOf(var0);
         if (var5.isPlayable() && var1 != null && var1.isPlayable() && var1 != var5) {
            if (var3 == null || !personalBountyCooling(var3)) {
               FLPVShadedWar.onVehicleDestroyed(var0, var3);
               double var6 = FLPVBattleCoins.config().vehicleKillCoins;
               if (var6 > 0.0) {
                  FLPVBattleCoins.add(var0, var6, "уничтожение техники");
               }

               FLPVTrophies.onVehicle(var0, var2);
               FLPVJobUnits.done(var0, FLPVJobUnits.Job.VEHICLE, 1);
               FLPVRanks.Subdivision var8 = unitOf(var0.getUUID());
               if (var8 == FLPVRanks.Subdivision.VS && var4.vsKillVehicle > 0 && inAircraft(var0)) {
                  payNow(var0, var4.vsKillVehicle, "техника противника с воздуха");
               }

               if (var8 == FLPVRanks.Subdivision.TB) {
                  int var9 = FLPVJobIncome.money(var2 == FLPVVehicleClass.Kind.LIGHT ? var4.tbVehicleLight : var4.tbVehicleHeavy);
                  if (var9 <= 0) {
                     return;
                  }

                  ArrayList var10 = new ArrayList();

                  for (ServerPlayer var12 : crewAround(var0)) {
                     if (FLPVTeams.teamOf(var12) == var5 && isUnit(var12.getUUID(), FLPVRanks.Subdivision.TB)) {
                        var10.add(var12);
                     }
                  }

                  var10.remove(var0);
                  var10.add(0, var0);
                  int var15 = var9 / var10.size();
                  int var16 = var9 - var15 * var10.size();

                  for (int var13 = 0; var13 < var10.size(); var13++) {
                     int var14 = var15 + (var13 == 0 ? var16 : 0);
                     if (var14 > 0) {
                        FLPVPayDay.addUnitBonus(((ServerPlayer)var10.get(var13)).getUUID(), 0, var14);
                        ((ServerPlayer)var10.get(var13))
                           .displayClientMessage(
                              Component.literal("§6[Танковый батальон] §a+" + var14 + " $ к PAY DAY §7(техника противника, экипаж: " + var10.size() + ")"),
                              true
                           );
                     }
                  }
               }
            }
         }
      }
   }

   public static int onIndustryHit(ServerPlayer var0, FLPVTeam var1, boolean var2, int var3) {
      FLPVUnitPerks.Config var4 = config();
      if (var4.enabled && var4.industryHit > 0 && var0 != null && var2 && var3 > 0) {
         FLPVRanks.Subdivision var5 = unitOf(var0.getUUID());
         if (var5 != FLPVRanks.Subdivision.TB && var5 != FLPVRanks.Subdivision.RB) {
            return 0;
         } else {
            FLPVTeam var6 = FLPVTeams.teamOf(var0);
            if (var6.isPlayable() && var1 != null && var1.isPlayable() && var1 != var6) {
               long var7 = System.currentTimeMillis();
               long[] var9 = HITS.computeIfAbsent(var0.getUUID(), var2x -> new long[]{var7, 0L, 0L});
               synchronized (var9) {
                  if (var7 - var9[0] > 3600000L) {
                     var9[0] = var7;
                     var9[1] = 0L;
                  }

                  if (var7 - var9[2] < var4.industryHitGapMs) {
                     return 0;
                  }

                  if (var9[1] + var4.industryHit > var4.industryHitHourlyCap) {
                     return 0;
                  }

                  var9[1] += var4.industryHit;
                  var9[2] = var7;
               }

               int var10 = FLPVJobIncome.money(var4.industryHit);
               FLPVPayDay.addUnitBonus(var0.getUUID(), 1, var10);
               var0.displayClientMessage(Component.literal("§6[Промзона] §a+" + var10 + " $ к PAY DAY §7(попадание по промзоне врага)"), true);
               return var4.industryHit;
            } else {
               return 0;
            }
         }
      } else {
         return 0;
      }
   }

   @SubscribeEvent
   public static void onEntityLeave(EntityLeaveLevelEvent var0) {
      Entity var1 = var0.getEntity();
      if (var0.getLevel() instanceof ServerLevel var2 && var1 != null && var1.isRemoved()) {
         RemovalReason var9 = var1.getRemovalReason();
         if (var9 == RemovalReason.DISCARDED || var9 == RemovalReason.KILLED) {
            if (DRONE_CLASSES.contains(var1.getClass().getSimpleName())) {
               try {
                  if (FLPVShadedWar.isRpgRocket(var1)) {
                     UUID var10 = FLPVShadedWar.rocketOperator(var1);
                     if (var10 != null) {
                        onDroneGone(var2, var1.position(), var10);
                     }

                     return;
                  }

                  if (var1.getClass().getMethod("getOwnerUUID").invoke(var1) instanceof Optional var5 && var5.isPresent() && var5.get() instanceof UUID var6) {
                     onDroneGone(var2, var1.position(), var6);
                  }
               } catch (RuntimeException | ReflectiveOperationException var8) {
               }
            }
         }
      }
   }

   public static void onDroneGone(ServerLevel var0, Vec3 var1, UUID var2) {
      if (var0 != null && var1 != null && var2 != null && var0.getServer() != null) {
         ServerPlayer var3 = var0.getServer().getPlayerList().getPlayer(var2);
         if (var3 != null) {
            FLPVIndustry.creditHitAt(var0, var1, var3);
         }
      }
   }

   public static int scaleBattle(ServerPlayer var0, int var1) {
      return scaleBattle(var0, (double)var1);
   }

   public static int scaleBattle(ServerPlayer var0, double var1) {
      if (!(var1 <= 0.0) && var0 != null) {
         FLPVUnitPerks.Config var3 = config();
         double var4 = Math.max(0.0, FLPVBattleCoins.config().payoutFactor);
         if (var3.enabled && var3.sbBattleMultiplier > 1.0 && isUnit(var0.getUUID(), FLPVRanks.Subdivision.SB)) {
            var4 *= var3.sbBattleMultiplier;
         }

         if (var4 == 1.0 && var1 == Math.rint(var1)) {
            return (int)var1;
         } else {
            double var6 = var1 * var4 + BATTLE_CARRY.getOrDefault(var0.getUUID(), 0.0);
            long var8 = Math.round(var6);
            BATTLE_CARRY.put(var0.getUUID(), var6 - var8);
            return (int)Math.max(0L, var8);
         }
      } else {
         return (int)Math.max(0L, Math.round(var1));
      }
   }

   public static void noteSquareFighter(UUID var0) {
      if (var0 != null && isUnit(var0, FLPVRanks.Subdivision.SB)) {
         SQUARE_FIGHTERS.merge(var0, 1, Integer::sum);
      }
   }

   public static void clearSquareFighters() {
      SQUARE_FIGHTERS.clear();
   }

   public static int squareSeconds(UUID var0) {
      return SQUARE_FIGHTERS.getOrDefault(var0, 0);
   }

   public static void onSquareCaptured(Collection<UUID> var0, FLPVTeam var1, MinecraftServer var2) {
      FLPVUnitPerks.Config var3 = config();
      if (var3.enabled && var3.sbSquareBonus > 0 && var1 != null && var1.isPlayable() && var0 != null) {
         for (UUID var5 : var0) {
            if (isUnit(var5, FLPVRanks.Subdivision.SB) && FLPVTeams.teamOf(var5) == var1) {
               FLPVPayDay.setUnitBonus(var5, 2, FLPVJobIncome.money(var3.sbSquareBonus));
               ServerPlayer var6 = var2 == null ? null : var2.getPlayerList().getPlayer(var5);
               if (var6 != null) {
                  var6.sendSystemMessage(
                     Component.literal(
                        "§6[Штурмовой батальон] §aКвадрат взят: §f+"
                           + FLPVJobIncome.money(var3.sbSquareBonus)
                           + " $ к ближайшему PAY DAY §7(один раз за выплату)"
                     )
                  );
               }
            }
         }
      }

      SQUARE_FIGHTERS.clear();
   }

   public static void onSquareCaptured(FLPVTeam var0, MinecraftServer var1) {
      int var2 = Math.max(1, config().sbSquareMinSeconds);
      ArrayList var3 = new ArrayList();

      for (Entry var5 : SQUARE_FIGHTERS.entrySet()) {
         if ((Integer)var5.getValue() >= var2) {
            var3.add((UUID)var5.getKey());
         }
      }

      onSquareCaptured(var3, var0, var1);
   }

   public static double hackEasier(ServerPlayer var0) {
      FLPVUnitPerks.Config var1 = config();
      return var1.enabled && var0 != null && var1.rbHackEasier > 1.0 && isUnit(var0.getUUID(), FLPVRanks.Subdivision.RB) ? var1.rbHackEasier : 1.0;
   }

   public static int exploreRadius(int var0, FLPVRanks.Subdivision var1) {
      int var2 = Math.max(4, Math.min(16, var0)) * 16;
      return var1 == FLPVRanks.Subdivision.RB ? (int)Math.round(var2 * 1.3) : var2;
   }

   public static double workMultiplier(ServerPlayer var0) {
      FLPVUnitPerks.Config var1 = config();
      return var1.enabled && var0 != null && var1.lbWorkMultiplier > 1.0 && isUnit(var0.getUUID(), FLPVRanks.Subdivision.LB) ? var1.lbWorkMultiplier : 1.0;
   }

   public static long mineCap(ServerPlayer var0, long var1) {
      FLPVUnitPerks.Config var3 = config();
      return var3.enabled && var0 != null && var3.lbMineCapMultiplier > 1.0 && isUnit(var0.getUUID(), FLPVRanks.Subdivision.LB)
         ? Math.round(var1 * var3.lbMineCapMultiplier)
         : var1;
   }

   public static double repairFaster(ServerPlayer var0) {
      FLPVUnitPerks.Config var1 = config();
      return var1.enabled && var0 != null && var1.lbRepairFaster > 1.0 && isUnit(var0.getUUID(), FLPVRanks.Subdivision.LB) ? var1.lbRepairFaster : 1.0;
   }

   public static double repairCheaper(ServerPlayer var0) {
      FLPVUnitPerks.Config var1 = config();
      return var1.enabled && var0 != null && var1.lbRepairCheaper > 1.0 && isUnit(var0.getUUID(), FLPVRanks.Subdivision.LB) ? var1.lbRepairCheaper : 1.0;
   }

   public static boolean warehouseOpen(ServerPlayer var0) {
      FLPVUnitPerks.Config var1 = config();
      return var1.enabled && var0 != null && listed(var1.warehouseTakeUnits, unitOf(var0.getUUID()));
   }

   private static boolean has(String var0, List<String> var1) {
      if (var0 != null && var1 != null) {
         String var2 = var0.toLowerCase(Locale.ROOT);

         for (String var4 : var1) {
            if (var4 != null && !var4.isBlank() && var2.contains(var4.toLowerCase(Locale.ROOT))) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private static boolean isDrone(String var0) {
      if (var0 != null && !var0.isBlank()) {
         String var1 = var0.toLowerCase(Locale.ROOT);
         String var2 = var1.substring(var1.indexOf(58) + 1);

         for (String[] var6 : FLPVSupplierCatalog.DRONES) {
            if (var6[0].equals(var2)) {
               return true;
            }
         }

         for (String var10 : DRONE_WORDS) {
            if (var1.contains(var10)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static FLPVUnitPerks.Gate gateOf(String var0, String var1) {
      String var2 = (var0 == null ? "" : var0) + "|" + (var1 == null ? "" : var1);
      FLPVUnitPerks.Gate var3 = GATES.get(var2);
      if (var3 != null) {
         return var3;
      } else {
         FLPVUnitPerks.Gate var4 = classify(var0, var1);
         if (var4 != FLPVUnitPerks.Gate.NONE || var1 == null || !var1.contains("GunId") && !var1.contains("AttachmentId")) {
            GATES.put(var2, var4);
         }

         return var4;
      }
   }

   private static FLPVUnitPerks.Gate classify(String var0, String var1) {
      FLPVUnitPerks.Config var2 = config();
      if (isDrone(var0)) {
         return FLPVUnitPerks.Gate.DRONE;
      } else if ("flpv:handcuffs".equals(var0)) {
         return FLPVUnitPerks.Gate.CUFFS;
      } else if (var1 != null && !var1.isBlank()) {
         Matcher var3 = GUN_ID.matcher(var1);
         if (var3.find()) {
            String var9 = var3.group(1);
            String var10 = FLPVArsenal.classOfNbt(var1);
            if (var10 != null) {
               return "sniper".equals(var10) ? FLPVUnitPerks.Gate.SNIPER : FLPVUnitPerks.Gate.NONE;
            } else {
               try {
                  ResourceLocation var6 = ResourceLocation.tryParse(var9);
                  if (var6 != null) {
                     Optional var7 = TimelessAPI.getCommonGunIndex(var6);
                     if (var7.isPresent()) {
                        return "sniper".equalsIgnoreCase(((CommonGunIndex)var7.get()).getType()) ? FLPVUnitPerks.Gate.SNIPER : FLPVUnitPerks.Gate.NONE;
                     }
                  }
               } catch (Throwable var8) {
               }

               return has(var9, var2.sniperWords) ? FLPVUnitPerks.Gate.SNIPER : FLPVUnitPerks.Gate.NONE;
            }
         } else {
            Matcher var4 = ATTACHMENT_ID.matcher(var1);
            if (var4.find()) {
               String var5 = var4.group(1);
               if (has(var5, var2.suppressorWords)) {
                  return FLPVUnitPerks.Gate.SUPPRESSOR;
               }

               if (has(var5, var2.scopeWords)) {
                  return FLPVUnitPerks.Gate.SCOPE;
               }
            }

            return FLPVUnitPerks.Gate.NONE;
         }
      } else {
         return FLPVUnitPerks.Gate.NONE;
      }
   }

   public static String supplierRefusal(ServerPlayer var0, FLPVRanks.Subdivision var1, String var2, String var3) {
      FLPVUnitPerks.Config var4 = config();
      if (var4.enabled && !bypass(var0) && !pmcAbilities(var0)) {
         return switch (gateOf(var2, var3)) {
            case SNIPER -> listed(var4.sniperSupplierUnits, var1) ? null : "снайперские винтовки заказывает только " + tags(var4.sniperSupplierUnits);
            case SUPPRESSOR -> listed(var4.suppressorSupplierUnits, var1) ? null : "глушители заказывает только " + tags(var4.suppressorSupplierUnits);
            case SCOPE -> listed(var4.scopeSupplierUnits, var1) ? null : "лучшие прицелы заказывает только " + tags(var4.scopeSupplierUnits);
            case DRONE -> listed(var4.droneUnits, var1) ? null : "дроны заказывает только " + tags(var4.droneUnits);
            case CUFFS -> !listed(var4.cuffsUnits, var1) && !ssoCuffs(var0) ? "наручники заказывает только " + tags(var4.cuffsUnits) : null;
            default -> null;
         };
      } else {
         return null;
      }
   }

   public static boolean supplierAllows(ServerPlayer var0, FLPVRanks.Subdivision var1, String var2, String var3) {
      return supplierRefusal(var0, var1, var2, var3) == null;
   }

   public static String factoryRefusal(ServerPlayer var0, String var1, String var2) {
      FLPVUnitPerks.Config var3 = config();
      if (var3.enabled && !bypass(var0) && !pmcAbilities(var0)) {
         FLPVRanks.Subdivision var4 = unitOf(var0.getUUID());

         return switch (gateOf(var1, var2)) {
            case SNIPER -> listed(var3.sniperFactoryDeniedUnits, var4) ? "снайперские винтовки недоступны для " + var4.getTag() : null;
            default -> null;
            case DRONE -> listed(var3.droneUnits, var4) ? null : "дроны только для " + tags(var3.droneUnits);
            case CUFFS -> !listed(var3.cuffsUnits, var4) && !ssoCuffs(var0) ? "наручники только для " + tags(var3.cuffsUnits) : null;
         };
      } else {
         return null;
      }
   }

   private static boolean ssoCuffs(ServerPlayer var0) {
      return var0 != null && FLPVOrgs.ssoRights(var0.getUUID());
   }

   private static String tags(List<String> var0) {
      StringBuilder var1 = new StringBuilder();

      for (String var3 : var0) {
         FLPVRanks.Subdivision var4 = FLPVRanks.Subdivision.byName(var3);
         String var5 = var4 == FLPVRanks.Subdivision.NONE ? var3 : var4.getTag();
         if (var1.length() > 0) {
            var1.append(" / ");
         }

         var1.append(var5);
      }

      return var1.toString();
   }

   public static final class Config {
      public int version = 1;
      public boolean enabled = true;
      public int vsKillPlayer = 50;
      public int vsKillVehicle = 100;
      public int tbVehicleLight = 35;
      public int tbVehicleHeavy = 60;
      public int industryHit = 25;
      public int industryHitHourlyCap = 500;
      public int industryHitGapMs = 1500;
      public long killRepeatMs = 120000L;
      public double sbBattleMultiplier = 1.3;
      public int sbSquareBonus = 20;
      public int sbSquareMinSeconds = 60;
      public int vpDroneFpv = 20;
      public int vpDroneShahed = 40;
      public int vpDroneMissile = 60;
      public int vpDroneHourlyCap = 600;
      public int sbFpvKillPerson = 10;
      public int sbFpvKillVehicle = 20;
      public int sbFpvWindowSeconds = 300;
      public double rbHackEasier = 2.0;
      public double lbWorkMultiplier = 1.3;
      public double lbMineCapMultiplier = 1.3;
      public double lbRepairFaster = 1.3;
      public double lbRepairCheaper = 1.3;
      public List<String> droneUnits = new ArrayList<>(List.of("VS", "RB"));
      public List<String> sniperSupplierUnits = new ArrayList<>(List.of("RB"));
      public List<String> suppressorSupplierUnits = new ArrayList<>(List.of("RB"));
      public List<String> scopeSupplierUnits = new ArrayList<>(List.of("RB"));
      public List<String> sniperFactoryDeniedUnits = new ArrayList<>(List.of("SB"));
      public List<String> warehouseTakeUnits = new ArrayList<>(List.of("LB"));
      public List<String> cuffsUnits = new ArrayList<>(List.of("VP"));
      public List<String> sniperWords = new ArrayList<>(
         List.of("sniper", "awm", "awp", "m700", "m24", "svd", "dragunov", "mosin", "kar98", "m82", "m107", "barrett", "m40", "l96")
      );
      public List<String> suppressorWords = new ArrayList<>(List.of("silencer", "suppressor"));
      public List<String> scopeWords = new ArrayList<>(List.of("scope_", "thermal", "nightvision", "night_vision"));
   }

   public static enum Gate {
      NONE,
      SNIPER,
      SUPPRESSOR,
      SCOPE,
      DRONE,
      CUFFS;
   }
}
