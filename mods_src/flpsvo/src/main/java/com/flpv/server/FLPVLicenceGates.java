package com.flpv.server;

import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVBank;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.data.ZoneType;
import com.flpv.economy.FLPVFines;
import com.flpv.economy.FLPVPayDay;
import com.flpv.economy.FLPVPriceBook;
import com.flpv.economy.FLPVTreasury;
import com.flpv.economy.FLPVTreasuryLog;
import com.flpv.economy.FLPVUnitPerks;
import com.flpv.economy.FLPVUnitTreasury;
import com.flpv.exam.FLPVExams;
import com.flpv.explosives.entity.BaseMineEntity;
import com.flpv.faction.FLPVFactionLog;
import com.flpv.gunsmith.FLPVRangeGun;
import com.flpv.hangar.FLPVVehicleClass;
import com.flpv.ivf.IvfBounty;
import com.flpv.ivf.IvfFleet;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.combat.FLPVFriendlyFire;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.tacz.guns.api.event.common.GunReloadEvent;
import com.tacz.guns.api.event.common.GunShootEvent;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import mcinterface1201.BuilderEntityLinkedSeat;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.entities.instances.PartSeat;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVLicenceGates {
   public static final String APP = "lic";
   public static final int S_STATE = 1;
   public static boolean testIgnoreOp;
   public static long testNow;
   public static final String NO_WEAPON = "У вас нет лицензии на табельное оружие — получите у сотрудника ВП";
   public static final String NO_DRIVING = "У вас нет лицензии на вождение — получите у сотрудника ВП";
   public static final String NO_AIR = "У вас нет лицензии на воздушную технику — получите у сотрудника ВП";
   public static final String ONLY_TB = "Тяжёлой техникой управляют только бойцы ТБ (танковый батальон) или купившие «Снятие ограничения» в «Маркете»";
   public static final String ONLY_VS = "Авиацией управляют только военнослужащие ВС (военно-воздушные силы)";
   private static FLPVLicenceGates.Config config;
   private static final Map<UUID, Long> TOLD = new ConcurrentHashMap<>();
   private static final Map<UUID, Integer> SENT = new ConcurrentHashMap<>();
   private static final Map<Class<?>, Method> SEAT_METHODS = new ConcurrentHashMap<>();
   private static final Method NO_METHOD;
   public static final long PERMIT_MS = 600000L;
   public static final long PERMIT_COOLDOWN_MS = 1200000L;
   private static final Map<UUID, Map<FLPVLicenses.License, Long>> PERMITS;
   private static final Map<UUID, Long> PERMIT_GIVEN;

   private FLPVLicenceGates() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("licence_gates.json");
   }

   public static synchronized FLPVLicenceGates.Config config() {
      if (config == null) {
         FLPVLicenceGates.Config var0 = FLPVJson.read(file(), FLPVLicenceGates.Config.class);
         if (var0 == null) {
            var0 = new FLPVLicenceGates.Config();
            FLPVJson.write(file(), var0, true);
         } else if (var0.version < 2) {
            if (var0.dayOneHours == 24) {
               var0.dayOneHours = 12;
            }

            var0.version = 2;
            FLPVJson.write(file(), var0, true);
         }

         config = var0;
      }

      return config;
   }

   public static synchronized void reload() {
      config = null;
      config();
   }

   public static synchronized void setConfigForTests(FLPVLicenceGates.Config var0) {
      config = var0 == null ? new FLPVLicenceGates.Config() : var0;
      TOLD.clear();
   }

   private static boolean bypass(ServerPlayer var0) {
      return var0 == null || var0 instanceof FakePlayer || !testIgnoreOp && var0.hasPermissions(2) || FLPVWipeLaunch.open();
   }

   public static boolean limitRemoved(ServerPlayer var0) {
      FLPVUserDataManager.UserData var1 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      return var1 != null && var1.unitFree || FLPVOrgs.unitFree(var0.getUUID());
   }

   private static boolean hasVehicleLicence(ServerPlayer var0, FLPVLicenses.License var1) {
      if (FLPVLicenses.has(var0.getUUID(), var1)) {
         return true;
      } else {
         return var1 == FLPVLicenses.License.GROUND && hasPermit(var0.getUUID(), var1) ? true : config().donorHasVehicleLicences && limitRemoved(var0);
      }
   }

   public static boolean inTraining(ServerPlayer var0) {
      try {
         return FLPVZones.isPlayerInZoneType(var0, ZoneType.TRAINING);
      } catch (Throwable var2) {
         return false;
      }
   }

   public static String driverRefusal(ServerPlayer var0, FLPVVehicleClass.Kind var1, boolean var2) {
      FLPVLicenceGates.Config var3 = config();
      if (!var3.enabled || bypass(var0)) {
         return null;
      } else if (FLPVPmcFaction.isMember(var0.getUUID())) {
         return null;
      } else {
         FLPVRanks.Subdivision var4 = FLPVUnits.getUnit(var0.getUUID());
         if (var1 == FLPVVehicleClass.Kind.AIR) {
            if (!var3.aircraftOnlyVs || var4 == FLPVRanks.Subdivision.VS || var3.limitRemovalAllowsAircraft && limitRemoved(var0)) {
               return var3.aircraftNeedsLicence && !hasVehicleLicence(var0, FLPVLicenses.License.AIR)
                  ? "У вас нет лицензии на воздушную технику — получите у сотрудника ВП"
                  : null;
            } else {
               return "Авиацией управляют только военнослужащие ВС (военно-воздушные силы)";
            }
         } else if (var1 == FLPVVehicleClass.Kind.HEAVY) {
            if (var3.heavyOnlyTb && var4 != FLPVRanks.Subdivision.TB && !limitRemoved(var0)) {
               return "Тяжёлой техникой управляют только бойцы ТБ (танковый батальон) или купившие «Снятие ограничения» в «Маркете»";
            } else {
               return var3.driverNeedsLicence && !hasVehicleLicence(var0, FLPVLicenses.License.GROUND)
                  ? "У вас нет лицензии на вождение — получите у сотрудника ВП"
                  : null;
            }
         } else if (var4 == FLPVRanks.Subdivision.VS) {
            return null;
         } else {
            return !var3.driverNeedsLicence || hasVehicleLicence(var0, FLPVLicenses.License.GROUND) || var2 && var3.trainingZoneExempt
               ? null
               : "У вас нет лицензии на вождение — получите у сотрудника ВП";
         }
      }
   }

   public static String driverRefusal(ServerPlayer var0, String var1, String var2) {
      return config().enabled && !bypass(var0) ? driverRefusal(var0, FLPVVehicleClass.of(var1, var2), false) : null;
   }

   public static boolean weaponAllowed(ServerPlayer var0) {
      FLPVLicenceGates.Config var1 = config();
      if (var1.enabled && var1.weaponNeedsLicence && !bypass(var0)) {
         if (FLPVExams.examOf(var0.getUUID()) == FLPVExams.Kind.WEAPON) {
            return true;
         } else {
            return !FLPVLicenses.has(var0.getUUID(), FLPVLicenses.License.WEAPON) && !hasPermit(var0.getUUID(), FLPVLicenses.License.WEAPON)
               ? var1.trainingZoneExempt && inTraining(var0)
               : true;
         }
      } else {
         return true;
      }
   }

   public static String unitJoinRefusal(ServerPlayer var0, UUID var1, FLPVRanks.Subdivision var2) {
      FLPVLicenceGates.Config var3 = config();
      if (!var3.enabled || var2 == null || var2 == FLPVRanks.Subdivision.NONE || var1 == null) {
         return null;
      } else if (var0 != null && bypass(var0)) {
         return null;
      } else {
         ArrayList var4 = new ArrayList();
         if (var3.unitJoinNeedsWeapon && !FLPVLicenses.has(var1, FLPVLicenses.License.WEAPON)) {
            var4.add("табельное оружие");
         }

         if (var3.tbJoinNeedsDriving && var2 == FLPVRanks.Subdivision.TB && !FLPVLicenses.has(var1, FLPVLicenses.License.GROUND)) {
            var4.add("вождение");
         }

         return var4.isEmpty()
            ? null
            : "Для вступления в " + var2.getTag() + " нужны лицензии: " + String.join(", ", var4) + ". Их выдаёт сотрудник ВП после экзамена.";
      }
   }

   public static boolean hasPermit(UUID var0, FLPVLicenses.License var1) {
      Map var2 = var0 == null ? null : PERMITS.get(var0);
      Long var3 = var2 == null ? null : (Long)var2.get(var1);
      return var3 != null && now() < var3;
   }

   public static long permitSecondsLeft(UUID var0, FLPVLicenses.License var1) {
      Map var2 = var0 == null ? null : PERMITS.get(var0);
      Long var3 = var2 == null ? null : (Long)var2.get(var1);
      return var3 == null ? 0L : Math.max(0L, (var3 - now() + 999L) / 1000L);
   }

   public static void resetPermitsForTests() {
      PERMITS.clear();
      PERMIT_GIVEN.clear();
   }

   public static String givePermit(ServerPlayer var0, ServerPlayer var1, boolean var2, boolean var3) {
      if (var0 != null && var1 != null && (var2 || var3)) {
         if (!FLPVFines.isMilitaryPolice(var0)) {
            return "Временный допуск выдаёт только военная полиция (ВП).";
         } else if (var0 == var1 && !var0.hasPermissions(2)) {
            return "Себе допуск выдать нельзя.";
         } else if (!var1.isSpectator() && var1.isAlive()) {
            FLPVTeam var4 = FLPVTeams.teamOf(var0);
            if (var0.hasPermissions(2) || var4.isPlayable() && FLPVFriendlyFire.sameFaction(var0, var1)) {
               UUID var5 = var1.getUUID();
               boolean var6 = var2 && !FLPVLicenses.has(var5, FLPVLicenses.License.WEAPON);
               boolean var7 = var3 && !FLPVLicenses.has(var5, FLPVLicenses.License.GROUND) && (!config().donorHasVehicleLicences || !limitRemoved(var1));
               if (!var6 && !var7) {
                  return "У игрока уже есть " + (var2 && var3 ? "эти лицензии" : "эта лицензия") + " — допуск не нужен.";
               } else {
                  long var8 = now();
                  Long var10 = PERMIT_GIVEN.get(var5);
                  if (var10 != null && var8 - var10 < 1200000L) {
                     long var15 = (1200000L - (var8 - var10) + 59999L) / 60000L;
                     return "Этому игроку допуск уже выдавали: следующий через " + var15 + " мин.";
                  } else {
                     PERMIT_GIVEN.put(var5, var8);
                     Map var11 = PERMITS.computeIfAbsent(var5, var0x -> new ConcurrentHashMap<>());
                     ArrayList var12 = new ArrayList();
                     if (var6) {
                        var11.put(FLPVLicenses.License.WEAPON, var8 + 600000L);
                        var12.add("стрельба");
                     }

                     if (var7) {
                        var11.put(FLPVLicenses.License.GROUND, var8 + 600000L);
                        var12.add("вождение");
                     }

                     String var13 = String.join(" и ", var12);
                     String var14 = var0.getGameProfile().getName();
                     if (var4.isPlayable()) {
                        FLPVFactionLog.record(var4, FLPVFactionLog.Kind.OTHER, var14, var1.getGameProfile().getName(), "временный допуск: " + var13);
                     }

                     FLPVActionLog.log(var14, var1.getGameProfile().getName(), "выдал временный допуск", var13 + ", 10 мин");
                     var1.sendSystemMessage(Component.literal("§7[ВП] §aВам выдан временный допуск (" + var13 + ") на §f10 мин§a — выдал §b" + var14 + "§a."));
                     syncState(var1, false);
                     return null;
                  }
               }
            } else {
               return "Допуск можно выдать бойцу своей стороны.";
            }
         } else {
            return "Цель недоступна.";
         }
      } else {
         return "Укажите допуск: weapon (стрельба), drive (вождение) или all.";
      }
   }

   @SubscribeEvent
   public static void onCommands(RegisterCommandsEvent var0) {
      LiteralArgumentBuilder var1 = (LiteralArgumentBuilder)Commands.literal("dopusk")
         .requires(var0x -> var0x.getEntity() instanceof ServerPlayer var1x && FLPVFines.isMilitaryPolice(var1x));
      RequiredArgumentBuilder var2 = Commands.argument("player", EntityArgument.player());

      for (String[] var6 : new String[][]{{"weapon", "1", "0"}, {"drive", "0", "1"}, {"all", "1", "1"}}) {
         boolean var7 = "1".equals(var6[1]);
         boolean var8 = "1".equals(var6[2]);
         var2.then(
            Commands.literal(var6[0])
               .executes(
                  var2x -> {
                     ServerPlayer var3 = ((CommandSourceStack)var2x.getSource()).getPlayerOrException();
                     ServerPlayer var4 = EntityArgument.getPlayer(var2x, "player");
                     String var5 = givePermit(var3, var4, var7, var8);
                     if (var5 != null) {
                        ((CommandSourceStack)var2x.getSource()).sendFailure(Component.literal(var5));
                        return 0;
                     } else {
                        ((CommandSourceStack)var2x.getSource())
                           .sendSuccess(
                              () -> Component.literal(
                                 "§aВременный допуск на 10 мин выдан: §f" + var4.getGameProfile().getName() + "§7 (следующий ему — через 20 мин)."
                              ),
                              false
                           );
                        return 1;
                     }
                  }
               )
         );
      }

      var0.getDispatcher().register((LiteralArgumentBuilder)var1.then(var2));
   }

   private static void permitTick(ServerPlayer var0) {
      Map<?, Long> var1 = PERMITS.get(var0.getUUID());
      if (var1 != null && !var1.isEmpty()) {
         long var2 = now();
         boolean var4 = var1.values().removeIf(var2x -> var2 >= var2x);
         if (var4) {
            var0.sendSystemMessage(Component.literal("§7[ВП] §cВременный допуск закончился."));
         }

         if (var1.isEmpty()) {
            PERMITS.remove(var0.getUUID());
         }
      }
   }

   private static long now() {
      return testNow > 0L ? testNow : System.currentTimeMillis();
   }

   public static boolean dayOne(long var0) {
      FLPVWipe.Snapshot var2 = FLPVWipe.snapshot();
      return var2.active() && var0 >= var2.startMs() && var0 < var2.startMs() + Math.max(1, config().dayOneHours) * 3600000L && var0 < var2.endMs();
   }

   public static int priceNow() {
      FLPVLicenceGates.Config var0 = config();
      return FLPVPriceBook.scaleInt(Math.max(0, dayOne(now()) ? var0.dayOnePrice : var0.price));
   }

   static String charge(ServerPlayer var0, ServerPlayer var1, FLPVLicenses.License var2, int var3) {
      if (var3 <= 0) {
         return null;
      } else {
         FLPVUserDataManager.UserData var4 = FLPVUserDataManager.getUserData(var1.getUUID(), var1.getGameProfile().getName());
         if (var4 != null && var4.dollars >= var3) {
            FLPVBank.note(var1.getGameProfile().getName(), "Лицензия: " + var2.label);
            var4.dollars -= var3;
            FLPVUserDataManager.saveUserData(var1.getUUID(), var4);
            FLPVUserDataManager.triggerSync(var1);
            FLPVTeam var5 = FLPVTeams.teamOf(var0);
            String var6 = var0.getGameProfile().getName();
            String var7 = "лицензия: " + var1.getGameProfile().getName();
            if (!FLPVFines.inMilitaryPolice(var0)) {
               if (var5.isPlayable()) {
                  FLPVTreasury.addDollars(var5, var3);
                  FLPVTreasuryLog.record(var5, 0, FLPVTreasuryLog.Kind.INCOME, var6, var3, 0, var7);
                  FLPVTreasury.syncTeam(var0.server, var5);
               }

               return null;
            } else {
               int var8 = FLPVFines.percentFor(var0.getUUID());
               long var9 = FLPVFines.shareOf(var3, var8);
               long var11 = var3 - var9;
               if (var9 > 0L) {
                  FLPVPayDay.addFineBonus(var0.getUUID(), var9);
               }

               if (var11 > 0L) {
                  FLPVUnitTreasury.add(var5, FLPVRanks.Subdivision.VP, var11, 0);
                  FLPVTreasuryLog.record(var5, FLPVRanks.Subdivision.VP, FLPVTreasuryLog.Kind.INCOME, var6, var11, 0, var7);
               }

               var0.sendSystemMessage(
                  Component.literal(
                     "§7[Взаимодействие] §fВаша доля §a"
                        + var8
                        + "% §f(§a"
                        + var9
                        + "$§f) придёт с ближайшим PAY DAY, §a"
                        + var11
                        + "$ §fушло в казну военной полиции."
                  )
               );
               return null;
            }
         } else {
            return "У игрока не хватает денег на лицензию: нужно " + var3 + " $.";
         }
      }
   }

   public static FLPVLicenceGates.Seat seatOf(Entity var0, Entity var1, boolean var2) {
      if (var0 == null) {
         return null;
      } else if (var0.getClass().getName().equals("mcinterface1201.BuilderEntityLinkedSeat")) {
         try {
            return ivSeat(var0);
         } catch (Throwable var6) {
            return null;
         }
      } else {
         Entity var3 = IvfFleet.vehicleOf(var0);
         if (var3 == null) {
            return null;
         } else {
            int var4 = ivfSeatIndex(var3, var1);
            boolean var5;
            if (var4 != Integer.MIN_VALUE) {
               var5 = var4 == 0;
            } else if (var2) {
               var5 = var3.getPassengers().isEmpty();
            } else {
               var5 = var3.getControllingPassenger() == var1;
            }

            return new FLPVLicenceGates.Seat(var5, IvfBounty.kindOfModel(IvfFleet.modelId(var3)));
         }
      }
   }

   private static FLPVLicenceGates.Seat ivSeat(Entity var0) {
      BuilderEntityLinkedSeat var1 = (BuilderEntityLinkedSeat)var0;
      if (var1.entity instanceof PartSeat var2) {
         EntityVehicleF_Physics var5 = var2.vehicleOn;
         if (var5 == null) {
            return null;
         } else {
            boolean var4 = var2.placementDefinition != null && var2.placementDefinition.isController;
            return new FLPVLicenceGates.Seat(var4, FLPVUnitPerks.kindOf(var5));
         }
      } else {
         return null;
      }
   }

   private static int ivfSeatIndex(Entity var0, Entity var1) {
      Method var2 = SEAT_METHODS.computeIfAbsent(var0.getClass(), var0x -> {
         try {
            Method var1x = var0x.getMethod("seat", Entity.class);
            return var1x.getReturnType() == int.class ? var1x : NO_METHOD;
         } catch (Throwable var2x) {
            return NO_METHOD;
         }
      });
      if (var2 != NO_METHOD && var2 != null) {
         try {
            return var2.invoke(var0, var1) instanceof Integer var4 && var4 >= 0 ? var4 : Integer.MIN_VALUE;
         } catch (Throwable var5) {
            return Integer.MIN_VALUE;
         }
      } else {
         return Integer.MIN_VALUE;
      }
   }

   private static void tell(ServerPlayer var0, String var1, boolean var2) {
      long var3 = System.currentTimeMillis();
      Long var5 = TOLD.get(var0.getUUID());
      if (var5 == null || var3 - var5 >= 1500L) {
         TOLD.put(var0.getUUID(), var3);
         var0.displayClientMessage(Component.literal("§c" + var1), true);
         if (var2) {
            var0.sendSystemMessage(Component.literal("§c[Лицензия] " + var1 + "."));
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onMount(EntityMountEvent var0) {
      try {
         if (!(var0.isMounting() && !var0.getLevel().isClientSide() && var0.getEntityMounting() instanceof ServerPlayer var1)) {
            return;
         }

         if (!config().enabled || bypass(var1)) {
            return;
         }

         if (FLPVExams.examSeat(var1, var0.getEntityBeingMounted())) {
            return;
         }

         if (FLPVRental.rentSeat(var1, var0.getEntityBeingMounted())) {
            return;
         }

         FLPVLicenceGates.Seat var5 = seatOf(var0.getEntityBeingMounted(), var1, true);
         if (var5 == null || !var5.driver()) {
            return;
         }

         String var3 = driverRefusal(var1, var5.kind(), inTraining(var1));
         if (var3 == null) {
            return;
         }

         var0.setCanceled(true);
         tell(var1, var3, true);
      } catch (Throwable var4) {
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         MinecraftServer var1 = var0.getServer();
         if (var1 != null) {
            boolean var2 = var1.getTickCount() % 20 == 0;

            for (ServerPlayer var4 : var1.getPlayerList().getPlayers()) {
               if (var2 || var4.getVehicle() != null) {
                  try {
                     if (var2) {
                        check(var4);
                     } else {
                        checkDriver(var4);
                     }
                  } catch (Throwable var6) {
                  }
               }
            }
         }
      }
   }

   public static void check(ServerPlayer var0) {
      permitTick(var0);
      syncState(var0, false);
      checkDriver(var0);
   }

   public static void checkDriver(ServerPlayer var0) {
      if (var0.getVehicle() != null && FLPVRental.wheelOfOther(var0, var0.getVehicle(), false)) {
         var0.stopRiding();
         tell(var0, "За рулём арендованной машины только арендатор", false);
      } else if (config().enabled && !bypass(var0)) {
         Entity var1 = var0.getVehicle();
         if (var1 != null) {
            if (!FLPVExams.examSeat(var0, var1)) {
               if (!FLPVRental.rentSeat(var0, var1)) {
                  FLPVLicenceGates.Seat var2 = seatOf(var1, var0, false);
                  if (var2 != null && var2.driver()) {
                     String var3 = driverRefusal(var0, var2.kind(), inTraining(var0));
                     if (var3 != null) {
                        var0.stopRiding();
                        tell(
                           var0,
                           "У вас нет лицензии на вождение — получите у сотрудника ВП".equals(var3) && config().trainingZoneExempt
                              ? "У вас нет лицензии на вождение — получите у сотрудника ВП. Без лицензии водить можно только на полигоне"
                              : var3,
                           true
                        );
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onTrainingHit(LivingAttackEvent var0) {
      try {
         if (!(!var0.getEntity().level().isClientSide && var0.getSource().getEntity() instanceof ServerPlayer var1)) {
            return;
         }

         FLPVLicenceGates.Config var4 = config();
         if (!var4.enabled || !var4.weaponNeedsLicence || !var4.trainingZoneExempt || bypass(var1)) {
            return;
         }

         if (FLPVLicenses.has(var1.getUUID(), FLPVLicenses.License.WEAPON) || hasPermit(var1.getUUID(), FLPVLicenses.License.WEAPON)) {
            return;
         }

         if (var0.getSource().getDirectEntity() == var1) {
            return;
         }

         if (var0.getSource().getDirectEntity() instanceof BaseMineEntity) {
            return;
         }

         if (!FLPVZones.isEntityInZoneType(var0.getEntity(), ZoneType.TRAINING)) {
            var0.setCanceled(true);
         }
      } catch (Throwable var3) {
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onShoot(GunShootEvent var0) {
      if (var0.getLogicalSide().isServer()
         && var0.getShooter() instanceof ServerPlayer var1
         && !FLPVRangeGun.is(var0.getGunItemStack())
         && !weaponAllowed(var1)) {
         var0.setCanceled(true);
         tell(var1, "У вас нет лицензии на табельное оружие — получите у сотрудника ВП", false);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onReload(GunReloadEvent var0) {
      if (var0.getLogicalSide().isServer() && var0.getEntity() instanceof ServerPlayer var1 && !FLPVRangeGun.is(var0.getGunItemStack()) && !weaponAllowed(var1)
         )
       {
         var0.setCanceled(true);
         tell(var1, "У вас нет лицензии на табельное оружие — получите у сотрудника ВП", false);
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         syncState(var1, true);
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      Player var1 = var0.getEntity();
      TOLD.remove(var1.getUUID());
      SENT.remove(var1.getUUID());
   }

   public static void syncState(ServerPlayer var0, boolean var1) {
      if (var0 != null && var0.connection != null) {
         boolean var2 = weaponAllowed(var0);
         int var3 = priceNow();
         int var4 = (var2 ? 1 : 0) | Math.min(var3, 16777216) << 1;
         Integer var5 = SENT.put(var0.getUUID(), var4);
         if (var1 || var5 == null || var5 != var4) {
            FLPVApps.send(var0, "lic", 1, var2x -> {
               var2x.writeBoolean(var2);
               var2x.writeVarInt(var3);
            });
         }
      }
   }

   public static void changed(UUID var0) {
      MinecraftServer var1 = ServerLifecycleHooks.getCurrentServer();
      ServerPlayer var2 = var1 == null ? null : var1.getPlayerList().getPlayer(var0);
      if (var2 != null) {
         syncState(var2, false);
      }
   }

   static {
      Method var0 = null;

      try {
         var0 = Object.class.getMethod("hashCode");
      } catch (Exception var2) {
      }

      NO_METHOD = var0;
      PERMITS = new ConcurrentHashMap<>();
      PERMIT_GIVEN = new ConcurrentHashMap<>();
   }

   public static final class Config {
      public int version = 2;
      public boolean enabled = true;
      public boolean driverNeedsLicence = true;
      public boolean aircraftNeedsLicence = true;
      public boolean heavyOnlyTb = true;
      public boolean aircraftOnlyVs = true;
      public boolean limitRemovalAllowsAircraft = true;
      public boolean donorHasVehicleLicences = true;
      public boolean weaponNeedsLicence = true;
      public boolean trainingZoneExempt = true;
      public boolean unitJoinNeedsWeapon = true;
      public boolean tbJoinNeedsDriving = true;
      public int dayOnePrice = 50;
      public int price = 250;
      public int dayOneHours = 12;
   }

   public record Seat(boolean driver, FLPVVehicleClass.Kind kind) {
   }
}
