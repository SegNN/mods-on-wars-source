package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.contracts.FLPVDailyClock;
import com.flpv.hangar.FLPVVehicleClass;
import com.flpv.kpz.FLPVExecution;
import com.flpv.server.FLPVPromotion;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.FLPVWipe;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVBattleCoins {
   public static final String APP = "bat";
   public static final int C_STATE = 1;
   public static final int S_STATE = 1;
   private static FLPVBattleCoins.Config config;
   public static volatile Boolean factoryChargesForTests;
   public static boolean testPayAsOp;
   private static final long KILL_REPEAT_MS = 120000L;
   private static final Map<String, Long> KILLS = new ConcurrentHashMap<>();
   public static final int FIRST_KILLS_DOUBLE = 3;
   private static final Map<UUID, Set<UUID>> DAY_VICTIMS = new HashMap<>();
   private static final Map<UUID, String> DAY_OF = new HashMap<>();

   private FLPVBattleCoins() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("battle.json");
   }

   public static synchronized FLPVBattleCoins.Config config() {
      if (config == null) {
         FLPVBattleCoins.Config var0 = FLPVJson.read(file(), FLPVBattleCoins.Config.class);
         if (var0 == null) {
            var0 = new FLPVBattleCoins.Config();
            var0.version = 6;
            var0.captureCoins = 0;
            var0.holdCoins = 0;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.version < 2) {
            var0.killCoins = 2.0;
            var0.captureCoins = 5;
            var0.version = 2;
         }

         if (var0.version < 3) {
            FLPVBattleCoins.Config var1 = new FLPVBattleCoins.Config();
            var0.vehicleLight = var1.vehicleLight;
            var0.vehicleHeavy = var1.vehicleHeavy;
            var0.vehicleAir = var1.vehicleAir;
            var0.weaponCoins = var1.weaponCoins;
            var0.ammoPackCoins = var1.ammoPackCoins;
            var0.armorCoins = var1.armorCoins;
            var0.supplierPaysBattle = false;
            var0.drone = var1.drone;
            var0.antiTank = var1.antiTank;
            var0.version = 3;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.version < 4) {
            var0.version = 4;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.version < 5) {
            var0.killCoins = 0.5;
            var0.payoutFactor = 1.0;
            var0.resetAllPending = true;
            var0.version = 5;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.version < 6) {
            var0.killCoins = 0.2;
            var0.vehicleKillCoins = 1.0;
            var0.sectorCoins = 0.03;
            var0.captureCoins = 0;
            var0.holdCoins = 0;
            var0.version = 6;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.version < 7) {
            var0.enabled = false;
            var0.resetAllPending = false;
            var0.version = 7;
            FLPVJson.write(file(), var0, true);
         }

         config = var0;
      }

      return config;
   }

   public static synchronized void resetForTests() {
      factoryChargesForTests = Boolean.TRUE;
      config = new FLPVBattleCoins.Config();
      config.version = 5;
      config.payoutFactor = 1.0;
   }

   public static boolean exempt(ServerPlayer var0) {
      return !config().enabled || !testPayAsOp && var0.hasPermissions(2);
   }

   private static FLPVUserDataManager.UserData data(ServerPlayer var0) {
      return FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
   }

   public static int balance(ServerPlayer var0) {
      FLPVUserDataManager.UserData var1 = data(var0);
      return var1 == null ? 0 : Math.max(0, var1.battleCoins);
   }

   public static void add(ServerPlayer var0, int var1, String var2) {
      add(var0, (double)var1, var2);
   }

   public static void add(ServerPlayer var0, double var1, String var3) {
      if (var0 != null && var1 != 0.0) {
         if (!config().enabled) {
            int var6 = var1 > 0.0 ? FLPVUnitPerks.scaleBattle(var0, var1) : 0;
            if (var6 > 0) {
               FLPVPromotion.addWarTokens(var0, var6);
            }
         } else {
            FLPVUserDataManager.UserData var4 = data(var0);
            if (var4 != null) {
               int var5 = var1 > 0.0 ? FLPVUnitPerks.scaleBattle(var0, var1) : (int)Math.round(var1);
               if (var5 != 0) {
                  var4.battleCoins = (int)Math.max(0L, Math.min(1000000L, (long)var4.battleCoins + var5));
                  FLPVUserDataManager.saveUserData(var0.getUUID(), var4);
                  send(var0);
                  if (var5 > 0) {
                     FLPVPromotion.addWarTokens(var0, var5);
                  }

                  if (var5 > 0) {
                     var0.displayClientMessage(
                        Component.literal("§6[Бой] §e+" + var5 + " боевых очк." + (var3 != null && !var3.isEmpty() ? " §7(" + var3 + ")" : "")), true
                     );
                  }
               }
            }
         }
      }
   }

   public static void addKill(ServerPlayer var0, ServerPlayer var1) {
      if (var0 != null && var1 != null && var0 != var1) {
         FLPVTrophies.onKill(var0, var1.getUUID(), FLPVExecution.executing(var1.getUUID(), var0.getUUID()));
         String var2 = var0.getUUID() + ">" + var1.getUUID();
         long var3 = System.currentTimeMillis();
         Long var5 = KILLS.get(var2);
         if (var5 == null || var3 - var5 >= 120000L) {
            KILLS.put(var2, var3);
            FLPVPromotion.onEnemyKill(var0);
            String var6 = FLPVDailyClock.today();
            Set var7 = DAY_VICTIMS.computeIfAbsent(var0.getUUID(), var0x -> new HashSet<>());
            if (!var6.equals(DAY_OF.put(var0.getUUID(), var6))) {
               var7.clear();
            }

            boolean var8 = var7.size() < 3 && var7.add(var1.getUUID());
            add(var0, config().killCoins * (var8 ? 2 : 1), var8 ? "убийство, x2 первые 3 за день" : "убийство");
         }
      }
   }

   public static void resetKillsForTests() {
      KILLS.clear();
      DAY_VICTIMS.clear();
      DAY_OF.clear();
   }

   public static void refund(UUID var0, String var1, int var2) {
      if (var2 > 0) {
         FLPVUserDataManager.UserData var3 = FLPVUserDataManager.getUserData(var0, var1);
         if (var3 != null) {
            var3.battleCoins = (int)Math.min(1000000L, (long)var3.battleCoins + var2);
            FLPVUserDataManager.saveUserData(var0, var3);
         }
      }
   }

   public static boolean take(ServerPlayer var0, int var1) {
      if (var1 <= 0) {
         return true;
      } else {
         FLPVUserDataManager.UserData var2 = data(var0);
         if (var2 != null && var2.battleCoins >= var1) {
            var2.battleCoins -= var1;
            FLPVUserDataManager.saveUserData(var0.getUUID(), var2);
            send(var0);
            return true;
         } else {
            return false;
         }
      }
   }

   private static int quarters(int var0) {
      return Math.max(0, var0) * 4;
   }

   public static boolean factoryCharges(long var0) {
      return factoryChargesForTests != null ? factoryChargesForTests : false;
   }

   public static boolean spendOpen(long var0) {
      if (factoryChargesForTests != null) {
         return factoryChargesForTests;
      } else if (!FLPVWipe.running(var0)) {
         return false;
      } else {
         long var2 = FLPVWipe.snapshot().startMs();
         return var0 >= var2 + Math.max(0, config().factoryFromDay - 1) * 86400000L;
      }
   }

   public static int listPriceQ(FLPVFactoryCatalog.Entry var0) {
      return var0 != null && config().enabled ? basePriceQ(var0) : 0;
   }

   public static int priceQ(FLPVFactoryCatalog.Entry var0) {
      return var0 != null && config().enabled && factoryCharges(System.currentTimeMillis()) ? basePriceQ(var0) : 0;
   }

   private static int basePriceQ(FLPVFactoryCatalog.Entry var0) {
      FLPVBattleCoins.Config var1 = config();
      if (var0.priceBattle >= 0) {
         return quarters(var0.priceBattle);
      } else {
         String var2 = var0.category == null ? "" : var0.category;
         switch (var2) {
            case "VEHICLE":
               FLPVVehicleClass.Kind var4 = FLPVVehicleClass.of(var0.vehicleRegistry, var0.vehicleSub);
               return quarters(
                  var4 == FLPVVehicleClass.Kind.AIR ? var1.vehicleAir : (var4 == FLPVVehicleClass.Kind.HEAVY ? var1.vehicleHeavy : var1.vehicleLight)
               );
            case "WEAPON":
               return quarters(var1.weaponCoins);
            case "AMMO":
               return quarters(var1.ammoPackCoins);
            case "ARMOR":
               return quarters(var1.armorCoins);
            default:
               return 0;
         }
      }
   }

   public static int priceQSupplier(String var0, int var1) {
      if (config().enabled && var0 != null && config().supplierPaysBattle) {
         FLPVBattleCoins.Config var2 = config();

         return switch (var0) {
            case "WEAPON" -> quarters(Math.max(1, (int)Math.ceil((double)Math.max(1, var1) / Math.max(1, var2.weaponDollarsPerCoin))));
            case "AT" -> quarters(var2.antiTank);
            case "DRONE" -> quarters(var2.drone);
            default -> 0;
         };
      } else {
         return 0;
      }
   }

   public static int vehicleCoins(String var0, String var1) {
      if (!config().enabled) {
         return 0;
      } else {
         FLPVBattleCoins.Config var2 = config();
         FLPVVehicleClass.Kind var3 = FLPVVehicleClass.of(var0, var1);
         return var3 == FLPVVehicleClass.Kind.AIR ? var2.vehicleAir : (var3 == FLPVVehicleClass.Kind.HEAVY ? var2.vehicleHeavy : var2.vehicleLight);
      }
   }

   public static int lineCost(int var0, int var1) {
      return var0 > 0 && var1 > 0 ? (int)Math.min(1000000L, ((long)var0 * var1 + 3L) / 4L) : 0;
   }

   public static String format(int var0) {
      return var0 % 4 == 0 ? Integer.toString(var0 / 4) : String.format(Locale.ROOT, "%.2f", var0 / 4.0);
   }

   public static String shortage(int var0, int var1) {
      return "Не хватает боевых очков: нужно "
         + var0
         + ", у вас "
         + var1
         + ". Их дают за захват точки ("
         + award(config().captureCoins)
         + ") и за убийство врага в активном квадрате ("
         + award(config().killCoins)
         + ").";
   }

   public static String award(double var0) {
      double var2 = Math.max(0.0, var0) * Math.max(0.0, config().payoutFactor);
      return Math.abs(var2 - Math.rint(var2)) < 0.005
         ? Long.toString(Math.round(var2))
         : String.format(Locale.ROOT, "%.2f", var2).replaceAll("0+$", "").replace('.', ',');
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 1) {
         send(var0);
      }
   }

   public static void send(ServerPlayer var0) {
      int var1 = balance(var0);
      FLPVApps.send(var0, "bat", 1, var1x -> var1x.writeInt(var1));
   }

   @SubscribeEvent
   public static void onServerStarted(ServerStartedEvent var0) {
      FLPVBattleCoins.Config var1 = config();
      if (var1.resetAllPending) {
         int var2 = FLPVUserDataManager.zeroBattleCoinsAll();
         synchronized (FLPVBattleCoins.class) {
            var1.resetAllPending = false;
            FLPVJson.write(file(), var1, true);
         }

         FLPV.LOGGER.info("[FLPV] battle points zeroed once for everybody ({} profiles had some)", var2);
      }
   }

   public static void onLogin(ServerPlayer var0) {
      try {
         send(var0);
      } catch (Throwable var2) {
         FLPV.LOGGER.warn("Battle coins: login of {} failed: {}", var0.getGameProfile().getName(), var2.toString());
      }
   }

   public static final class Config {
      public boolean enabled = true;
      public int version;
      public double killCoins = 0.2;
      public double vehicleKillCoins = 1.0;
      public double sectorCoins = 0.03;
      public int captureCoins = 5;
      public int holdCoins = 1;
      public int holdSeconds = 300;
      public int vehicleLight = 15;
      public int vehicleHeavy = 15;
      public int vehicleAir = 15;
      public int weaponCoins = 10;
      public int ammoPackCoins = 1;
      public int armorCoins = 5;
      public int factoryFromDay = 3;
      public boolean supplierPaysBattle = false;
      public int drone = 8;
      public int antiTank = 8;
      public int weaponDollarsPerCoin = 1500;
      public double payoutFactor = 1.0;
      public boolean resetAllPending = false;
   }
}
