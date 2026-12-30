package com.flpv.pass;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.contracts.FLPVDailyClock;
import com.flpv.contracts.FLPVDailyContracts;
import com.flpv.contracts.FLPVJobUnits;
import com.flpv.data.FLPVTeam;
import com.flpv.donate.FLPVDonate;
import com.flpv.economy.FLPVArsenal;
import com.flpv.economy.FLPVFactoryCatalog;
import com.flpv.gunskin.CaseSkins;
import com.flpv.gunskin.FLPVGunSkins;
import com.flpv.gunskin.FLPVSkinMarket;
import com.flpv.look.FLPVMaskShop;
import com.flpv.look.LookFaceMasks;
import com.flpv.server.FLPVRecruitPath;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVWipe;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.combat.FLPVCarryLimits;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVBattlePass {
   public static final String APP = "pass";
   public static final int C_STATE = 1;
   public static final int C_CLAIM = 2;
   public static final int C_ALL = 3;
   public static final int C_BUY = 4;
   public static final int C_LEVEL = 5;
   public static final int S_STATE = 1;
   public static final int S_SHORT = 2;
   public static final int S_RESULT = 3;
   public static final int VERSION = 4;
   private static final String MAIN_REWARD = "gun:suffuse:axmc/axmc_fenrir|tacz:mrad/mrad_fenrir";
   private static final int MAIN_AMMO = 40;
   private static FLPVBattlePass.Config config;
   private static FLPVBattlePass.State state;
   private static boolean dirty;
   private static int ticks;
   private static final Map<UUID, Long> LAST = new HashMap<>();
   private static final Map<UUID, Integer> SECONDS = new HashMap<>();
   private static final String BUSY = "Профиль ещё загружается, попробуйте через минуту.";
   private static final String PILE = "У вас слишком много неоткрытых кейсов: откройте их в МАРКЕТЕ.";

   public static String[] gunOf(FLPVBattlePass.Reward var0, boolean var1) {
      String[] var2 = var0.id().split("\\|");
      String var3 = var2[var1 && var2.length > 1 ? 1 : 0];
      int var4 = var3.lastIndexOf(47);
      return var4 < 0 ? new String[]{var3, ""} : new String[]{var3.substring(0, var4), var3.substring(var4 + 1)};
   }

   private static List<String> freeLine() {
      return new ArrayList<>(
         List.of(
            "money:300",
            "item:flpv:bandage:8",
            "ammo:120",
            "money:400",
            "case:random",
            "ammo:150",
            "money:400",
            "item:flpv:cigarette:20",
            "item:fracturepoint:ceramic_plate_level_iv:1",
            "mask:adidasbal",
            "money:500",
            "ammo:180",
            "item:flpv:bandage:12",
            "money:500",
            "case:random",
            "ammo:180",
            "money:600",
            "item:fracturepoint:ceramic_plate_level_iv:2",
            "ammo:200",
            "case:set_front",
            "money:600",
            "item:flpv:bandage:12",
            "ammo:200",
            "money:700",
            "case:random",
            "ammo:240",
            "item:fracturepoint:ceramic_plate_level_iv:2",
            "money:700",
            "ammo:240",
            "mask:bfm_blackcat",
            "money:800",
            "item:flpv:bandage:16",
            "ammo:240",
            "money:800",
            "case:random",
            "ammo:300",
            "money:1000",
            "item:fracturepoint:composite_plate_level_iv:2",
            "money:1000",
            "knife:1"
         )
      );
   }

   private static List<String> paidLine() {
      return new ArrayList<>(
         List.of(
            "skin:ak74_mesh",
            "fp:20",
            "money:1000",
            "case:random",
            "fp:20",
            "mask:bfm_ego",
            "money:1000",
            "fp:20",
            "case:random",
            "skin:m700_winter",
            "fp:20",
            "money:1200",
            "skin:ak74_emerald",
            "case:random",
            "fp:25",
            "skin:svd_bronze",
            "money:1200",
            "fp:25",
            "case:random",
            "skin:knife_bayonet",
            "fp:25",
            "money:1500",
            "skin:aug_hardened",
            "case:random",
            "fp:25",
            "mask:bfm_whitedeath",
            "money:1500",
            "fp:30",
            "case:random",
            "skin:sks_tiger",
            "fp:30",
            "money:2000",
            "knife:1",
            "case:random",
            "fp:30",
            "skin:knife_butterfly",
            "money:2000",
            "fp:30",
            "skin:akm_goldlace",
            "gun:suffuse:axmc/axmc_fenrir|tacz:mrad/mrad_fenrir"
         )
      );
   }

   private FLPVBattlePass() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("battle_pass.json");
   }

   private static Path stateFile() {
      return FLPVJson.dir().resolve("battle_pass_state.json");
   }

   public static synchronized FLPVBattlePass.Config config() {
      if (config == null) {
         FLPVBattlePass.Config var0 = FLPVJson.read(file(), FLPVBattlePass.Config.class);
         if (var0 == null) {
            var0 = new FLPVBattlePass.Config();
         }

         if (var0.free == null || var0.free.isEmpty()) {
            var0.free = freeLine();
         }

         if (var0.paid == null || var0.paid.isEmpty()) {
            var0.paid = paidLine();
         }

         if (var0.season == null) {
            var0.season = "";
         }

         if (var0.version < 2) {
            int var1 = var0.free.indexOf("knife:1");
            if (var1 >= 0) {
               var0.free.set(var1, "case:set_front");
            }
         }

         if (var0.version < 3) {
            for (List<String> var2 : List.of(var0.free, var0.paid)) {
               var2.replaceAll(var0x -> var0x == null ? null : var0x.replace("marbledsfirstaid:bandages", "flpv:bandage"));
            }
         }

         if (var0.text == null) {
            var0.text = "";
         }

         var0.xpPerLevel = Math.max(50, Math.min(1000000, var0.xpPerLevel));
         var0.passPrice = Math.max(0, Math.min(100000, var0.passPrice));
         var0.levelPrice = Math.max(0, Math.min(100000, var0.levelPrice));
         var0.workXpPerDay = Math.max(0, Math.min(1000000, var0.workXpPerDay));
         if (!(var0.xpFactor >= 0.1) || var0.xpFactor > 20.0) {
            var0.xpFactor = 1.5;
         }

         var0.days = Math.max(1, Math.min(365, var0.days));
         var0.version = 4;
         config = var0;
         FLPVJson.write(file(), var0, true);
      }

      return config;
   }

   static synchronized FLPVBattlePass.State state() {
      if (state == null) {
         FLPVBattlePass.State var0 = FLPVJson.read(stateFile(), FLPVBattlePass.State.class);
         if (var0 == null) {
            var0 = new FLPVBattlePass.State();
         }

         if (var0.players == null) {
            var0.players = new HashMap<>();
         }

         var0.players.values().removeIf(var0x -> var0x == null);

         for (FLPVBattlePass.Row var2 : var0.players.values()) {
            if (var2.name == null) {
               var2.name = "";
            }

            if (var2.free == null) {
               var2.free = new LinkedHashSet<>();
            }

            if (var2.paid == null) {
               var2.paid = new LinkedHashSet<>();
            }

            if (var2.workDay == null) {
               var2.workDay = "";
            }
         }

         if (var0.start <= 0L) {
            var0.start = System.currentTimeMillis();
         }

         state = var0;
      }

      return state;
   }

   private static synchronized void saveNow() {
      dirty = false;
      FLPVJson.write(stateFile(), state(), false);
   }

   public static int levels() {
      FLPVBattlePass.Config var0 = config();
      return Math.min(100, Math.max(var0.free.size(), var0.paid.size()));
   }

   public static FLPVBattlePass.Reward reward(boolean var0, int var1) {
      List var2 = var0 ? config().paid : config().free;
      return var1 >= 1 && var1 <= var2.size() ? parse((String)var2.get(var1 - 1)) : FLPVBattlePass.Reward.NONE;
   }

   static FLPVBattlePass.Reward parse(String var0) {
      if (var0 != null && !var0.isBlank()) {
         String var1 = var0.trim();
         int var2 = var1.indexOf(58);
         if (var2 <= 0) {
            return FLPVBattlePass.Reward.NONE;
         } else {
            String var3 = var1.substring(0, var2);
            String var4 = var1.substring(var2 + 1);

            try {
               return switch (var3) {
                  case "money", "fp", "ammo", "knife" -> new FLPVBattlePass.Reward(var3, "", Math.max(1, Integer.parseInt(var4.trim())));
                  case "case", "skin", "mask", "gun" -> new FLPVBattlePass.Reward(var3, var4.trim(), 1);
                  case "item" -> {
                     int var7 = var4.lastIndexOf(58);
                     yield new FLPVBattlePass.Reward(var3, var4.substring(0, var7), Math.max(1, Integer.parseInt(var4.substring(var7 + 1).trim())));
                  }
                  default -> FLPVBattlePass.Reward.NONE;
               };
            } catch (RuntimeException var8) {
               FLPV.LOGGER.warn("Battle pass: a broken reward line '{}'", var0);
               return FLPVBattlePass.Reward.NONE;
            }
         }
      } else {
         return FLPVBattlePass.Reward.NONE;
      }
   }

   public static long endMs() {
      FLPVWipe.Snapshot var0 = FLPVWipe.snapshot();
      return var0.active() && var0.endMs() > System.currentTimeMillis() && state().wipeStart == var0.startMs()
         ? var0.endMs()
         : state().start + config().days * 86400000L;
   }

   public static synchronized void newSeason(long var0) {
      FLPVBattlePass.State var2 = state();
      if (!var2.players.isEmpty()) {
         FLPVJson.write(FLPVJson.dir().resolve("battle_pass_season_" + var2.season + ".json"), var2, false);
         var2.season++;
         var2.players.clear();
      }

      var2.start = System.currentTimeMillis();
      var2.wipeStart = var0;
      saveNow();
      FLPV.LOGGER.info("Battle pass: season {} started", var2.season);
   }

   private static boolean open() {
      return config().enabled && System.currentTimeMillis() < endMs();
   }

   private static FLPVBattlePass.Row row(ServerPlayer var0) {
      FLPVBattlePass.Row var1 = state().players.computeIfAbsent(var0.getUUID().toString(), var0x -> new FLPVBattlePass.Row());
      String var2 = var0.getGameProfile().getName();
      if (!var2.equals(var1.name)) {
         var1.name = var2;
         dirty = true;
      }

      return var1;
   }

   public static synchronized int levelOf(ServerPlayer var0) {
      return level(row(var0));
   }

   private static int level(FLPVBattlePass.Row var0) {
      return (int)Math.min((long)levels(), var0.xp / config().xpPerLevel);
   }

   public static int scaled(int var0) {
      return (int)Math.round(var0 * config().xpFactor);
   }

   public static void onUnit(ServerPlayer var0, FLPVJobUnits.Job var1, int var2) {
      if (var2 > 0 && open()) {
         int var3 = switch (var1) {
            case SHIFT, WEED -> 2 * var2;
            case VEIN -> var2;
            case CRATE, KILL -> 10 * var2;
            case TRUCK -> 40 * var2;
            case NEUTRAL -> 120 * var2;
            case UGON -> 30 * var2;
            case HOLD -> 15 * var2;
            case VEHICLE -> 50 * var2;
            case ONLINE -> {
               int var4 = SECONDS.getOrDefault(var0.getUUID(), 0) + var2;
               SECONDS.put(var0.getUUID(), var4 % 300);
               yield var4 / 300 * 3;
            }
            case REVIVE, LUMBER, BASE -> 10 * var2;
            case BOT -> 5 * var2;
            case FIGHT, TROPHY -> 3 * var2;
            case LOADER -> var2;
            case CAPTIVE -> 20 * var2;
            case ORE, SNOW, FAR -> 0;
         };
         var3 = scaled(var3);
         if (var3 > 0) {
            synchronized (FLPVBattlePass.class) {
               FLPVBattlePass.Row var5 = row(var0);
               String var6 = FLPVDailyClock.today();
               if (!var6.equals(var5.workDay)) {
                  var5.workDay = var6;
                  var5.workXp = 0;
               }

               var3 = Math.min(var3, scaled(config().workXpPerDay) - var5.workXp);
               if (var3 <= 0) {
                  return;
               }

               var5.workXp += var3;
            }

            addXp(var0, var3);
         }
      }
   }

   public static void addXp(ServerPlayer var0, int var1) {
      if (var1 > 0 && open()) {
         int var2;
         int var3;
         synchronized (FLPVBattlePass.class) {
            FLPVBattlePass.Row var5 = row(var0);
            var2 = level(var5);
            var5.xp = Math.min((long)levels() * config().xpPerLevel, var5.xp + var1);
            var3 = level(var5);
            dirty = true;
         }

         if (var3 > var2) {
            var0.sendSystemMessage(Component.literal("§6[Пропуск] §aНовый уровень: §e" + var3 + "§a. Заберите награду: планшет > БАТЛПАСС."));
            var0.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.MASTER, 0.7F, 1.15F);
         }

         sendShort(var0, var1);
      }
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      switch (var1) {
         case 1:
            send(var0);
            break;
         case 2:
            int var3 = var2.readVarInt();
            boolean var4 = var2.readBoolean();
            if (!tooFast(var0, 150L)) {
               answer(var0, claim(var0, var3, var4));
            }
            break;
         case 3:
            if (!tooFast(var0, 800L)) {
               answer(var0, claimAll(var0));
            }
            break;
         case 4:
            if (!tooFast(var0, 800L)) {
               answer(var0, buyPass(var0));
            }
            break;
         case 5:
            if (!tooFast(var0, 400L)) {
               answer(var0, buyLevel(var0));
            }
      }
   }

   private static synchronized boolean tooFast(ServerPlayer var0, long var1) {
      long var3 = System.currentTimeMillis();
      Long var5 = LAST.get(var0.getUUID());
      if (var5 != null && var3 - var5 < var1) {
         return true;
      } else {
         LAST.put(var0.getUUID(), var3);
         return false;
      }
   }

   private static void answer(ServerPlayer var0, String var1) {
      boolean var2 = var1.startsWith("ok:");
      String var3 = var2 ? var1.substring(3) : var1;
      FLPVApps.send(var0, "pass", 3, var2x -> {
         var2x.writeBoolean(var2);
         var2x.writeUtf(var3.length() > 150 ? var3.substring(0, 150) : var3, 160);
      });
      send(var0);
      sendShort(var0, 0);
   }

   public static String claim(ServerPlayer var0, int var1, boolean var2) {
      FLPVBattlePass.Reward var3 = reward(var2, var1);
      if (var3.type().isEmpty()) {
         return "Здесь нет награды.";
      } else {
         synchronized (FLPVBattlePass.class) {
            FLPVBattlePass.Row var5 = row(var0);
            if (level(var5) < var1) {
               return "Нужен уровень " + var1 + ".";
            }

            if (var2 && !var5.pass) {
               return "Эта награда по пропуску.";
            }

            if (!(var2 ? var5.paid : var5.free).add(var1)) {
               return "Награда уже у вас.";
            }

            saveNow();
         }

         String var11;
         try {
            var11 = give(var0, var3);
         } catch (Throwable var9) {
            FLPV.LOGGER.warn("Battle pass: reward {} of level {} failed: {}", new Object[]{var3, var1, var9.toString()});
            var11 = "Награду выдать не вышло, попробуйте ещё раз.";
         }

         if (var11 != null) {
            synchronized (FLPVBattlePass.class) {
               FLPVBattlePass.Row var6 = row(var0);
               (var2 ? var6.paid : var6.free).remove(var1);
               saveNow();
               return var11;
            }
         } else {
            FLPVActionLog.log(var0.getGameProfile().getName(), "Батлпасс", "награда", "уровень " + var1 + (var2 ? " (пропуск): " : ": ") + title(var3));
            return "ok:Получено: " + title(var3);
         }
      }
   }

   private static String claimAll(ServerPlayer var0) {
      int var1 = 0;
      String var2 = null;
      int var3 = levelOf(var0);

      for (int var4 = 2; var4 <= var3 * 2 + 1 && var2 == null; var4++) {
         int var5 = var4 / 2;
         boolean var6 = var4 % 2 == 1;
         synchronized (FLPVBattlePass.class) {
            FLPVBattlePass.Row var8 = row(var0);
            if (var6 && !var8.pass || (var6 ? var8.paid : var8.free).contains(var5) || reward(var6, var5).type().isEmpty()) {
               continue;
            }
         }

         String var11 = claim(var0, var5, var6);
         if (var11.startsWith("ok:")) {
            var1++;
         } else {
            var2 = var11;
         }
      }

      if (var1 == 0) {
         return var2 == null ? "Забирать пока нечего." : var2;
      } else {
         return "ok:Получено наград: " + var1 + (var2 == null ? "" : ". Дальше: " + var2);
      }
   }

   private static String buyPass(ServerPlayer var0) {
      if (!open()) {
         return "Сезон окончен.";
      } else {
         synchronized (FLPVBattlePass.class) {
            if (row(var0).pass) {
               return "Пропуск уже у вас.";
            }
         }

         String var6 = FLPVSkinMarket.chargeCoins(var0, config().passPrice, "Батлпасс", "купил сезонный пропуск");
         if (var6 != null) {
            return var6;
         } else {
            synchronized (FLPVBattlePass.class) {
               row(var0).pass = true;
               saveNow();
            }

            var0.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 0.8F, 1.0F);
            return "ok:Пропуск ваш! Награды пройденных уровней уже открыты.";
         }
      }
   }

   private static String buyLevel(ServerPlayer var0) {
      if (!open()) {
         return "Сезон окончен.";
      } else if (levelOf(var0) >= levels()) {
         return "Все уровни пройдены.";
      } else {
         String var1 = FLPVSkinMarket.chargeCoins(var0, config().levelPrice, "Батлпасс", "купил уровень пропуска");
         if (var1 != null) {
            return var1;
         } else {
            addXp(var0, config().xpPerLevel);
            saveNow();
            return "ok:+1 уровень.";
         }
      }
   }

   private static String give(ServerPlayer var0, FLPVBattlePass.Reward var1) {
      String var2 = var1.type();
      switch (var2) {
         case "money":
            return FLPVRecruitPath.credit(var0, var1.count(), "Батлпасс") ? null : "Профиль ещё загружается, попробуйте через минуту.";
         case "fp":
            return FLPVSkinMarket.creditCoins(var0, var1.count(), "Батлпасс", "награда пропуска") ? null : "Профиль ещё загружается, попробуйте через минуту.";
         case "case":
            ArrayList<CaseSkins.Case> var11 = new ArrayList<>(CaseSkins.cases());
            var11.removeIf(var0x -> var0x.gunId().equals("cs2_wt:knives"));
            String var12 = var1.id().equals("random") ? ((CaseSkins.Case)var11.get(ThreadLocalRandom.current().nextInt(var11.size()))).gunId() : var1.id();
            return FLPVSkinMarket.grantFreeCase(var0.getUUID(), var12) ? null : "У вас слишком много неоткрытых кейсов: откройте их в МАРКЕТЕ.";
         case "knife":
            return FLPVSkinMarket.grantFreeCase(var0.getUUID(), "cs2_wt:knives") ? null : "У вас слишком много неоткрытых кейсов: откройте их в МАРКЕТЕ.";
         case "skin":
            if (FLPVSkinMarket.give(var0.getUUID(), var1.id()) == null) {
               return "Этого скина больше нет.";
            }

            FLPVGunSkins.sendState(var0);
            return null;
         case "mask":
            if (LookFaceMasks.byId(var1.id()) == null) {
               return "Этой маски больше нет.";
            } else {
               if (FLPVMaskShop.owns(var0.getUUID(), var1.id())) {
                  return FLPVSkinMarket.creditCoins(var0, 25L, "Батлпасс", "маска уже была") ? null : "Профиль ещё загружается, попробуйте через минуту.";
               }

               FLPVMaskShop.give(var0.getUUID(), var1.id());
               FLPVMaskShop.sendState(var0);
               FLPVDonate.sendInventory(var0);
               return null;
            }
         case "ammo":
            String var10 = FLPVTeams.teamOf(var0) == FLPVTeam.BLUE ? "tacz:556x45" : "tacz:545x39";
            return stacks(var0, FLPVFactoryCatalog.buildStack(FLPVArsenal.ammoEntry(var10, var10), 1), var1.count());
         case "gun":
            String[] var9 = gunOf(var1, FLPVTeams.teamOf(var0) == FLPVTeam.BLUE);
            FLPVArsenal.Gun var5 = FLPVArsenal.GUNS.stream().filter(var1x -> var1x.gunId().equals(var9[0])).findFirst().orElse(null);
            if (var5 == null) {
               return "Этого оружия больше нет.";
            } else {
               int var6 = 0;

               for (int var7 = 9; var7 < 36; var7++) {
                  if (var0.getInventory().getItem(var7).isEmpty()) {
                     var6++;
                  }
               }

               if (var6 < 3) {
                  return "Освободите в инвентаре ячеек: 3.";
               } else {
                  String var13 = stacks(var0, FLPVFactoryCatalog.buildStack(FLPVArsenal.factoryEntry(var5), 1), 1);
                  if (var13 != null) {
                     return var13;
                  }

                  stacks(var0, FLPVFactoryCatalog.buildStack(FLPVArsenal.ammoEntry(var5.ammo(), var5.ammo()), 1), 40);
                  String var8 = FLPVSkinMarket.give(var0.getUUID(), var9[1]);
                  if (var8 != null) {
                     FLPVGunSkins.equip(var0, var8, var5.gunId());
                  }

                  return null;
               }
            }
         case "item":
            ResourceLocation var4 = ResourceLocation.tryParse(var1.id());
            if (var4 != null && BuiltInRegistries.ITEM.containsKey(var4)) {
               return stacks(var0, new ItemStack((ItemLike)BuiltInRegistries.ITEM.get(var4)), var1.count());
            }

            return "Этого предмета нет на сервере.";
         default:
            return "Здесь нет награды.";
      }
   }

   private static String stacks(ServerPlayer var0, ItemStack var1, int var2) {
      if (var1.isEmpty()) {
         return "Этого предмета нет на сервере.";
      } else if (var0.isAlive() && !var0.isSpectator()) {
         if (FLPVCarryLimits.room(var0, var1) < var2) {
            return FLPVCarryLimits.text(var0, FLPVCarryLimits.kind(var1));
         } else {
            int var3 = Math.max(1, var1.getMaxStackSize());
            int var4 = (var2 + var3 - 1) / var3;
            int var5 = 0;

            for (int var6 = 9; var6 < 36; var6++) {
               if (var0.getInventory().getItem(var6).isEmpty()) {
                  var5++;
               }
            }

            if (var5 < var4) {
               return "Освободите в инвентаре ячеек: " + var4 + ".";
            } else {
               int var9 = var2;

               for (int var7 = 9; var7 < 36 && var9 > 0; var7++) {
                  if (var0.getInventory().getItem(var7).isEmpty()) {
                     ItemStack var8 = var1.copy();
                     var8.setCount(Math.min(var9, var3));
                     var9 -= var8.getCount();
                     var0.getInventory().setItem(var7, var8);
                  }
               }

               var0.containerMenu.broadcastChanges();
               return null;
            }
         }
      } else {
         return "Сначала возродитесь.";
      }
   }

   public static String title(FLPVBattlePass.Reward var0) {
      String var1 = var0.type();

      return switch (var1) {
         case "money" -> var0.count() + " $";
         case "fp" -> var0.count() + " FP";
         case "case" -> {
            CaseSkins.Case var7 = var0.id().equals("random") ? null : CaseSkins.caseOf(var0.id());
            yield var7 == null ? "кейс на скины" : "кейс «" + var7.gunName() + "»";
         }
         case "knife" -> "кейс с ножами";
         case "gun" -> {
            CaseSkins.Entry var6 = CaseSkins.byKey(gunOf(var0, false)[1]);
            yield var6 == null ? "оружие и скин" : var6.gunName() + " «" + var6.name() + "»: винтовка и скин";
         }
         case "skin" -> {
            CaseSkins.Entry var5 = CaseSkins.byKey(var0.id());
            yield var5 == null ? var0.id() : var5.gunName() + " «" + var5.name() + "»";
         }
         case "mask" -> {
            LookFaceMasks.Mask var4 = LookFaceMasks.byId(var0.id());
            yield "маска «" + (var4 == null ? var0.id() : var4.name()) + "»";
         }
         case "ammo" -> "патроны, " + var0.count() + " шт.";
         case "item" -> {
            ResourceLocation var3 = ResourceLocation.tryParse(var0.id());
            yield (
                  var3 != null && BuiltInRegistries.ITEM.containsKey(var3)
                     ? new ItemStack((ItemLike)BuiltInRegistries.ITEM.get(var3)).getHoverName().getString()
                     : var0.id()
               )
               + ", "
               + var0.count()
               + " шт.";
         }
         default -> "";
      };
   }

   public static void send(ServerPlayer var0) {
      FLPVBattlePass.Config var1 = config();
      boolean var2 = FLPVTeams.teamOf(var0) == FLPVTeam.BLUE;
      int var3 = levels();
      long var4;
      boolean var6;
      LinkedHashSet var7;
      LinkedHashSet var8;
      ArrayList<FLPVBattlePass.Row> var9;
      int var10;
      synchronized (FLPVBattlePass.class) {
         FLPVBattlePass.Row var12 = row(var0);
         var4 = var12.xp;
         var6 = var12.pass;
         var7 = new LinkedHashSet<>(var12.free);
         var8 = new LinkedHashSet<>(var12.paid);
         var10 = state().season;
         var9 = new ArrayList<>(state().players.values());
      }

      var9.removeIf(var0x -> var0x.xp <= 0L || var0x.name.isEmpty());
      var9.sort((var0x, var1x) -> Long.compare(var1x.xp, var0x.xp));
      int var15 = var1.enabled ? (int)Math.max(0L, (endMs() - System.currentTimeMillis() + 86399999L) / 86400000L) : 0;
      FLPVApps.send(var0, "pass", 1, var11 -> {
         var11.writeUtf(var1.season, 64);
         var11.writeUtf(var1.text, 400);
         var11.writeVarInt(var10);
         var11.writeVarInt(var15);
         var11.writeVarInt(var1.xpPerLevel);
         var11.writeVarLong(var4);
         var11.writeBoolean(var6);
         var11.writeVarInt(var1.passPrice);
         var11.writeVarInt(var1.levelPrice);
         var11.writeVarInt(var3);

         for (int var12x = 1; var12x <= var3; var12x++) {
            for (int var13 = 0; var13 < 2; var13++) {
               FLPVBattlePass.Reward var14 = reward(var13 == 1, var12x);
               var11.writeUtf(var14.type(), 8);
               var11.writeUtf(var14.type().equals("gun") ? String.join("/", gunOf(var14, var2)) : var14.id(), 80);
               var11.writeVarInt(var14.count());
               var11.writeBoolean((var13 == 1 ? var8 : var7).contains(var12x));
            }
         }

         int var15x = Math.min(20, var9.size());
         var11.writeVarInt(var15x);

         for (int var16 = 0; var16 < var15x; var16++) {
            var11.writeUtf(((FLPVBattlePass.Row)var9.get(var16)).name, 32);
            var11.writeVarLong(((FLPVBattlePass.Row)var9.get(var16)).xp);
         }
      });
   }

   public static synchronized FLPVBattlePass.Brief brief(ServerPlayer var0) {
      if (!open()) {
         return null;
      } else {
         FLPVBattlePass.Row var1 = row(var0);
         int var2 = level(var1);
         int var3 = config().xpPerLevel;
         int var4 = 0;

         for (int var5 = 1; var5 <= var2; var5++) {
            if (reward(false, var5) != FLPVBattlePass.Reward.NONE && !var1.free.contains(var5)) {
               var4++;
            }

            if (var1.pass && reward(true, var5) != FLPVBattlePass.Reward.NONE && !var1.paid.contains(var5)) {
               var4++;
            }
         }

         boolean var6 = var2 >= levels();
         return new FLPVBattlePass.Brief(
            config().season, var2, levels(), var6 ? 0L : (var2 + 1L) * var3 - var1.xp, var6 ? 100 : (int)(var1.xp % var3 * 100L / var3), var4
         );
      }
   }

   public static void sendShort(ServerPlayer var0, int var1) {
      FLPVBattlePass.Config var2 = config();
      long var3;
      synchronized (FLPVBattlePass.class) {
         var3 = row(var0).xp;
      }

      int[] var8 = FLPVDailyContracts.doneOf(var0);
      boolean var6 = open();
      FLPVApps.send(var0, "pass", 2, var6x -> {
         var6x.writeBoolean(var6);
         var6x.writeVarInt(var2.xpPerLevel);
         var6x.writeVarLong(var3);
         var6x.writeVarInt(levels());
         var6x.writeVarInt(var1);
         var6x.writeVarInt(var8[0]);
         var6x.writeVarInt(var8[1]);
      });
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         try {
            sendShort(var1, 0);
         } catch (Throwable var3) {
            FLPV.LOGGER.warn("Battle pass: login state failed: {}", var3.toString());
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++ticks % 200 == 0) {
         try {
            FLPVWipe.Snapshot var1 = FLPVWipe.snapshot();
            long var2 = System.currentTimeMillis();
            if (var1.active() && var2 >= var1.startMs() && var2 < var1.endMs() && state().wipeStart != var1.startMs()) {
               newSeason(var1.startMs());
            }
         } catch (Throwable var6) {
            FLPV.LOGGER.warn("Battle pass: season check failed: {}", var6.toString());
         }

         synchronized (FLPVBattlePass.class) {
            if (dirty && ticks % 600 == 0) {
               saveNow();
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent var0) {
      synchronized (FLPVBattlePass.class) {
         if (dirty && state != null) {
            saveNow();
         }
      }
   }

   @SubscribeEvent
   public static void onCommands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("fp").requires(var0x -> var0x.hasPermission(2)))
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("pass")
                                 .executes(
                                    var0x -> {
                                       FLPVBattlePass.Config var1 = config();
                                       int var2 = 0;
                                       synchronized (FLPVBattlePass.class) {
                                          for (FLPVBattlePass.Row var5 : state().players.values()) {
                                             if (var5.pass) {
                                                var2++;
                                             }
                                          }
                                       }

                                       String var8 = "§6[Пропуск] §fСезон "
                                          + state().season
                                          + " «"
                                          + var1.season
                                          + "», уровней "
                                          + levels()
                                          + ", игроков "
                                          + state().players.size()
                                          + ", с пропуском "
                                          + var2
                                          + ", дней осталось "
                                          + Math.max(0L, (endMs() - System.currentTimeMillis()) / 86400000L)
                                          + (var1.enabled ? "" : " §c(выключен)");
                                       ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal(var8), false);
                                       return 1;
                                    }
                                 ))
                              .then(
                                 Commands.literal("xp")
                                    .then(
                                       Commands.argument("player", EntityArgument.player())
                                          .then(Commands.argument("amount", IntegerArgumentType.integer(1, 1000000)).executes(var0x -> {
                                             ServerPlayer var1 = EntityArgument.getPlayer(var0x, "player");
                                             int var2 = IntegerArgumentType.getInteger(var0x, "amount");
                                             addXp(var1, var2);
                                             return said((CommandSourceStack)var0x.getSource(), var1, "+" + var2 + " XP, уровень " + levelOf(var1));
                                          }))
                                    )
                              ))
                           .then(Commands.literal("give").then(Commands.argument("player", EntityArgument.player()).executes(var0x -> {
                              ServerPlayer var1 = EntityArgument.getPlayer(var0x, "player");
                              synchronized (FLPVBattlePass.class) {
                                 row(var1).pass = true;
                                 saveNow();
                              }

                              return said((CommandSourceStack)var0x.getSource(), var1, "выдан сезонный пропуск");
                           }))))
                        .then(
                           Commands.literal("newseason")
                              .executes(
                                 var0x -> {
                                    newSeason(state().wipeStart);

                                    for (ServerPlayer var2 : ((CommandSourceStack)var0x.getSource()).getServer().getPlayerList().getPlayers()) {
                                       sendShort(var2, 0);
                                    }

                                    ((CommandSourceStack)var0x.getSource())
                                       .sendSuccess(
                                          () -> Component.literal(
                                             "§6[Пропуск] §fНачат сезон " + state().season + ": уровни и пропуска с нуля, прошлый сезон сохранён в файл."
                                          ),
                                          true
                                       );
                                    return 1;
                                 }
                              )
                        ))
                     .then(Commands.literal("reload").executes(var0x -> {
                        synchronized (FLPVBattlePass.class) {
                           config = null;
                        }

                        config();
                        ((CommandSourceStack)var0x.getSource())
                           .sendSuccess(() -> Component.literal("§6[Пропуск] §fconfig/flpv/battle_pass.json перечитан."), true);
                        return 1;
                     }))
               )
         );
   }

   private static int said(CommandSourceStack var0, ServerPlayer var1, String var2) {
      var0.sendSuccess(() -> Component.literal("§6[Пропуск] §f" + var1.getGameProfile().getName() + ": " + var2 + "."), true);
      FLPVActionLog.log(var0.getTextName(), "Батлпасс", "выдача", var1.getGameProfile().getName() + ": " + var2);
      return 1;
   }

   public record Brief(String season, int level, int last, long left, int percent, int rewards) {
   }

   public static final class Config {
      public int version = 4;
      public boolean enabled = true;
      public String season = "ЗИМНИЙ РУБЕЖ";
      public String text = "Фронт встал по линии льда. Выполняйте задания дня, берите квадраты, возите грузы: каждый приказ двигает пропуск. Главная награда на последнем уровне.";
      public int days = 35;
      public int xpPerLevel = 1000;
      public int passPrice = 350;
      public int levelPrice = 60;
      public int workXpPerDay = 500;
      public double xpFactor = 1.5;
      public List<String> free = FLPVBattlePass.freeLine();
      public List<String> paid = FLPVBattlePass.paidLine();
   }

   public record Reward(String type, String id, int count) {
      static final FLPVBattlePass.Reward NONE = new FLPVBattlePass.Reward("", "", 0);
   }

   static final class Row {
      String name = "";
      long xp;
      boolean pass;
      Set<Integer> free = new LinkedHashSet<>();
      Set<Integer> paid = new LinkedHashSet<>();
      String workDay = "";
      int workXp;
   }

   static final class State {
      int version = 1;
      int season = 1;
      long start;
      long wipeStart;
      Map<String, FLPVBattlePass.Row> players = new HashMap<>();
   }
}
