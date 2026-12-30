package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.apps.FLPVBank;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.haul.FLPVHaul;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVPosts;
import com.flpv.server.FLPVPromotion;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.FLPVWipe;
import com.flpv.supplier.FLPVGrid;
import com.flpv.ugon.FLPVUgonka;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVPayDay {
   private static final ZoneId MOSCOW = ZoneId.of("Europe/Moscow");
   private static FLPVPayDay.Config config;
   private static FLPVPayDay.State state;
   private static boolean dirty;
   public static final double POINTS_PER_SQUARE = 0.06;

   static int cut(int var0) {
      int var1 = Math.max(1, Math.min(1000, config().percent));
      return Math.max(1, (int)Math.round(var0 * var1 / 100.0 * FLPVJobIncome.earnMoney()));
   }

   private FLPVPayDay() {
   }

   private static Path configFile() {
      return FLPVJson.dir().resolve("payday.json");
   }

   private static Path stateFile() {
      return FLPVJson.dir().resolve("payday_state.json");
   }

   public static synchronized FLPVPayDay.Config config() {
      if (config == null) {
         FLPVPayDay.Config var0 = FLPVJson.read(configFile(), FLPVPayDay.Config.class);
         if (var0 == null) {
            var0 = new FLPVPayDay.Config();
            var0.version = 3;
            FLPVJson.write(configFile(), var0, true);
         } else if (var0.version < 3) {
            FLPVPayDay.Config var1 = new FLPVPayDay.Config();
            if (var0.version < 2) {
               var0.recruit = var1.recruit;
               var0.privateFirst = var1.privateFirst;
               var0.step = var1.step;
               var0.max = var1.max;
               var0.leader = var1.leader;
            }

            var0.sso = var1.sso;
            var0.version = 3;
            FLPVJson.write(configFile(), var0, true);
         }

         config = var0;
      }

      return config;
   }

   private static synchronized FLPVPayDay.State state() {
      if (state == null) {
         FLPVPayDay.State var0 = FLPVJson.read(stateFile(), FLPVPayDay.State.class);
         state = var0 == null ? new FLPVPayDay.State() : var0;
         if (state.seconds == null) {
            state.seconds = new HashMap<>();
         }

         if (state.pending == null) {
            state.pending = new HashMap<>();
         }

         if (state.fineBonus == null) {
            state.fineBonus = new HashMap<>();
         }

         if (state.unitBonus == null) {
            state.unitBonus = new HashMap<>();
         }
      }

      return state;
   }

   static long hourOf(long var0) {
      long var2 = MOSCOW.getRules().getOffset(Instant.ofEpochMilli(var0)).getTotalSeconds() * 1000L;
      return Math.floorDiv(var0 + var2, 3600000L);
   }

   public static int salary(FLPVRanks.Rank var0, boolean var1) {
      FLPVPayDay.Config var2 = config();
      return var1 ? cut(var2.org) : cut(rankSalary(var0));
   }

   private static int rankSalary(FLPVRanks.Rank var0) {
      FLPVPayDay.Config var1 = config();
      return var0 != null && var0.level() > 0 ? Math.min(var1.max, var1.privateFirst + var1.step * (var0.level() - 1)) : Math.min(var1.recruit, var1.max);
   }

   public static int leaderSalary(FLPVRanks.Rank var0) {
      FLPVPayDay.Config var1 = config();
      return cut(Math.min(Math.min(var1.max, var1.leader), rankSalary(var0) + Math.max(0, var1.leaderBonus)));
   }

   private static boolean organisation(UUID var0, FLPVUserDataManager.UserData var1) {
      return var1 != null && (var1.pmc && !var1.pmcOff || var1.elite && !var1.ssoOff) || FLPVOrgs.isMemberOf(var0, "pmc") || FLPVOrgs.isMemberOf(var0, "sso");
   }

   private static String organisationName(UUID var0, FLPVUserDataManager.UserData var1) {
      return !FLPVOrgs.isMemberOf(var0, "pmc") && (var1 == null || !var1.pmc || var1.pmcOff) ? "ССО" : "ЧВК";
   }

   private static boolean leaderPost(UUID var0, FLPVTeam var1) {
      return FLPVPosts.highPost(var0, var1);
   }

   public static int ssoSalary() {
      return Math.max(0, config().sso);
   }

   public static int salaryOf(UUID var0, FLPVTeam var1, FLPVUserDataManager.UserData var2) {
      if (organisation(var0, var2) && "ССО".equals(organisationName(var0, var2))) {
         return ssoSalary();
      } else if (organisation(var0, var2)) {
         return cut(config().org);
      } else {
         return leaderPost(var0, var1) ? leaderSalary(FLPVLevels.getRank(var0)) : salary(FLPVLevels.getRank(var0), false);
      }
   }

   @SubscribeEvent
   public static void tick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && var0.getServer().getTickCount() % 20 == 0) {
         FLPVPayDay.Config var1 = config();
         if (var1.enabled) {
            MinecraftServer var2 = var0.getServer();
            FLPVPayDay.State var3 = state();
            long var4 = hourOf(System.currentTimeMillis());
            synchronized (FLPVPayDay.class) {
               if (var3.hour == 0L) {
                  var3.hour = var4;
               }

               if (var4 != var3.hour) {
                  payAll(var2, var3);
                  var3.hour = var4;
                  var3.seconds.clear();
                  dirty = true;
               }

               boolean var7 = FLPVWipe.running();

               for (ServerPlayer var9 : var7 ? var2.getPlayerList().getPlayers() : List.<ServerPlayer>of()) {
                  if ((!var9.isSpectator() || FLPVTeams.teamOf(var9).isPlayable())
                     && (var1.afkMinutes <= 0 || Util.getMillis() - var9.getLastActionTime() <= var1.afkMinutes * 60000L)) {
                     var3.seconds.merge(var9.getUUID().toString(), 1, Integer::sum);
                  }
               }

               dirty = true;
               if (var2.getTickCount() % 1200 == 0) {
                  save();
               }
            }
         }
      }
   }

   private static void save() {
      if (state != null && dirty) {
         FLPVJson.write(stateFile(), state, true);
         dirty = false;
      }
   }

   @SubscribeEvent
   public static void stopping(ServerStoppingEvent var0) {
      synchronized (FLPVPayDay.class) {
         save();
      }
   }

   @SubscribeEvent
   public static void login(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         List<String> var6;
         synchronized (FLPVPayDay.class) {
            var6 = state().pending.remove(var1.getUUID().toString());
            if (var6 != null) {
               dirty = true;
            }
         }

         if (var6 != null) {
            for (String var4 : var6) {
               var1.sendSystemMessage(Component.literal(var4));
            }
         }
      }
   }

   public static synchronized void addFineBonus(UUID var0, long var1) {
      if (var0 != null && var1 > 0L) {
         FLPVPayDay.State var3 = state();
         var3.fineBonus.merge(var0.toString(), var1, (var0x, var1x) -> Math.min(1000000000L, var0x + var1x));
         dirty = true;
         save();
      }
   }

   public static synchronized long fineBonus(UUID var0) {
      return var0 == null ? 0L : state().fineBonus.getOrDefault(var0.toString(), 0L);
   }

   private static long[] unitSlot(UUID var0) {
      long[] var1 = state().unitBonus.computeIfAbsent(var0.toString(), var0x -> new long[4]);
      if (var1.length < 4) {
         long[] var2 = new long[4];
         System.arraycopy(var1, 0, var2, 0, var1.length);
         state().unitBonus.put(var0.toString(), var2);
         var1 = var2;
      }

      return var1;
   }

   public static synchronized void addUnitBonus(UUID var0, int var1, long var2) {
      if (var0 != null && var2 > 0L && var1 >= 0 && var1 <= 3) {
         long[] var4 = unitSlot(var0);
         var4[var1] = Math.min(1000000000L, var4[var1] + var2);
         dirty = true;
         save();
      }
   }

   public static synchronized void setUnitBonus(UUID var0, int var1, long var2) {
      if (var0 != null && var2 > 0L && var1 >= 0 && var1 <= 3) {
         long[] var4 = unitSlot(var0);
         var4[var1] = Math.max(var4[var1], var2);
         dirty = true;
         save();
      }
   }

   public static synchronized long unitBonus(UUID var0, int var1) {
      if (var0 != null && var1 >= 0 && var1 <= 3) {
         long[] var2 = state().unitBonus.get(var0.toString());
         return var2 != null && var2.length > var1 ? var2[var1] : 0L;
      } else {
         return 0L;
      }
   }

   private static Map<UUID, FLPVPayDay.Share> sideShares(MinecraftServer var0, FLPVPayDay.State var1) {
      HashMap var2 = new HashMap();

      for (FLPVTeam var6 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
         HashMap<UUID, Integer> var7 = new HashMap<>();
         long var8 = 0L;

         for (ServerPlayer var11 : var0.getPlayerList().getPlayers()) {
            UUID var12 = var11.getUUID();
            int var13 = var1.seconds.getOrDefault(var12.toString(), 0);
            String var14 = var11.getGameProfile().getName();
            if (var13 > 0 && FLPVTeams.teamOf(var12) == var6 && !FLPVUserDataManager.isProfileSyncPending(var14)) {
               FLPVUserDataManager.UserData var15 = FLPVUserDataManager.getUserData(var12, var14);
               if (var15 != null && !organisation(var12, var15)) {
                  int var16 = Math.max(1, (int)Math.round(salaryOf(var12, var6, var15) * Math.min(1.0, var13 / (config().minMinutes * 60.0))));
                  var7.put(var12, var16);
                  var8 += var16;
               }
            }
         }

         if (!var7.isEmpty()) {
            long var17 = FLPVTreasury.dollars(var6);
            long var18 = 0L;

            for (Entry<UUID, Integer> var20 : var7.entrySet()) {
               int var21 = var17 >= var8 ? var20.getValue() : (int)(var20.getValue().intValue() * var17 / var8);
               var18 += var21;
               var2.put(var20.getKey(), new FLPVPayDay.Share(var21, var17 < var8, var7.size()));
            }

            if (var18 > 0L && FLPVTreasury.takeDollars(var6, var18)) {
               FLPVTreasuryLog.record(var6, 0, FLPVTreasuryLog.Kind.SPEND, "PAY DAY", -var18, 0, "зарплата, игроков: " + var7.size());
               FLPVTreasury.syncTeam(var0, var6);
            }
         }
      }

      return var2;
   }

   private static int payAll(MinecraftServer var0, FLPVPayDay.State var1) {
      FLPVHaul.payDay(System.currentTimeMillis());
      FLPVPayDay.Config var2 = config();
      int var3 = 0;
      Map var4 = sideShares(var0, var1);

      for (Entry var6 : new ArrayList<>(var1.seconds.entrySet())) {
         UUID var7;
         try {
            var7 = UUID.fromString((String)var6.getKey());
         } catch (IllegalArgumentException var35) {
            continue;
         }

         FLPVPayDay.Share var8 = (FLPVPayDay.Share)var4.get(var7);
         if (var8 != null || (Integer)var6.getValue() >= var2.minMinutes * 60) {
            ServerPlayer var9 = var0.getPlayerList().getPlayer(var7);
            String var10 = var9 != null
               ? var9.getGameProfile().getName()
               : (var0.getProfileCache() != null ? var0.getProfileCache().get(var7).<String>map(GameProfile::getName).orElse(null) : null);
            if (var10 != null) {
               FLPVTeam var11 = FLPVTeams.teamOf(var7);
               if (var11.isPlayable() || var11 == FLPVTeam.ADM) {
                  FLPVUserDataManager.UserData var12 = FLPVUserDataManager.getUserData(var7, var10);
                  if (var12 != null) {
                     FLPVRanks.Rank var13 = FLPVLevels.getRank(var7);
                     boolean var14 = organisation(var7, var12);
                     if (var8 != null || !var11.isPlayable() || var14) {
                        int var15 = var8 == null ? salaryOf(var7, var11, var12) : var8.dollars();
                        long var16 = var1.fineBonus.getOrDefault(var6.getKey(), 0L);
                        long[] var18 = var1.unitBonus.get(var6.getKey());
                        long var19 = var18 != null && var18.length > 3 ? var18[3] : 0L;
                        long var21 = var18 == null ? 0L : var18[0] + var18[1] + var18[2] + var19;
                        boolean var23 = var15 + var16 + var21 > 0L;
                        if (var23) {
                           var12.dollars = (int)Math.min(2147483647L, (long)var12.dollars + var15 + var16 + var21);
                           FLPVUserDataManager.saveUserData(var7, var12);
                           FLPVPromotion.addEarnings(var7, var15 + var16 + var21);
                        }

                        if (var16 > 0L) {
                           var1.fineBonus.remove(var6.getKey());
                           dirty = true;
                        }

                        if (var18 != null) {
                           var1.unitBonus.remove(var6.getKey());
                           dirty = true;
                        }

                        String var24 = var14 ? organisationName(var7, var12) : (var13 == null ? "Новобранец" : var13.getDisplayName());
                        ArrayList<String> var25 = new ArrayList<>();
                        var25.add("§6§lPAY DAY (ЗАРПЛАТА)");
                        if (var15 > 0 || var8 == null) {
                           var25.add("§fРанг: §e" + var24 + " §a+" + var15 + "$" + (var8 == null ? "" : " §7(из казны стороны)"));
                        }

                        if (var8 != null && var8.cut()) {
                           var25.add(
                              var15 > 0
                                 ? "§7В казне не хватает на полную зарплату: остаток поделён на всех, кто онлайн (" + var8.people() + ")."
                                 : "§cВ казне стороны нет денег, зарплаты в этот раз нет."
                           );
                        }

                        if (var16 > 0L) {
                           var25.add("§fДоля штрафов военной полиции: §a+" + var16 + "$");
                        }

                        if (var21 > 0L) {
                           StringBuilder var26 = new StringBuilder();
                           if (var18[0] > 0L) {
                              var26.append("техника врага ").append(var18[0]).append("$");
                           }

                           if (var18[1] > 0L) {
                              var26.append(var26.length() > 0 ? ", " : "").append("промзона ").append(var18[1]).append("$");
                           }

                           if (var18[2] > 0L) {
                              var26.append(var26.length() > 0 ? ", " : "").append("захват квадрата ").append(var18[2]).append("$");
                           }

                           if (var19 > 0L) {
                              var26.append(var26.length() > 0 ? ", " : "").append("сбитые дроны ").append(var19).append("$");
                           }

                           var25.add("§fБонус подразделения: §a+" + var21 + "$ §7(" + var26 + ")");
                        }

                        String[] var36 = var25.toArray(new String[0]);
                        if (var9 != null) {
                           for (String var30 : var36) {
                              var9.sendSystemMessage(Component.literal(var30));
                           }

                           FLPVUserDataManager.triggerSync(var9);
                        } else {
                           var1.pending.computeIfAbsent((String)var6.getKey(), var0x -> new ArrayList<>()).addAll(List.of(var36));
                        }

                        if (var23) {
                           try {
                              FLPVBank.note(var10, "PAY DAY (" + var24 + (var16 > 0L ? ", штрафы" : "") + (var21 > 0L ? ", подразделение" : "") + ")");
                           } catch (Throwable var34) {
                           }
                        }

                        if (var23) {
                           var3++;
                        }
                     }
                  }
               }
            }
         }
      }

      FLPV.LOGGER.info("FrontPunch: PAY DAY, {} players paid", var3);

      try {
         squarePoints(var0);
      } catch (Throwable var33) {
         FLPV.LOGGER.warn("PAY DAY: square points: {}", var33.toString());
      }

      try {
         FLPVSkladChests.refillAll(var0);
      } catch (Throwable var32) {
         FLPV.LOGGER.warn("PAY DAY: warehouse chests: {}", var32.toString());
      }

      try {
         FLPVUgonka.rotate(var0);
      } catch (Throwable var31) {
         FLPV.LOGGER.warn("PAY DAY: stolen-car points: {}", var31.toString());
      }

      return var3;
   }

   public static int[] squarePoints(MinecraftServer var0) {
      int var1 = FLPVGrid.countOwned(FLPVTeam.RED);
      int var2 = FLPVGrid.countOwned(FLPVTeam.BLUE);
      if (var0 != null) {
         for (ServerPlayer var4 : var0.getPlayerList().getPlayers()) {
            FLPVTeam var5 = FLPVTeams.scoreSide(var4);
            int var6 = var5 == FLPVTeam.RED ? var1 : (var5 == FLPVTeam.BLUE ? var2 : 0);
            if (var6 > 0) {
               var4.sendSystemMessage(Component.literal("§6[PAY DAY] §fКвадратов у стороны: §e" + var6 + "§f."));
            }
         }
      }

      return new int[]{var1, var2};
   }

   public static synchronized int payNow(MinecraftServer var0) {
      FLPVPayDay.State var1 = state();
      int var2 = payAll(var0, var1);
      var1.seconds.clear();
      var1.hour = hourOf(System.currentTimeMillis());
      dirty = true;
      save();
      return var2;
   }

   public static synchronized void testSetSeconds(UUID var0, int var1) {
      state().seconds.put(var0.toString(), var1);
      state().hour = hourOf(System.currentTimeMillis());
   }

   public static synchronized void testReset() {
      config = new FLPVPayDay.Config();
      config.version = 3;
      state = new FLPVPayDay.State();
      state.hour = hourOf(System.currentTimeMillis());
   }

   @SubscribeEvent
   public static void commands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                              "payday"
                           )
                           .requires(var0x -> var0x.hasPermission(2)))
                        .executes(var0x -> status((CommandSourceStack)var0x.getSource())))
                     .then(Commands.literal("status").executes(var0x -> status((CommandSourceStack)var0x.getSource()))))
                  .then(
                     Commands.literal("now")
                        .executes(
                           var0x -> {
                              int var1 = payNow(((CommandSourceStack)var0x.getSource()).getServer());
                              ((CommandSourceStack)var0x.getSource())
                                 .sendSuccess(
                                    () -> Component.literal(
                                       "PAY DAY выплачен сейчас: "
                                          + var1
                                          + " игроков (сторонам из их казны, всем, кто сейчас в сети; ЧВК и ССО от "
                                          + config().minMinutes
                                          + " минут этого часа)."
                                    ),
                                    true
                                 );
                              return 1;
                           }
                        )
                  ))
               .then(
                  Commands.literal("table")
                     .executes(
                        var0x -> {
                           StringBuilder var1 = new StringBuilder("Оклады PAY DAY: ");

                           for (FLPVRanks.Rank var5 : FLPVRanks.Rank.values()) {
                              var1.append(var5.getDisplayName()).append(' ').append(salary(var5, false)).append("$; ");
                           }

                           var1.append("ЧВК ")
                              .append(cut(config().org))
                              .append("$; ССО ")
                              .append(ssoSalary())
                              .append("$; командир, генерал, лидер стороны: оклад звания +")
                              .append(config().leaderBonus)
                              .append("$ (не больше ")
                              .append(config().leader)
                              .append("$)");
                           ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal(var1.toString()), false);
                           return 1;
                        }
                     )
               )
         );
   }

   private static int status(CommandSourceStack var0) {
      FLPVPayDay.State var1 = state();
      int var2 = 0;

      for (int var4 : var1.seconds.values()) {
         if (var4 >= config().minMinutes * 60) {
            var2++;
         }
      }

      int var6 = var2;
      long var7 = 3600L - (System.currentTimeMillis() / 1000L + MOSCOW.getRules().getOffset(Instant.now()).getTotalSeconds()) % 3600L;
      var0.sendSuccess(
         () -> Component.literal(
            "PAY DAY: следующий через "
               + var7 / 60L
               + " мин "
               + var7 % 60L
               + " с; уже набрали "
               + config().minMinutes
               + " минут: "
               + var6
               + " из "
               + var1.seconds.size()
               + " игроков. /payday now | table"
         ),
         false
      );
      return 1;
   }

   public static final class Config {
      public boolean enabled = true;
      public int minMinutes = 40;
      public int version;
      public int recruit = 10;
      public int privateFirst = 10;
      public int step = 10;
      public int max = 200;
      public int leader = 200;
      public int leaderBonus = 60;
      public int org = 300;
      public int sso = 300;
      public int afkMinutes = 5;
      public int percent = 70;
   }

   private record Share(int dollars, boolean cut, int people) {
   }

   private static final class State {
      long hour;
      Map<String, Integer> seconds = new HashMap<>();
      Map<String, List<String>> pending = new HashMap<>();
      Map<String, Long> fineBonus = new HashMap<>();
      Map<String, long[]> unitBonus = new HashMap<>();
   }
}
