package com.fpsvo.campaign;

import com.flpv.data.FLPVTeam;
import com.flpv.server.FLPVCapture;
import com.flpv.server.FLPVWipe;
import com.flpv.supplier.FLPVGrid;
import com.fpsvo.FPSVO;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLPaths;

public final class SvoCampaign {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static SvoCampaign.Config cfg;
   private static SvoCampaign.State state;
   private static int ticker;

   private SvoCampaign() {
   }

   private static Path dir() {
      return FMLPaths.CONFIGDIR.get().resolve("fpsvo");
   }

   private static synchronized void ensure() {
      if (cfg == null) {
         try {
            Path var0 = dir().resolve("campaign.json");
            if (Files.exists(var0)) {
               cfg = (SvoCampaign.Config)GSON.fromJson(Files.readString(var0, StandardCharsets.UTF_8), SvoCampaign.Config.class);
            }

            if (cfg == null) {
               cfg = new SvoCampaign.Config();
               Files.createDirectories(dir());
               Files.writeString(var0, GSON.toJson(cfg), StandardCharsets.UTF_8);
            }

            Path var1 = dir().resolve("campaign_state.json");
            if (Files.exists(var1)) {
               state = (SvoCampaign.State)GSON.fromJson(Files.readString(var1, StandardCharsets.UTF_8), SvoCampaign.State.class);
            }
         } catch (Throwable var4) {
            FPSVO.LOGGER.warn("fpsvo: campaign files could not be read: {}", var4.toString());
         }

         if (cfg == null) {
            cfg = new SvoCampaign.Config();
         }

         if (cfg.version < 2) {
            cfg.version = 2;
            cfg.fpExchange = true;

            try {
               Files.createDirectories(dir());
               Files.writeString(dir().resolve("campaign.json"), GSON.toJson(cfg), StandardCharsets.UTF_8);
            } catch (Throwable var3) {
               FPSVO.LOGGER.warn("fpsvo: campaign.json not migrated: {}", var3.toString());
            }
         }

         if (cfg.keyCells == null) {
            cfg.keyCells = new LinkedHashMap<>();
         }

         if (state == null) {
            state = new SvoCampaign.State();
         }

         if (state.log == null) {
            state.log = new ArrayList<>();
         }

         if (cfg.version < 3) {
            cfg.version = 3;
            if (cfg.tallyHour == 23) {
               cfg.tallyHour = 0;
               if (state.lastTallyDay > 0L) {
                  state.lastTallyDay++;
               }
            }

            try {
               Files.createDirectories(dir());
               Files.writeString(dir().resolve("campaign.json"), GSON.toJson(cfg), StandardCharsets.UTF_8);
               save();
            } catch (Throwable var2) {
               FPSVO.LOGGER.warn("fpsvo: campaign.json not migrated: {}", var2.toString());
            }
         }
      }
   }

   private static synchronized void save() {
      try {
         Files.createDirectories(dir());
         Files.writeString(dir().resolve("campaign_state.json"), GSON.toJson(state), StandardCharsets.UTF_8);
      } catch (Throwable var1) {
         FPSVO.LOGGER.warn("fpsvo: campaign state not saved: {}", var1.toString());
      }
   }

   public static synchronized boolean fpExchange() {
      ensure();
      return cfg.fpExchange;
   }

   private static String name(FLPVTeam var0) {
      return var0 == FLPVTeam.RED ? "РФ" : (var0 == FLPVTeam.BLUE ? "НАТО" : "никто");
   }

   private static int factor(long var0) {
      return SvoPhases.phaseOf(SvoPhases.wipeDay(var0)) >= Math.max(4, SvoPhases.config().phaseDays.length - 1) ? Math.max(1, cfg.phase4Factor) : 1;
   }

   private static void note(String var0) {
      state.log.add(LocalDate.now(FLPVCapture.MOSCOW) + " " + var0);

      while (state.log.size() > 60) {
         state.log.remove(0);
      }
   }

   private static void say(MinecraftServer var0, String var1) {
      if (var0 != null) {
         MutableComponent var2 = Component.literal("[Кампания] " + var1).withStyle(ChatFormatting.GOLD);

         for (ServerPlayer var4 : var0.getPlayerList().getPlayers()) {
            var4.sendSystemMessage(var2);
         }
      }
   }

   private static void resync(MinecraftServer var0) {
      if (var0 != null) {
         for (ServerPlayer var2 : var0.getPlayerList().getPlayers()) {
            FLPVWipe.sendTo(var2);
         }
      }
   }

