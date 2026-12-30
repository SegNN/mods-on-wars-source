package com.flpv.server;

import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVSettings;
import com.flpv.data.FLPVTeam;
import com.flpv.data.MapBase;
import com.flpv.data.Zone;
import com.flpv.kpz.FLPVKpz;
import com.flpv.kpz.FLPVPrisoners;
import com.flpv.network.BasesSyncPacket;
import com.flpv.network.FLPVAreaNoticeS2CPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.admin.FLPVActionLog;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVAreas {
   public static final int ISIL_BASE_WARN_FACTOR = 3;
   private static FLPVAreas.State state;
   private static final Map<UUID, FLPVAreas.Presence> PRESENCE = new HashMap<>();
   private static final Map<UUID, double[]> SELECTION = new HashMap<>();
   private static Map<UUID, Double> used;
   private static boolean usedDirty;
   private static final long USED_SAVE_TICKS = 200L;
   private static final long TELL_MS = 60000L;
   private static final double BORDER = 32.0;
   private static final String RAID = "§6[Зоны] ";
   private static final int RAID_SOON = 10;
   private static final int RAID_LAST = 5;
   private static long raidNewsMinute;
   private static final int MSK_MINUTES = 180;
   public static final String PMC_MARK = "pmc:";

   private FLPVAreas() {
   }

   private static synchronized FLPVAreas.State state() {
      if (state == null) {
         state = FLPVJson.read(FLPVJson.dir().resolve("areas.json"), FLPVAreas.State.class);
         if (state == null) {
            state = new FLPVAreas.State();
         }

         if (state.areas == null) {
            state.areas = new ArrayList<>();
         }

         if (state.warnSeconds < 3) {
            state.warnSeconds = 15;
         }

         if (state.version < 1) {
            if (state.warnSeconds == 30) {
               state.warnSeconds = 15;
            }

            if (state.orgCloserPercent != null && state.orgCloserPercent == 40) {
               state.orgCloserPercent = 30;
            }

            state.version = 1;
         }

         if (state.version < 2) {
            if (state.orgCloserPercent != null && state.orgCloserPercent != 30) {
               state.ssoIntoBluePercent = state.orgCloserPercent;
            }

            state.orgCloserPercent = null;
            state.version = 2;
            FLPVJson.write(FLPVJson.dir().resolve("areas.json"), state, true);
         }

         if (state.version < 3) {
            if (state.pmcIntoBluePercent == 20) {
               state.pmcIntoBluePercent = 15;
            }

            state.version = 3;
            FLPVJson.write(FLPVJson.dir().resolve("areas.json"), state, true);
         }

         if (state.version < 4) {
            if (state.pmcIntoRedPercent == 30) {
               state.pmcIntoRedPercent = 15;
            }

            state.version = 4;
            FLPVJson.write(FLPVJson.dir().resolve("areas.json"), state, true);
         }

         if (state.version < 5) {
            state.version = 5;
            FLPVJson.write(FLPVJson.dir().resolve("areas.json"), state, true);
         }

         if (state.recoverSeconds < 1) {
            state.recoverSeconds = 300;
         }

         if (state.raidHours == null) {
            state.raidHours = new ArrayList<>();
         }

         state.raidHours.removeIf(var0 -> var0 == null || var0 < 0 || var0 > 23);
         state.raidMinutes = Math.max(1, Math.min(720, state.raidMinutes));
         state.raidPercent = Math.max(0, Math.min(90, state.raidPercent));
      }

      return state;
   }

   private static void save() {
      FLPVJson.write(FLPVJson.dir().resolve("areas.json"), state(), true);
   }

   private static synchronized Map<UUID, Double> used() {
      if (used == null) {
         FLPVAreas.UsedFile var0 = FLPVJson.read(FLPVJson.dir().resolve("areas_time.json"), FLPVAreas.UsedFile.class);
         used = var0 != null && var0.used != null ? new HashMap<>(var0.used) : new HashMap<>();
         used.values().removeIf(var0x -> var0x == null || !(var0x > 0.0));
      }

      return used;
   }

   public static synchronized void saveUsed() {
      if (usedDirty) {
         usedDirty = false;
         FLPVAreas.UsedFile var0 = new FLPVAreas.UsedFile();
         var0.used.putAll(used());
         FLPVJson.write(FLPVJson.dir().resolve("areas_time.json"), var0, false);
      }
   }

   private static void setUsed(UUID var0, double var1) {
      if (var1 > 0.0) {
         used().put(var0, var1);
      } else {
         used().remove(var0);
      }

      usedDirty = true;
   }

   public static synchronized void resetForTests() {
      state = new FLPVAreas.State();
      used = new HashMap<>();
      usedDirty = false;
      PRESENCE.clear();
      SELECTION.clear();
   }

   public static synchronized int warnSeconds() {
      return state().warnSeconds;
   }

   public static synchronized void setWarnSeconds(int var0) {
      state().warnSeconds = Math.max(3, Math.min(600, var0));
      save();
   }

   public static FLPVTeam sideAt(String var0, double var1, double var3, double var5) {
      for (FLPVAreas.Area var8 : all()) {
         if (var8.kind() == FLPVAreas.Kind.BASE && var8.team != null && !var8.team.isEmpty() && var8.contains(var0, var1, var3, var5)) {
            return "blue".equals(var8.team) ? FLPVTeam.BLUE : FLPVTeam.RED;
         }
      }

      for (Zone var11 : FLPVZones.all()) {
         if (var11.side != null && !var11.side.isEmpty() && var11.contains(var0, var1, var3, var5)) {
            FLPVTeam var9 = FLPVTeam.parse(var11.side);
            if (var9.isPlayable()) {
               return var9;
            }
         }
      }

      return FLPVTeam.NONE;
   }

   public static synchronized List<FLPVAreas.Area> all() {
      ArrayList var0 = new ArrayList();

      for (MapBase var2 : FLPVBases.all()) {
         FLPVAreas.Area var3 = new FLPVAreas.Area();
         var3.team = var2.team() == MapBase.Team.BLUE ? "blue" : "red";
         var3.kind = FLPVAreas.Kind.BASE.name();
         var3.id = "base_" + var3.team;
         var3.minX = var2.minX();
         var3.maxX = var2.maxX();
         var3.minZ = var2.minZ();
         var3.maxZ = var2.maxZ();
         var0.add(var3);
      }

      var0.addAll(state().areas);
      return var0;
   }

   public static synchronized List<FLPVAreas.Area> allAt(String var0, double var1, double var3, double var5) {
      ArrayList<FLPVAreas.Area> var7 = new ArrayList<>();

      for (FLPVAreas.Area var9 : all()) {
         if (var9.contains(var0, var1, var3, var5)) {
            var7.add(var9);
         }
      }

      var7.sort(Comparator.comparingInt(var0x -> var0x.kind().priority));
      return var7;
   }

   private static String keyOf(FLPVAreas.Area var0) {
      return var0.kind + ":" + var0.team + ":" + var0.id;
   }

   public static boolean factoryAt(String var0, double var1, double var3, double var5) {
      for (FLPVAreas.Area var8 : all()) {
         if (var8.kind() == FLPVAreas.Kind.FACTORY && var8.contains(var0, var1, var3, var5)) {
            return true;
         }
      }

      return false;
   }

   public static boolean factoryAt(Entity var0) {
      return var0 != null
         && var0.level() != null
         && !var0.level().isClientSide
         && factoryAt(var0.level().dimension().location().toString(), var0.getX(), var0.getY(), var0.getZ());
   }

   public static FLPVAreas.Area at(String var0, double var1, double var3, double var5) {
      FLPVAreas.Area var7 = null;

      for (FLPVAreas.Area var9 : all()) {
         if (var9.contains(var0, var1, var3, var5) && (var7 == null || var9.kind().priority > var7.kind().priority)) {
            var7 = var9;
         }
      }

      return var7;
   }

   public static synchronized boolean inOwnCheckpoint(ServerPlayer var0) {
      if (var0 == null) {
         return false;
      } else {
         String var1 = var0.level().dimension().location().toString();
         String var2 = teamId(FLPVTeams.teamOf(var0));

         for (FLPVAreas.Area var4 : state().areas) {
            if (var4.kind() == FLPVAreas.Kind.CHECKPOINT
               && var4.contains(var1, var0.getX(), var0.getY(), var0.getZ())
               && (var4.team == null || var4.team.isEmpty() || var4.team.equals(var2))) {
               return true;
            }
         }

         return false;
      }
   }

   public static String teamId(FLPVTeam var0) {
      return var0 == FLPVTeam.BLUE ? "blue" : (var0 == FLPVTeam.RED ? "red" : "");
   }

   public static synchronized List<double[]> closedTo(ServerPlayer var0) {
      ArrayList var1 = new ArrayList();
      FLPVTeam var2 = FLPVTeams.teamOf(var0);
      FLPVOrgs.Org var3 = FLPVOrgs.of(var0.getUUID());
      boolean var4 = var3 != null && var3.isPmc();
      String var5 = var0.level().dimension().location().toString();

      for (FLPVAreas.Area var7 : all()) {
         if ((var7.dimension == null || var7.dimension.equals(var5))
            && (isPmcArea(var7) ? closedForPmc(var0, var7) : var4 || var2.isPlayable() && !teamId(var2).equals(var7.team))) {
            var1.add(new double[]{var7.minX, var7.minZ, var7.maxX, var7.maxZ});
         }
      }

      return var1;
   }

   public static void tick(MinecraftServer var0) {
      if (var0 != null && var0.getTickCount() % 2 == 0) {
         long var1 = System.currentTimeMillis();
         process(var0, var1);
         if (var0.getTickCount() % 20 == 0) {
            for (String var4 : raidNews(var1)) {
               var0.getPlayerList().broadcastSystemMessage(Component.literal(var4), false);
            }
         }

         if (var0.getTickCount() % 200L == 0L) {
            saveUsed();
         }
      }
   }

   static boolean punishable(ServerPlayer var0) {
      if (var0.hasPermissions(2)) {
         return false;
      } else {
         GameType var1 = var0.gameMode.getGameModeForPlayer();
         return var1 == GameType.SURVIVAL || var1 == GameType.ADVENTURE;
      }
   }

   public static synchronized void process(MinecraftServer var0, long var1) {
      long var3 = raidUntil(var1);

      for (ServerPlayer var6 : var0.getPlayerList().getPlayers()) {
         if (!(var6 instanceof FakePlayer) && var6.connection != null) {
            FLPVAreas.Presence var7 = PRESENCE.computeIfAbsent(var6.getUUID(), var0x -> new FLPVAreas.Presence());
            List<FLPVAreas.Area> var8 = var6.isAlive() ? allAt(var6.level().dimension().location().toString(), var6.getX(), var6.getY(), var6.getZ()) : List.of();
            LinkedHashSet<String> var9 = new LinkedHashSet<>();

            for (FLPVAreas.Area var11 : var8) {
               var9.add(keyOf(var11));
            }

            boolean var26 = false;
            boolean var27 = false;

            for (FLPVAreas.Area var13 : var8) {
               if (isPmcArea(var13) && !closedForPmc(var6, var13)) {
                  var27 = true;
                  if (var13.kind() == FLPVAreas.Kind.CHECKPOINT) {
                     var26 = true;
                  }
               }
            }

            for (FLPVAreas.Area var30 : var8) {
               if (!var7.keys.contains(keyOf(var30))
                  && (!isPmcArea(var30) || closedForPmc(var6, var30) || !var7.ownPmc && (!var26 || var30.kind() != FLPVAreas.Kind.NOGO))) {
                  send(var6, 1, var30.kind(), var30.team, 0, 0);
                  var7.notices.add(var30.kind().name() + ":" + var30.team);
                  if (var7.notices.size() > 40) {
                     var7.notices.remove(0);
                  }
               }
            }

            var7.keys = var9;
            var7.ownPmc = var27;
            var7.key = var8.isEmpty() ? "" : keyOf((FLPVAreas.Area)var8.get(var8.size() - 1));
            FLPVTeam var29 = FLPVTeams.teamOf(var6);
            FLPVAreas.Area var31 = null;
            boolean var14 = false;
            FLPVOrgs.Org var15 = FLPVOrgs.of(var6.getUUID());
            boolean var16 = var15 != null && var15.isPmc();
            if (var7.last == 0L && var3 > 0L && var15 != null) {
               var6.sendSystemMessage(
                  Component.literal(
                     "§6[Зоны] §aСейчас глубокий проход: §fбойцам ЧВК и ССО чужие непроходимые зоны открыты до §e"
                        + state().raidPercent
                        + " %§f глубины, до §e"
                        + clock(var3)
                        + " МСК§f."
                  )
               );
            }

            if ((var29.isPlayable() || var16) && punishable(var6)) {
               for (FLPVAreas.Area var18 : var8) {
                  int var19 = var18.kind() == FLPVAreas.Kind.NOGO ? orgBandPercent(var6, var18) : 0;
                  double var20 = var19 <= 0 ? 0.0 : freeDepth(var6.getX(), var6.getZ(), var18, var19, var3);
                  if (var20 > 0.0) {
                     boolean var22 = isPmcArea(var18) ? closedForPmc(var6, var18) : var16 || !teamId(var29).equals(var18.team);
                     var14 |= var22;
                     if (var22 && var1 - var7.bandToldAt >= 60000L) {
                        var7.bandToldAt = var1;
                        var6.sendSystemMessage(
                           Component.literal(
                              "§6[FLPV] §fНепроходимая зона: бойцам ЧВК и ССО можно подойти ближе остальных. До отсчёта ещё около §e"
                                 + Math.max(1L, Math.round(var20))
                                 + " м§f."
                                 + (var3 > 0L ? " Глубокий проход до §e" + clock(var3) + " МСК§f." : "")
                           )
                        );
                     }
                  } else if (isPmcArea(var18)) {
                     if (closedForPmc(var6, var18)) {
                        var31 = var18;
                     }
                  } else if ((var16 || !teamId(var29).equals(var18.team)) && !admittedAsCaptive(var6, var18)) {
                     var31 = var18;
                  }
               }
            }

            boolean var32 = var7.violating;
            double var33 = used().getOrDefault(var6.getUUID(), 0.0);
            long var34 = var7.last == 0L ? 0L : Math.max(0L, var1 - var7.last);
            var7.last = var1;
            if (var31 == null) {
               if (var32) {
                  var7.violating = false;
                  var7.shown = -1;
                  send(var6, 0, null, null, 0, 0);
               }

               if (var33 > 0.0 && var34 > 0L && var6.isAlive() && punishable(var6) && !var14) {
                  setUsed(var6.getUUID(), var33 - var34 / (state().recoverSeconds * 1000.0));
               }
            } else {
               int var35 = state().warnSeconds;
               if (var29 == FLPVTeam.RED && !var16 && var31.kind() == FLPVAreas.Kind.BASE) {
                  var35 = Math.min(600, var35 * 3);
               }

               if (var32) {
                  var33 += var34 / (var7.total * 1000.0);
               } else {
                  var7.violating = true;
                  var7.shown = -1;
               }

               var7.total = var35;
               setUsed(var6.getUUID(), var33);
               long var23 = Math.round(var33 * var35 * 1000.0);
               int var25 = (int)Math.max(0L, var35 - var23 / 1000L);
               if (!var32 && var25 > 0 && var25 < var35 && var1 - var7.toldAt >= 60000L) {
                  var7.toldAt = var1;
                  var6.sendSystemMessage(
                     Component.literal("§6[FLPV] §fВы уже были в чужой зоне: осталось §c" + var25 + " с§f. Время возвращается, только пока вы вне таких зон.")
                  );
               }

               if (var23 >= var35 * 1000L) {
                  var7.violating = false;
                  setUsed(var6.getUUID(), 0.0);
                  var7.key = "";
                  var7.keys = new LinkedHashSet<>();
                  send(var6, 0, null, null, 0, 0);
                  var6.sendSystemMessage(Component.literal("§c[FLPV] Вы уничтожены: " + var31.kind().title.toLowerCase(Locale.ROOT) + " противника."));
                  FLPVActionLog.log("зоны", var6.getGameProfile().getName(), "убит за нахождение в чужой зоне", var31.kind().title + " " + var31.team);
                  FLPVServerEvents.executePlayerDeath(var6, var6.damageSources().genericKill());
               } else if (var25 != var7.shown) {
                  var7.shown = var25;
                  send(var6, 2, var31.kind(), var31.team, var25, var35);
               }
            }
         }
      }
   }

   public static synchronized double freeDepth(double var0, double var2, FLPVAreas.Area var4, int var5, long var6) {
      double var8 = bandDepth(var0, var2, var4, var5, null);
      return var6 > 0L ? Math.max(var8, bandDepth(var0, var2, var4, raidBand(var5, var6), FLPVServerData.settings())) : var8;
   }

   private static double bandDepth(double var0, double var2, FLPVAreas.Area var4, int var5, FLPVSettings var6) {
      double var7 = Math.max(0, Math.min(90, var5)) / 100.0;
      return Math.max(
         axisDepth(var0, var4.minX, var4.maxX, var7, var6 != null && var4.minX <= var6.minX() + 32.0, var6 != null && var4.maxX >= var6.maxX() - 32.0),
         axisDepth(var2, var4.minZ, var4.maxZ, var7, var6 != null && var4.minZ <= var6.minZ() + 32.0, var6 != null && var4.maxZ >= var6.maxZ() - 32.0)
      );
   }

   private static double axisDepth(double var0, double var2, double var4, double var6, boolean var8, boolean var9) {
      double var10 = var4 - var2;
      if (var8 == var9) {
         return Math.abs(var0 - (var2 + var4) / 2.0) - var10 / 2.0 * (1.0 - var6);
      } else {
         return var9 ? var2 + var10 * var6 - var0 : var0 - (var4 - var10 * var6);
      }
   }

   private static int orgBandPercent(ServerPlayer var0, FLPVAreas.Area var1) {
      FLPVOrgs.Org var2 = FLPVOrgs.of(var0.getUUID());
      return var2 == null ? 0 : bandPercent(var2.isPmc(), var1.team);
   }

   public static synchronized int bandPercent(boolean var0, String var1) {
      FLPVAreas.State var2 = state();
      boolean var3 = var1 != null && var1.startsWith("pmc:");
      boolean var4 = "blue".equals(var1);
      int var5 = var0
         ? (var3 ? var2.pmcIntoPmcPercent : (var4 ? var2.pmcIntoBluePercent : var2.pmcIntoRedPercent))
         : (var3 ? var2.ssoIntoPmcPercent : (var4 ? var2.ssoIntoBluePercent : var2.ssoIntoRedPercent));
      return Math.max(0, Math.min(90, var5));
   }

   public static synchronized long raidUntil(long var0) {
      FLPVAreas.State var2 = state();
      long var3 = Math.floorDiv(var0, 60000L);
      int var5 = Math.floorMod(var3 + 180L, 1440);

      for (int var7 : var2.raidHours) {
         int var8 = Math.floorMod(var5 - var7 * 60, 1440);
         if (var8 < var2.raidMinutes) {
            return (var3 - var8 + var2.raidMinutes) * 60000L;
         }
      }

      return 0L;
   }

   public static synchronized long raidNext(long var0) {
      long var2 = Math.floorDiv(var0, 60000L);
      int var4 = Math.floorMod(var2 + 180L, 1440);
      int var5 = Integer.MAX_VALUE;

      for (int var7 : state().raidHours) {
         int var8 = Math.floorMod(var7 * 60 - var4, 1440);
         var5 = Math.min(var5, var8 == 0 ? 1440 : var8);
      }

      return var5 == Integer.MAX_VALUE ? 0L : (var2 + var5) * 60000L;
   }

   private static String clock(long var0) {
      return FLPVCapture.hm(var0);
   }

   static synchronized int raidBand(int var0, long var1) {
      return var0 > 0 && var1 > 0L ? Math.max(var0, state().raidPercent) : var0;
   }

   public static synchronized List<String> raidNews(long var0) {
      long var2 = Math.floorDiv(var0, 60000L);
      long var4 = raidNewsMinute == 0L ? var2 : raidNewsMinute + 1L;
      ArrayList var6 = new ArrayList();
      if (var2 < var4) {
         return var6;
      } else {
         raidNewsMinute = var2;
         FLPVAreas.State var7 = state();

         for (long var8 = Math.max(var4, var2 - 2L); var8 <= var2; var8++) {
            int var10 = Math.floorMod(var8 + 180L, 1440);

            for (int var12 : var7.raidHours) {
               int var13 = Math.floorMod(var10 - var12 * 60, 1440);
               long var14 = (var8 - var13) * 60000L;
               long var16 = var14 + var7.raidMinutes * 60000L;
               if (var13 == 1430) {
                  var6.add(
                     "§6[Зоны] §fЧерез 10 минут, в §e"
                        + clock(var14 + 86400000L)
                        + " МСК§f, бойцам ЧВК и ССО откроется глубокий проход в чужие непроходимые зоны."
                  );
               } else if (var13 == 0) {
                  var6.add(
                     "§6[Зоны] §aПроход открыт до §e"
                        + clock(var16)
                        + " МСК§a. §fБойцы ЧВК и ССО могут зайти в чужие непроходимые зоны до §e"
                        + var7.raidPercent
                        + " %§f глубины. Базы и КПП закрыты, как обычно."
                  );
               } else if (var13 == var7.raidMinutes - 5 && var7.raidMinutes > 10 && raidUntil(var16) == 0L) {
                  var6.add("§6[Зоны] §fПроход закроется через §c5 минут§f. ЧВК и ССО, отходите к краю зоны: после §e" + clock(var16) + " МСК§f пойдёт отсчёт.");
               } else if (var13 == var7.raidMinutes && raidUntil(var16) == 0L) {
                  long var18 = raidNext(var8 * 60000L);
                  var6.add("§6[Зоны] §cПроход закрыт. §fСледующий в §e" + clock(var18) + " МСК§f.");
               }
            }
         }

         return var6;
      }
   }

   private static int raidInfo(CommandSourceStack var0) {
      long var1 = System.currentTimeMillis();
      long var3 = raidUntil(var1);
      long var5 = raidNext(var1);
      String var7;
      int var8;
      int var9;
      synchronized (FLPVAreas.class) {
         var7 = String.join(", ", state().raidHours.stream().map(var0x -> String.format(Locale.ROOT, "%02d:00", var0x)).toList());
         var8 = state().raidMinutes;
         var9 = state().raidPercent;
      }

      var0.sendSuccess(
         () -> Component.literal(
            var7.isEmpty()
               ? "§6[Зоны] §fГлубокий проход ЧВК и ССО выключен. Включить: §e/fp area raid 50 60 14 18 22"
               : "§6[Зоны] §fГлубокий проход ЧВК и ССО: §e"
                  + var7
                  + " МСК§f, по §e"
                  + var8
                  + " мин§f, до §e"
                  + var9
                  + " %§f глубины. "
                  + (var3 > 0L ? "Сейчас открыт до §e" + clock(var3) : "Сейчас закрыт, следующий в §e" + clock(var5))
                  + "§f."
         ),
         false
      );
      return 1;
   }

   private static int raidSet(CommandSourceStack var0, int var1, int var2, String var3) {
      ArrayList var4 = new ArrayList();

      for (String var8 : var3.trim().split("[\\s,;]+")) {
         if (!var8.isEmpty()) {
            int var9;
            try {
               var9 = Integer.parseInt(var8.endsWith(":00") ? var8.substring(0, var8.length() - 3) : var8);
            } catch (NumberFormatException var12) {
               var9 = -1;
            }

            if (var9 < 0 || var9 > 23) {
               var0.sendFailure(Component.literal("§c[Зоны] Часы: целые числа 0..23 через пробел, например /fp area raid 50 60 14 18 22"));
               return 0;
            }

            if (!var4.contains(var9)) {
               var4.add(var9);
            }
         }
      }

      synchronized (FLPVAreas.class) {
         state().raidHours = var4;
         if (!var4.isEmpty()) {
            state().raidPercent = var1;
            state().raidMinutes = var2;
         }

         save();
      }

      return raidInfo(var0);
   }

   public static boolean admittedAsCaptive(ServerPlayer var0, FLPVAreas.Area var1) {
      if (var0 == null || var1 == null) {
         return false;
      } else if (FLPVKpz.isJailed(var0.getUUID())) {
         return true;
      } else if (!FLPVKpz.isCuffed(var0.getUUID())) {
         return false;
      } else {
         FLPVTeam var2 = FLPVKpz.cuffSide(var0.getUUID());
         if (var2 == null) {
            var2 = FLPVPrisoners.captorsOf(var0.getUUID());
         }

         return var2 != null && var2.isPlayable() && var2 != FLPVTeams.teamOf(var0) && teamId(var2).equals(var1.team);
      }
   }

   public static boolean isPmcArea(FLPVAreas.Area var0) {
      return var0 != null && var0.team != null && var0.team.startsWith("pmc:");
   }

   public static synchronized boolean nearPmc(String var0, double var1, double var3, double var5) {
      for (FLPVAreas.Area var8 : state().areas) {
         if (isPmcArea(var8)
            && (var8.dimension == null || var0 == null || var8.dimension.equals(var0))
            && var1 >= var8.minX - var5
            && var1 <= var8.maxX + var5
            && var3 >= var8.minZ - var5
            && var3 <= var8.maxZ + var5) {
            return true;
         }
      }

      return false;
   }

   public static boolean closedForPmc(ServerPlayer var0, FLPVAreas.Area var1) {
      if (!isPmcArea(var1)) {
         return false;
      } else {
         FLPVOrgs.Org var2 = FLPVOrgs.of(var0.getUUID());
         return var2 == null || !var2.id.equals(var1.team.substring("pmc:".length()));
      }
   }

   public static String pmcId(FLPVAreas.Kind var0, String var1) {
      return "pmc_" + (var0 == FLPVAreas.Kind.CHECKPOINT ? "kpp" : "nogo") + "_" + var1;
   }

   public static String pmcId(String var0) {
      return pmcId(FLPVAreas.Kind.NOGO, var0);
   }

   public static synchronized FLPVAreas.Area getPmc(String var0) {
      return getPmc(FLPVAreas.Kind.NOGO, var0);
   }

   public static synchronized FLPVAreas.Area getPmc(FLPVAreas.Kind var0, String var1) {
      for (FLPVAreas.Area var3 : state().areas) {
         if (pmcId(var0, var1).equals(var3.id)) {
            return var3;
         }
      }

      return null;
   }

   public static synchronized void setPmc(String var0, String var1, double var2, double var4, double var6, double var8) {
      setPmc(FLPVAreas.Kind.NOGO, var0, var1, var2, var4, var6, var8);
   }

   public static synchronized void setPmc(FLPVAreas.Kind var0, String var1, String var2, double var3, double var5, double var7, double var9) {
      state().areas.removeIf(var2x -> ofPmc(var2x, var0, var1));
      addPmc(var0, var1, var2, var3, var5, var7, var9);
   }

   public static synchronized int addPmc(FLPVAreas.Kind var0, String var1, String var2, double var3, double var5, double var7, double var9) {
      int var11 = 1;

      while (true) {
         String var12 = pmcId(var0, var1) + (var11 == 1 ? "" : "_" + var11);
         if (state().areas.stream().noneMatch(var1x -> var12.equals(var1x.id))) {
            FLPVAreas.Area var13 = new FLPVAreas.Area();
            var13.id = pmcId(var0, var1) + (var11 == 1 ? "" : "_" + var11);
            var13.kind = var0.name();
            var13.team = "pmc:" + var1;
            var13.dimension = var2;
            var13.minX = Math.min(var3, var7);
            var13.maxX = Math.max(var3, var7);
            var13.minZ = Math.min(var5, var9);
            var13.maxZ = Math.max(var5, var9);
            state().areas.add(var13);
            save();
            return var11;
         }

         var11++;
      }
   }

   private static boolean ofPmc(FLPVAreas.Area var0, FLPVAreas.Kind var1, String var2) {
      return var0.kind() == var1 && ("pmc:" + var2).equals(var0.team);
   }

   public static synchronized List<FLPVAreas.Area> allPmc(FLPVAreas.Kind var0, String var1) {
      return state().areas.stream().filter(var2 -> ofPmc(var2, var0, var1)).toList();
   }

   public static synchronized boolean removePmc(String var0) {
      boolean var1 = state().areas.removeIf(var1x -> ofPmc(var1x, FLPVAreas.Kind.NOGO, var0) || ofPmc(var1x, FLPVAreas.Kind.CHECKPOINT, var0));
      if (var1) {
         save();
      }

      return var1;
   }

   public static synchronized boolean removePmc(FLPVAreas.Kind var0, String var1) {
      boolean var2 = state().areas.removeIf(var2x -> ofPmc(var2x, var0, var1));
      if (var2) {
         save();
      }

      return var2;
   }

   private static void send(ServerPlayer var0, int var1, FLPVAreas.Kind var2, String var3, int var4, int var5) {
      FLPVNetwork.CHANNEL
         .send(
            PacketDistributor.PLAYER.with(() -> var0),
            new FLPVAreaNoticeS2CPacket(
               var1,
               var2 == null ? 0 : (var2 == FLPVAreas.Kind.FACTORY ? 5 : var2.ordinal()),
               "blue".equals(var3) ? 1 : ("red".equals(var3) ? 0 : -1),
               var4,
               var5,
               pmcLabel(var3)
            )
         );
   }

   public static String pmcLabel(String var0) {
      if (var0 != null && var0.startsWith("pmc:")) {
         FLPVOrgs.Org var1 = FLPVOrgs.byId(var0.substring("pmc:".length()));
         String var2 = var1 == null ? "ЧВК" : "ЧВК " + var1.name.toUpperCase(Locale.ROOT);
         return var2.length() > 36 ? var2.substring(0, 36) : var2;
      } else {
         return "";
      }
   }

   public static synchronized int testLeft(UUID var0, long var1) {
      FLPVAreas.Presence var3 = PRESENCE.get(var0);
      return var3 != null && var3.violating
         ? (int)Math.max(0L, var3.total - (Math.round(used().getOrDefault(var0, 0.0) * var3.total * 1000.0) + var1 - var3.last) / 1000L)
         : -1;
   }

   public static synchronized String testKey(UUID var0) {
      FLPVAreas.Presence var1 = PRESENCE.get(var0);
      return var1 == null ? "" : var1.key;
   }

   public static synchronized List<String> testNotices(UUID var0) {
      FLPVAreas.Presence var1 = PRESENCE.get(var0);
      return (List<String>)(var1 == null ? List.of() : new ArrayList<>(var1.notices));
   }

   public static synchronized double[] selection(UUID var0) {
      double[] var1 = SELECTION.get(var0);
      return var1 != null && !Double.isNaN(var1[0]) && !Double.isNaN(var1[2]) ? (double[])var1.clone() : null;
   }

   public static synchronized void forget(ServerPlayer var0) {
      PRESENCE.remove(var0.getUUID());
      saveUsed();
      SELECTION.remove(var0.getUUID());
   }

   private static String parseTeam(String var0) {
      FLPVTeam var1 = FLPVRoleCommands.parseFaction(var0);
      return var1.isPlayable() ? teamId(var1) : null;
   }

   private static String teamLabel(String var0) {
      return "blue".equals(var0) ? FLPVTeam.BLUE.label() : FLPVTeam.RED.label();
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                       "area"
                                    )
                                    .executes(var0x -> help((CommandSourceStack)var0x.getSource())))
                                 .then(
                                    ((LiteralArgumentBuilder)Commands.literal("pos1")
                                          .executes(var0x -> corner((CommandSourceStack)var0x.getSource(), 0, null, null)))
                                       .then(
                                          Commands.argument("x", DoubleArgumentType.doubleArg())
                                             .then(
                                                Commands.argument("z", DoubleArgumentType.doubleArg())
                                                   .executes(
                                                      var0x -> corner(
                                                         (CommandSourceStack)var0x.getSource(),
                                                         0,
                                                         DoubleArgumentType.getDouble(var0x, "x"),
                                                         DoubleArgumentType.getDouble(var0x, "z")
                                                      )
                                                   )
                                             )
                                       )
                                 ))
                              .then(
                                 ((LiteralArgumentBuilder)Commands.literal("pos2")
                                       .executes(var0x -> corner((CommandSourceStack)var0x.getSource(), 2, null, null)))
                                    .then(
                                       Commands.argument("x", DoubleArgumentType.doubleArg())
                                          .then(
                                             Commands.argument("z", DoubleArgumentType.doubleArg())
                                                .executes(
                                                   var0x -> corner(
                                                      (CommandSourceStack)var0x.getSource(),
                                                      2,
                                                      DoubleArgumentType.getDouble(var0x, "x"),
                                                      DoubleArgumentType.getDouble(var0x, "z")
                                                   )
                                                )
                                          )
                                    )
                              ))
                           .then(
                              Commands.literal("add")
                                 .then(
                                    Commands.argument("kind", StringArgumentType.word())
                                       .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(new String[]{"base", "kpp", "nogo", "factory"}, var1))
                                       .then(
                                          ((RequiredArgumentBuilder)Commands.argument("team", StringArgumentType.word())
                                                .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(new String[]{"red", "blue"}, var1))
                                                .executes(
                                                   var0x -> add(
                                                      (CommandSourceStack)var0x.getSource(),
                                                      StringArgumentType.getString(var0x, "kind"),
                                                      StringArgumentType.getString(var0x, "team"),
                                                      null
                                                   )
                                                ))
                                             .then(
                                                Commands.argument("id", StringArgumentType.word())
                                                   .executes(
                                                      var0x -> add(
                                                         (CommandSourceStack)var0x.getSource(),
                                                         StringArgumentType.getString(var0x, "kind"),
                                                         StringArgumentType.getString(var0x, "team"),
                                                         StringArgumentType.getString(var0x, "id")
                                                      )
                                                   )
                                             )
                                       )
                                 )
                           ))
                        .then(
                           Commands.literal("remove")
                              .then(
                                 Commands.argument("id", StringArgumentType.word())
                                    .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(all().stream().map(var0xx -> var0xx.id).toList(), var1))
                                    .executes(var0x -> remove((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "id")))
                              )
                        ))
                     .then(
                        Commands.literal("clear")
                           .then(
                              Commands.argument("kind", StringArgumentType.word())
                                 .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(new String[]{"base", "kpp", "nogo", "factory"}, var1))
                                 .then(
                                    Commands.argument("team", StringArgumentType.word())
                                       .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(new String[]{"red", "blue"}, var1))
                                       .executes(
                                          var0x -> clear(
                                             (CommandSourceStack)var0x.getSource(),
                                             StringArgumentType.getString(var0x, "kind"),
                                             StringArgumentType.getString(var0x, "team")
                                          )
                                       )
                                 )
                           )
                     ))
                  .then(Commands.literal("list").executes(var0x -> list((CommandSourceStack)var0x.getSource()))))
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("raid")
                           .executes(var0x -> raidInfo((CommandSourceStack)var0x.getSource())))
                        .then(Commands.literal("off").executes(var0x -> raidSet((CommandSourceStack)var0x.getSource(), 0, 0, ""))))
                     .then(
                        Commands.argument("percent", IntegerArgumentType.integer(1, 90))
                           .then(
                              Commands.argument("minutes", IntegerArgumentType.integer(1, 720))
                                 .then(
                                    Commands.argument("hours", StringArgumentType.greedyString())
                                       .executes(
                                          var0x -> raidSet(
                                             (CommandSourceStack)var0x.getSource(),
                                             IntegerArgumentType.getInteger(var0x, "percent"),
                                             IntegerArgumentType.getInteger(var0x, "minutes"),
                                             StringArgumentType.getString(var0x, "hours")
                                          )
                                       )
                                 )
                           )
                     )
               ))
            .then(((LiteralArgumentBuilder)Commands.literal("warn").executes(var0x -> {
               ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§6[Зоны] §fОбратный отсчёт: §e" + warnSeconds() + " с"), false);
               return 1;
            })).then(Commands.argument("seconds", IntegerArgumentType.integer(3, 600)).executes(var0x -> {
               setWarnSeconds(IntegerArgumentType.getInteger(var0x, "seconds"));
               ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§a[Зоны] Обратный отсчёт: §e" + warnSeconds() + " с"), true);
               return 1;
            })))
      );
   }

   private static int help(CommandSourceStack var0) {
      var0.sendSuccess(
         () -> Component.literal(
            "§6[Зоны] §fБаза, КПП и непроходимая зона для каждой стороны (red / blue):\n§e/fp area pos1 [x z] §7и §e/fp area pos2 [x z] §7- углы (без чисел берётся ваша позиция)\n§e/fp area add base|kpp|nogo red|blue [id] §7- создать зону по двум углам (база: одна на сторону)\n§e/fp area remove <id> §7| §e/fp area clear base|kpp|nogo red|blue §7| §e/fp area list\n§e/fp area warn [секунды] §7- обратный отсчёт до гибели нарушителя (сейчас"
               + warnSeconds()
               + " с)"
         ),
         false
      );
      return 1;
   }

   private static int corner(CommandSourceStack var0, int var1, Double var2, Double var3) {
      ServerPlayer var4;
      try {
         var4 = var0.getPlayerOrException();
      } catch (Exception var14) {
         if (var2 == null) {
            var0.sendFailure(Component.literal("§c[Зоны] С консоли укажите координаты: /fp area pos1 <x> <z>"));
            return 0;
         }

         var4 = null;
      }

      double var5 = var2 != null ? var2 : var4.getX();
      double var7 = var3 != null ? var3 : var4.getZ();
      UUID var9 = var4 == null ? new UUID(0L, 0L) : var4.getUUID();
      synchronized (FLPVAreas.class) {
         double[] var11 = SELECTION.computeIfAbsent(var9, var0x -> new double[]{Double.NaN, Double.NaN, Double.NaN, Double.NaN});
         var11[var1] = Math.floor(var5);
         var11[var1 + 1] = Math.floor(var7);
      }

      var0.sendSuccess(
         () -> Component.literal(
            "§a[Зоны] Угол "
               + (var1 == 0 ? 1 : 2)
               + ": X "
               + (long)Math.floor(var5)
               + ", Z "
               + (long)Math.floor(var7)
               + (var1 == 0 ? ". Встаньте в противоположный угол: §e/fp area pos2" : ". Теперь: §e/fp area add base|kpp|nogo red|blue")
         ),
         false
      );
      return 1;
   }

   private static int add(CommandSourceStack var0, String var1, String var2, String var3) {
      FLPVAreas.Kind var4 = FLPVAreas.Kind.byCommand(var1);
      String var5 = parseTeam(var2);
      if (var4 != null && var5 != null) {
         String var7 = "minecraft:overworld";

         UUID var6;
         try {
            ServerPlayer var8 = var0.getPlayerOrException();
            var6 = var8.getUUID();
            var7 = var8.level().dimension().location().toString();
         } catch (Exception var23) {
            var6 = new UUID(0L, 0L);
         }

         double[] var25;
         synchronized (FLPVAreas.class) {
            var25 = SELECTION.get(var6);
         }

         if (var25 != null && !Double.isNaN(var25[0]) && !Double.isNaN(var25[2])) {
            double var26 = Math.min(var25[0], var25[2]);
            double var11 = Math.max(var25[0], var25[2]) + 1.0;
            double var13 = Math.min(var25[1], var25[3]);
            double var15 = Math.max(var25[1], var25[3]) + 1.0;
            if (var4 == FLPVAreas.Kind.BASE) {
               MapBase.Team var27 = "blue".equals(var5) ? MapBase.Team.BLUE : MapBase.Team.RED;
               FLPVBases.setCorner(var27, 1, var26, var13);
               FLPVBases.setCorner(var27, 2, var11, var15);
               FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new BasesSyncPacket(FLPVBases.all()));
               var0.sendSuccess(
                  () -> Component.literal(
                     "§a[Зоны] База стороны «"
                        + teamLabel(var5)
                        + "» задана: X "
                        + (long)var26
                        + ".."
                        + (long)var11
                        + ", Z "
                        + (long)var13
                        + ".."
                        + (long)var15
                  ),
                  true
               );
               return 1;
            } else {
               String var17 = var3 != null ? var3.toLowerCase(Locale.ROOT) : var4.command + "_" + var5 + "_" + nextNumber(var4, var5);
               synchronized (FLPVAreas.class) {
                  for (FLPVAreas.Area var20 : all()) {
                     if (var20.id.equalsIgnoreCase(var17)) {
                        var0.sendFailure(Component.literal("§c[Зоны] Зона «" + var17 + "» уже есть: /fp area remove " + var17));
                        return 0;
                     }
                  }

                  FLPVAreas.Area var28 = new FLPVAreas.Area();
                  var28.id = var17;
                  var28.kind = var4.name();
                  var28.team = var5;
                  var28.dimension = var7;
                  var28.minX = var26;
                  var28.maxX = var11;
                  var28.minZ = var13;
                  var28.maxZ = var15;
                  state().areas.add(var28);
                  save();
               }

               var0.sendSuccess(
                  () -> Component.literal(
                     "§a[Зоны] "
                        + var4.title
                        + " стороны «"
                        + teamLabel(var5)
                        + "» создана (§e"
                        + var17
                        + "§a): X "
                        + (long)var26
                        + ".."
                        + (long)var11
                        + ", Z "
                        + (long)var13
                        + ".."
                        + (long)var15
                  ),
                  true
               );
               return 1;
            }
         } else {
            var0.sendFailure(Component.literal("§c[Зоны] Сначала задайте два угла: /fp area pos1 и /fp area pos2."));
            return 0;
         }
      } else {
         var0.sendFailure(Component.literal("§c[Зоны] Вид: base, kpp или nogo. Сторона: red или blue."));
         return 0;
      }
   }

   private static synchronized int nextNumber(FLPVAreas.Kind var0, String var1) {
      int var2 = 1;

      while (true) {
         String var3 = var0.command + "_" + var1 + "_" + var2;
         if (state().areas.stream().noneMatch(var1x -> var3.equalsIgnoreCase(var1x.id))) {
            return var2;
         }

         var2++;
      }
   }

   private static int remove(CommandSourceStack var0, String var1) {
      synchronized (FLPVAreas.class) {
         if (var1.toLowerCase(Locale.ROOT).startsWith("base_")) {
            var0.sendFailure(Component.literal("§c[Зоны] Базу снимает /fp area clear base red|blue."));
            return 0;
         }

         boolean var3 = state().areas.removeIf(var1x -> var1x.id.equalsIgnoreCase(var1));
         if (!var3) {
            var0.sendFailure(Component.literal("§c[Зоны] Зона «" + var1 + "» не найдена (/fp area list)."));
            return 0;
         }

         save();
      }

      var0.sendSuccess(() -> Component.literal("§a[Зоны] Зона «" + var1 + "» удалена."), true);
      return 1;
   }

   private static int clear(CommandSourceStack var0, String var1, String var2) {
      FLPVAreas.Kind var3 = FLPVAreas.Kind.byCommand(var1);
      String var4 = parseTeam(var2);
      if (var3 != null && var4 != null) {
         int var5;
         synchronized (FLPVAreas.class) {
            if (var3 != FLPVAreas.Kind.BASE) {
               int var13 = state().areas.size();
               state().areas.removeIf(var2x -> var2x.kind().equals(var3) && var2x.team.equals(var4));
               var5 = var13 - state().areas.size();
               save();
            } else {
               ArrayList<MapBase> var7 = new ArrayList<>();

               for (MapBase var9 : FLPVBases.all()) {
                  if (!(var9.team() == MapBase.Team.BLUE ? "blue" : "red").equals(var4)) {
                     var7.add(var9);
                  }
               }

               var5 = FLPVBases.all().size() - var7.size();
               FLPVBases.clear();

               for (MapBase var15 : var7) {
                  FLPVBases.setCorner(var15.team(), 1, var15.x1(), var15.z1());
                  FLPVBases.setCorner(var15.team(), 2, var15.x2(), var15.z2());
               }

               FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new BasesSyncPacket(FLPVBases.all()));
            }
         }

         int var12 = var5;
         var0.sendSuccess(() -> Component.literal("§a[Зоны] Снято зон: " + var12 + " (" + var3.title + ", " + teamLabel(var4) + ")."), true);
         return 1;
      } else {
         var0.sendFailure(Component.literal("§c[Зоны] Вид: base, kpp или nogo. Сторона: red или blue."));
         return 0;
      }
   }

   private static int list(CommandSourceStack var0) {
      List<FLPVAreas.Area> var1 = all();
      var0.sendSuccess(() -> Component.literal("§6[Зоны] §fВсего: " + var1.size() + ", отсчёт " + warnSeconds() + " с"), false);

      for (FLPVAreas.Area var3 : var1) {
         var0.sendSuccess(
            () -> Component.literal(
               "§e"
                  + var3.id
                  + " §7- "
                  + var3.kind().title.toLowerCase(Locale.ROOT)
                  + ", "
                  + teamLabel(var3.team)
                  + " §8X "
                  + (long)var3.minX
                  + ".."
                  + (long)var3.maxX
                  + ", Z "
                  + (long)var3.minZ
                  + ".."
                  + (long)var3.maxZ
            ),
            false
         );
      }

      return 1;
   }

   public static final class Area {
      public String id;
      public String kind;
      public String team;
      public String dimension;
      public double minX;
      public double minZ;
      public double maxX;
      public double maxZ;
      public double minY = -64.0;
      public double maxY = 320.0;

      public FLPVAreas.Kind kind() {
         try {
            return FLPVAreas.Kind.valueOf(this.kind);
         } catch (Exception var2) {
            return FLPVAreas.Kind.CHECKPOINT;
         }
      }

      boolean contains(String var1, double var2, double var4, double var6) {
         return this.dimension != null && var1 != null && !this.dimension.equals(var1)
            ? false
            : var2 >= this.minX && var2 <= this.maxX && var6 >= this.minZ && var6 <= this.maxZ && var4 >= this.minY && var4 <= this.maxY;
      }
   }

   public static enum Kind {
      BASE("base", "ЗОНА БАЗЫ", 1),
      CHECKPOINT("kpp", "ЗОНА КПП", 2),
      NOGO("nogo", "НЕПРОХОДИМАЯ ЗОНА", 3),
      FACTORY("factory", "ЗОНА ЗАВОДА", 4);

      public final String command;
      public final String title;
      final int priority;

      private Kind(String var3, String var4, int var5) {
         this.command = var3;
         this.title = var4;
         this.priority = var5;
      }

      public static FLPVAreas.Kind byCommand(String var0) {
         if (var0 == null) {
            return null;
         } else {
            String var1 = var0.toLowerCase(Locale.ROOT);

            for (FLPVAreas.Kind var5 : values()) {
               if (var5.command.equals(var1) || var5.name().toLowerCase(Locale.ROOT).equals(var1)) {
                  return var5;
               }
            }
            return switch (var1) {
               case "кпп" -> CHECKPOINT;
               case "база" -> BASE;
               case "непроходимая", "неп" -> NOGO;
               case "завод", "plant" -> FACTORY;
               default -> null;
            };
         }
      }
   }

   private static final class Presence {
      String key = "";
      boolean ownPmc;
      Set<String> keys = new LinkedHashSet<>();
      boolean violating;
      long last;
      int total;
      long toldAt;
      long bandToldAt;
      int shown = -1;
      final List<String> notices = new ArrayList<>();
   }

   private static final class State {
      int version = 5;
      int warnSeconds = 15;
      int recoverSeconds = 300;
      Integer orgCloserPercent;
      int pmcIntoBluePercent = 15;
      int pmcIntoRedPercent = 15;
      int pmcIntoPmcPercent = 0;
      int ssoIntoPmcPercent = 15;
      int ssoIntoRedPercent = 30;
      int ssoIntoBluePercent = 30;
      List<Integer> raidHours = new ArrayList<>(List.of(14, 18, 22));
      int raidMinutes = 60;
      int raidPercent = 50;
      List<FLPVAreas.Area> areas = new ArrayList<>();
   }

   private static final class UsedFile {
      Map<UUID, Double> used = new HashMap<>();
   }
}
