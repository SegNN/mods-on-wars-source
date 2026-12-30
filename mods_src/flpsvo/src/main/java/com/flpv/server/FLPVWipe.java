package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVWipeSyncS2CPacket;
import com.flpv.server.admin.FLPVActionLog;
import com.fpsvo.campaign.SvoCampaign;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVWipe {
   public static final int DEFAULT_DAYS = 35;
   public static final int MAX_DAYS = 365;
   public static final long DAY_MS = 86400000L;
   public static final int MAX_LABEL = 24;
   public static final int MAX_NOTE = 90;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", Locale.ROOT);
   private static FLPVWipe.FileState state = new FLPVWipe.FileState();
   private static boolean loaded = false;

   private FLPVWipe() {
   }

   private static Path file() {
      return FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("wipe.json");
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;

         try {
            Path var0 = file();
            Files.createDirectories(var0.getParent());
            if (!Files.exists(var0)) {
               return;
            }

            try (BufferedReader var1 = Files.newBufferedReader(var0, StandardCharsets.UTF_8)) {
               FLPVWipe.FileState var2 = (FLPVWipe.FileState)GSON.fromJson(var1, FLPVWipe.FileState.class);
               if (var2 != null) {
                  var2.durationDays = Math.max(1, Math.min(365, var2.durationDays));
                  var2.label = clean(var2.label, 24, "ВАЙП");
                  var2.note = clean(var2.note, 90, "");
                  state = var2;
               }
            }
         } catch (Exception var6) {
            FLPV.LOGGER.error("Failed to load wipe.json", var6);
         }
      }
   }

   private static synchronized void save() {
      try {
         Path var0 = file();
         Files.createDirectories(var0.getParent());
         Path var1 = var0.resolveSibling("wipe.json.tmp");

         try (BufferedWriter var2 = Files.newBufferedWriter(var1, StandardCharsets.UTF_8)) {
            GSON.toJson(state, var2);
         }

         Files.move(var1, var0, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      } catch (Exception var7) {
         FLPV.LOGGER.error("Failed to save wipe.json", var7);
      }
   }

   private static String clean(String var0, int var1, String var2) {
      if (var0 == null) {
         return var2;
      } else {
         String var3 = var0.replace('\n', ' ').replace('\r', ' ').replaceAll("§.?", "").replaceAll(" {2,}", " ").trim();
         if (var3.length() > var1) {
            var3 = var3.substring(0, var1).trim();
         }

         return var3.isEmpty() ? var2 : var3;
      }
   }

   public static boolean running(long var0) {
      FLPVWipe.Snapshot var2 = snapshot();
      return var2.active() && var0 >= var2.startMs() && var0 < var2.endMs();
   }

   public static boolean running() {
      return running(System.currentTimeMillis());
   }

   public static boolean firstHours(int var0, long var1) {
      FLPVWipe.Snapshot var3 = snapshot();
      return running(var1) && var1 < var3.startMs() + Math.max(1, var0) * 3600000L;
   }

   public static synchronized FLPVWipe.Snapshot snapshot() {
      ensureLoaded();
      long var0 = state.startMs + state.durationDays * 86400000L;
      return new FLPVWipe.Snapshot(state.active, state.startMs, var0, state.label, state.note);
   }

   public static synchronized void start(int var0, long var1) {
      ensureLoaded();
      state.active = true;
      state.startMs = var1;
      state.durationDays = Math.max(1, Math.min(365, var0));
      changed();
   }

   public static synchronized void setStart(long var0) {
      ensureLoaded();
      state.active = true;
      state.startMs = var0;
      changed();
   }

   public static synchronized void setDuration(int var0) {
      ensureLoaded();
      state.durationDays = Math.max(1, Math.min(365, var0));
      changed();
   }

   public static synchronized void setLabel(String var0) {
      ensureLoaded();
      state.label = clean(var0, 24, "ВАЙП");
      changed();
   }

   public static synchronized void setNote(String var0) {
      ensureLoaded();
      state.note = clean(var0, 90, "");
      changed();
   }

   public static synchronized void stop() {
      ensureLoaded();
      state.active = false;
      changed();
   }

   private static void changed() {
      save();
      MinecraftServer var0 = ServerLifecycleHooks.getCurrentServer();
      if (var0 != null) {
         for (ServerPlayer var2 : var0.getPlayerList().getPlayers()) {
            sendTo(var2);
         }
      }
   }

   public static void sendTo(ServerPlayer var0) {
      FLPVWipe.Snapshot var1 = snapshot();
      FLPVNetwork.CHANNEL
         .send(
            PacketDistributor.PLAYER.with(() -> var0),
            new FLPVWipeSyncS2CPacket(var1.active(), var1.startMs(), var1.endMs(), System.currentTimeMillis(), var1.label(), SvoCampaign.barNote(var1.note()))
         );
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         sendTo(var1);
      }
   }

   private static long parseLocal(String var0, String var1) throws DateTimeParseException {
      String var2 = var1 != null && !var1.isBlank() ? var1 : "00:00";
      return LocalDateTime.parse(var0 + " " + var2, DATE_TIME).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
   }

   private static String describe() {
      FLPVWipe.Snapshot var0 = snapshot();
      if (!var0.active()) {
         return "§e[Вайп] Панель выключена. Запуск: /wipe start [дней]";
      } else {
         long var1 = (var0.endMs() - var0.startMs()) / 86400000L;
         String var3 = Instant.ofEpochMilli(var0.startMs()).atZone(ZoneId.systemDefault()).format(DATE_TIME);
         String var4 = Instant.ofEpochMilli(var0.endMs()).atZone(ZoneId.systemDefault()).format(DATE_TIME);
         return "§a[Вайп] «"
            + var0.label()
            + "»: "
            + var3
            + " — "
            + var4
            + " ("
            + var1
            + " дн.)"
            + (var0.note().isEmpty() ? "" : ", пояснение: «" + var0.note() + "»");
      }
   }

   private static int reply(CommandSourceStack var0, String var1, boolean var2, String var3) {
      var0.sendSuccess(() -> Component.literal(var1), var2);
      if (var2) {
         String var4 = var0.getTextName();
         FLPVActionLog.log(var4, "Вайп", var3, describeShort());
      }

      return 1;
   }

   private static String describeShort() {
      FLPVWipe.Snapshot var0 = snapshot();
      return var0.active() ? var0.startMs() + " +" + (var0.endMs() - var0.startMs()) / 86400000L + "д" : "выключен";
   }

   public static void register(CommandDispatcher<CommandSourceStack> var0) {
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                       "wipe"
                                    )
                                    .requires(var0x -> var0x.hasPermission(2)))
                                 .executes(var0x -> reply((CommandSourceStack)var0x.getSource(), describe(), false, "")))
                              .then(Commands.literal("info").executes(var0x -> reply((CommandSourceStack)var0x.getSource(), describe(), false, ""))))
                           .then(((LiteralArgumentBuilder)Commands.literal("start").executes(var0x -> {
                              start(35, System.currentTimeMillis());
                              return reply((CommandSourceStack)var0x.getSource(), describe(), true, "запуск");
                           })).then(Commands.argument("days", IntegerArgumentType.integer(1, 365)).executes(var0x -> {
                              start(IntegerArgumentType.getInteger(var0x, "days"), System.currentTimeMillis());
                              return reply((CommandSourceStack)var0x.getSource(), describe(), true, "запуск");
                           }))))
                        .then(
                           Commands.literal("setstart")
                              .then(
                                 ((RequiredArgumentBuilder)Commands.argument("date", StringArgumentType.word())
                                       .executes(
                                          var0x -> setStartCommand((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "date"), null)
                                       ))
                                    .then(
                                       Commands.argument("time", StringArgumentType.greedyString())
                                          .executes(
                                             var0x -> setStartCommand(
                                                (CommandSourceStack)var0x.getSource(),
                                                StringArgumentType.getString(var0x, "date"),
                                                StringArgumentType.getString(var0x, "time")
                                             )
                                          )
                                    )
                              )
                        ))
                     .then(Commands.literal("duration").then(Commands.argument("days", IntegerArgumentType.integer(1, 365)).executes(var0x -> {
                        setDuration(IntegerArgumentType.getInteger(var0x, "days"));
                        return reply((CommandSourceStack)var0x.getSource(), describe(), true, "длительность");
                     }))))
                  .then(Commands.literal("label").then(Commands.argument("text", StringArgumentType.greedyString()).executes(var0x -> {
                     setLabel(StringArgumentType.getString(var0x, "text"));
                     return reply((CommandSourceStack)var0x.getSource(), describe(), true, "название");
                  }))))
               .then(((LiteralArgumentBuilder)Commands.literal("note").then(Commands.literal("clear").executes(var0x -> {
                  setNote("");
                  return reply((CommandSourceStack)var0x.getSource(), "§a[Вайп] Пояснение убрано.", true, "пояснение убрано");
               }))).then(Commands.argument("text", StringArgumentType.greedyString()).executes(var0x -> {
                  setNote(StringArgumentType.getString(var0x, "text"));
                  return reply((CommandSourceStack)var0x.getSource(), describe(), true, "пояснение");
               }))))
            .then(Commands.literal("stop").executes(var0x -> {
               stop();
               return reply((CommandSourceStack)var0x.getSource(), "§e[Вайп] Панель выключена.", true, "остановлен");
            }))
      );
   }

   public static void registerLaunch(CommandDispatcher<CommandSourceStack> var0) {
      LiteralArgumentBuilder var1 = (LiteralArgumentBuilder)Commands.literal("wipe").requires(var0x -> var0x.hasPermission(2));
      FLPVWipeLaunch.attach(var1);
      var0.register(var1);
   }

   private static int setStartCommand(CommandSourceStack var0, String var1, String var2) {
      try {
         setStart(parseLocal(var1, var2));
      } catch (DateTimeParseException var4) {
         var0.sendFailure(Component.literal("§c[Вайп] Формат: /wipe setstart ДД.ММ.ГГГГ [ЧЧ:ММ], например 15.10.2026 18:00"));
         return 0;
      }

      return reply(var0, describe(), true, "начало");
   }

   private static final class FileState {
      boolean active = false;
      long startMs = 0L;
      int durationDays = 35;
      String label = "ВАЙП";
      String note = "";
   }

   public record Snapshot(boolean active, long startMs, long endMs, String label, String note) {
   }
}