   public static synchronized String barNote(String var0) {
      try {
         ensure();
         long var1 = System.currentTimeMillis();
         int var3 = SvoPhases.wipeDay(var1);
         if (cfg.enabled && cfg.barNote && var3 > 0 && state.wipeStart == FLPVWipe.snapshot().startMs()) {
            int var4 = SvoPhases.phaseOf(var3);
            String var5 = "День "
               + var3
               + " · фаза "
               + var4
               + " «"
               + SvoPhases.phaseName(var4)
               + "» · РФ "
               + (int)state.red
               + " : "
               + (int)state.blue
               + " НАТО";
            String var6 = var0 != null && !var0.isBlank() ? var5 + " · " + var0 : var5;
            return var6.length() > 90 ? var6.substring(0, 90) : var6;
         } else {
            return var0;
         }
      } catch (Throwable var7) {
         return var0;
      }
   }

   public static synchronized void onBattleWon(MinecraftServer var0, FLPVTeam var1, String var2) {
      try {
         ensure();
         long var3 = System.currentTimeMillis();
         if (!cfg.enabled || var1 == null || !var1.isPlayable() || SvoPhases.wipeDay(var3) <= 0) {
            return;
         }

         int var5 = cfg.battleWin * factor(var3);
         add(var1, var5);
         note("бой за " + var2 + ": " + name(var1) + " +" + var5);
         save();
         say(var0, name(var1) + " +" + var5 + " за победу в бою за квадрат " + var2 + ". Счёт: РФ " + (int)state.red + " : " + (int)state.blue + " НАТО");
         resync(var0);
      } catch (Throwable var6) {
         FPSVO.LOGGER.warn("fpsvo: campaign battle hook failed: {}", var6.toString());
      }
   }

   private static void add(FLPVTeam var0, double var1) {
      if (var0 == FLPVTeam.RED) {
         state.red = Math.max(0.0, state.red + var1);
      } else if (var0 == FLPVTeam.BLUE) {
         state.blue = Math.max(0.0, state.blue + var1);
      }
   }

   private static int[] tally(MinecraftServer var0, long var1) {
      int var3 = factor(var1);
      int var4 = 0;
      int var5 = 0;

      for (int var6 = 0; var6 < FLPVGrid.columns(); var6++) {
         for (int var7 = 0; var7 < FLPVGrid.rows(); var7++) {
            FLPVGrid.Cell var8 = new FLPVGrid.Cell(var6, var7);
            FLPVTeam var9 = FLPVGrid.ownerOf(var8);
            if (var9 != null && var9.isPlayable() && !FLPVCapture.isBaseCell(var8.code())) {
               int var10 = cfg.keyCells.getOrDefault(var8.code(), cfg.perSquare) * var3;
               if (var9 == FLPVTeam.RED) {
                  var4 += var10;
               } else {
                  var5 += var10;
               }
            }
         }
      }

      add(FLPVTeam.RED, var4);
      add(FLPVTeam.BLUE, var5);
      note("итог дня " + SvoPhases.wipeDay(var1) + ": РФ +" + var4 + ", НАТО +" + var5);
      save();
      say(
         var0,
         "Итог дня "
            + SvoPhases.wipeDay(var1)
            + " за удержанные квадраты: РФ +"
            + var4
            + ", НАТО +"
            + var5
            + ". Счёт: РФ "
            + (int)state.red
            + " : "
            + (int)state.blue
            + " НАТО"
      );
      resync(var0);
      return new int[]{var4, var5};
   }

   private static boolean fightGoes(long var0) {
      FLPVCapture.Phase var2 = FLPVCapture.phase(var0);
      return var2.fighting() || var2 == FLPVCapture.Phase.OVER;
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++ticker % 200 == 0) {
         MinecraftServer var1 = var0.getServer();
         synchronized (SvoCampaign.class) {
            ensure();
            if (cfg.enabled) {
               FLPVWipe.Snapshot var3 = FLPVWipe.snapshot();
               long var4 = System.currentTimeMillis();
               if (var3.active()) {
                  if (state.wipeStart != var3.startMs() && var4 >= var3.startMs() && var4 < var3.endMs()) {
                     state = new SvoCampaign.State();
                     state.wipeStart = var3.startMs();
                     note("новый вайп, счёт обнулён");
                     save();
                     resync(var1);
                  }

                  if (state.wipeStart == var3.startMs()) {
                     if (var4 >= var3.endMs()) {
                        if (!state.finished) {
                           state.finished = true;
                           FLPVTeam var11 = state.red > state.blue ? FLPVTeam.RED : (state.blue > state.red ? FLPVTeam.BLUE : FLPVTeam.NONE);
                           state.result = var11.isPlayable()
                              ? "Кампанию выиграла сторона "
                                 + name(var11)
                                 + " со счётом "
                                 + (int)Math.max(state.red, state.blue)
                                 + " : "
                                 + (int)Math.min(state.red, state.blue)
                              : "Кампания закончилась вничью: " + (int)state.red + " : " + (int)state.blue;
                           note(state.result);
                           save();
                           say(var1, state.result);
                        }
                     } else {
                        ZonedDateTime var6 = Instant.ofEpochMilli(var4).atZone(FLPVCapture.MOSCOW);
                        long var7 = var6.toLocalDate().toEpochDay();
                        if (var6.getHour() >= cfg.tallyHour && var7 > state.lastTallyDay && !fightGoes(var4)) {
                           state.lastTallyDay = var7;
                           tally(var1, var4 - 3600000L);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onCommands(RegisterCommandsEvent var0) {
      LiteralArgumentBuilder var1 = (LiteralArgumentBuilder)Commands.literal("campaign")
         .executes(
            var0x -> {
               synchronized (SvoCampaign.class) {
                  ensure();
                  long var2 = System.currentTimeMillis();
                  int var4 = SvoPhases.wipeDay(var2);
                  int var5x = SvoPhases.phaseOf(var4);
                  String var6x = var4 <= 0 ? "Вайп не идёт" : "День " + var4 + ", фаза " + var5x + " «" + SvoPhases.phaseName(var5x) + "»";
                  ((CommandSourceStack)var0x.getSource())
                     .sendSuccess(
                        () -> Component.literal(
                           "Кампания: "
                              + var6x
                              + ". Счёт РФ "
                              + (int)state.red
                              + " : "
                              + (int)state.blue
                              + " НАТО."
                              + (state.result.isBlank() ? "" : " " + state.result)
                        ),
                        false
                     );
                  int var7 = Math.max(0, state.log.size() - 6);

                  for (String var9 : state.log.subList(var7, state.log.size())) {
                     ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("  " + var9).withStyle(ChatFormatting.GRAY), false);
                  }

                  return 1;
               }
            }
         );

      for (String var5 : new String[]{"rf", "nato"}) {
         FLPVTeam var6 = var5.equals("rf") ? FLPVTeam.RED : FLPVTeam.BLUE;
         var1.then(
            Commands.literal("add")
               .then(
                  Commands.literal(var5)
                     .then(
                        Commands.argument("points", IntegerArgumentType.integer(-10000, 10000))
                           .executes(
                              var1x -> {
                                 int var2 = IntegerArgumentType.getInteger(var1x, "points");
                                 synchronized (SvoCampaign.class) {
                                    ensure();
                                    add(var6, var2);
                                    note(
                                       "оператор "
                                          + ((CommandSourceStack)var1x.getSource()).getTextName()
                                          + ": "
                                          + name(var6)
                                          + " "
                                          + (var2 >= 0 ? "+" : "")
                                          + var2
                                    );
                                    save();
                                 }

                                 resync(((CommandSourceStack)var1x.getSource()).getServer());
                                 ((CommandSourceStack)var1x.getSource())
                                    .sendSuccess(() -> Component.literal("Кампания: " + name(var6) + " " + (var2 >= 0 ? "+" : "") + var2), true);
                                 return 1;
                              }
                           )
                     )
               )
         );
      }

      var1.then(
         Commands.literal("tally")
            .executes(
               var0x -> {
                  int[] var1x;
                  synchronized (SvoCampaign.class) {
                     ensure();
                     var1x = tally(((CommandSourceStack)var0x.getSource()).getServer(), System.currentTimeMillis());
                  }

                  ((CommandSourceStack)var0x.getSource())
                     .sendSuccess(() -> Component.literal("Кампания: подсчёт квадратов выполнен, РФ +" + var1x[0] + ", НАТО +" + var1x[1]), true);
                  return 1;
               }
            )
      );
      var1.then(Commands.literal("reset").executes(var0x -> {
         synchronized (SvoCampaign.class) {
            ensure();
            long var2 = FLPVWipe.snapshot().startMs();
            state = new SvoCampaign.State();
            state.wipeStart = var2;
            note("оператор " + ((CommandSourceStack)var0x.getSource()).getTextName() + " обнулил счёт");
            save();
         }

         resync(((CommandSourceStack)var0x.getSource()).getServer());
         ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("Кампания: счёт обнулён"), true);
         return 1;
      }));
      var1.then(Commands.literal("reload").executes(var0x -> {
         synchronized (SvoCampaign.class) {
            cfg = null;
            ensure();
         }

         SvoPhases.reload();
         SvoTree.reload();
         ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("Кампания, фазы и дерево техники: настройки перечитаны"), true);
         return 1;
      }));
      var0.getDispatcher().register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("svo").requires(var0x -> var0x.hasPermission(2))).then(var1));
   }

   public static final class Config {
      public int version = 3;
      public boolean enabled = true;
      public int battleWin = 3;
      public int perSquare = 1;
      public Map<String, Integer> keyCells = new LinkedHashMap<>();
      public int tallyHour = 0;
      public int phase4Factor = 2;
      public boolean barNote = true;
      public boolean fpExchange = true;
   }

   private static final class State {
      long wipeStart;
      double red;
      double blue;
      long lastTallyDay;
      boolean finished;
      String result = "";
      List<String> log = new ArrayList<>();
   }
}
