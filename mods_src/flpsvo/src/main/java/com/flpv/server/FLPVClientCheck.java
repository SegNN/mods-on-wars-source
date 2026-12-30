package com.flpv.server;

import com.flpv.apps.FLPVJson;
import com.flpv.server.admin.FLPVSuspicion;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVClientCheck {
   private static FLPVClientCheck.Config config = new FLPVClientCheck.Config();
   private static FLPVClientCheck.Store store = new FLPVClientCheck.Store();
   private static boolean loaded;
   private static final Map<UUID, Long> WAITING = new ConcurrentHashMap<>();
   private static final Map<UUID, String> HASH_OF = new ConcurrentHashMap<>();
   private static long testNow = -1L;

   private FLPVClientCheck() {
   }

   private static long now() {
      return testNow >= 0L ? testNow : System.currentTimeMillis();
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         FLPVClientCheck.Config var0 = FLPVJson.read(FLPVJson.dir().resolve("client_check.json"), FLPVClientCheck.Config.class);
         if (var0 != null) {
            config = var0;
            if (config.allowedHashes == null) {
               config.allowedHashes = new ArrayList<>();
            }

            if (config.bannedMods == null) {
               config.bannedMods = new ArrayList<>();
            }

            if (config.mode == null) {
               config.mode = "log";
            }
         } else {
            FLPVJson.write(FLPVJson.dir().resolve("client_check.json"), config, true);
         }

         FLPVClientCheck.Store var1 = FLPVJson.read(FLPVJson.dir().resolve("client_hashes.json"), FLPVClientCheck.Store.class);
         if (var1 != null && var1.hashes != null) {
            store = var1;
         }
      }
   }

   public static synchronized FLPVClientCheck.Config config() {
      ensureLoaded();
      return config;
   }

   private static synchronized void saveConfig() {
      FLPVJson.write(FLPVJson.dir().resolve("client_check.json"), config, true);
   }

   private static synchronized void saveStore() {
      FLPVJson.write(FLPVJson.dir().resolve("client_hashes.json"), store, true);
   }

   private static boolean kick() {
      return "kick".equalsIgnoreCase(config().mode);
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         WAITING.put(var1.getUUID(), now());
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      UUID var1 = var0.getEntity().getUUID();
      WAITING.remove(var1);
      HASH_OF.remove(var1);
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && !WAITING.isEmpty()) {
         if (var0.getServer().getTickCount() % 40 == 0) {
            FLPVClientCheck.Config var1 = config();
            if (var1.requireReport) {
               long var2 = now();

               for (Entry var5 : new ArrayList<>(WAITING.entrySet())) {
                  if (var2 - (Long)var5.getValue() >= var1.graceSeconds * 1000L) {
                     ServerPlayer var6 = var0.getServer().getPlayerList().getPlayer((UUID)var5.getKey());
                     WAITING.remove(var5.getKey());
                     if (var6 != null) {
                        noReport(var6);
                     }
                  }
               }
            }
         }
      }
   }

   static void noReport(ServerPlayer var0) {
      FLPVSuspicion.report(var0, "клиент", "клиент не прислал отчёт", "старый или чужой клиент");
      if (kick() && !var0.hasPermissions(2)) {
         var0.connection.disconnect(Component.literal("§cНужен клиент мода FLPV актуальной версии: обновите сборку."));
      }
   }

   public static void onReport(ServerPlayer var0, String var1, List<String> var2) {
      WAITING.remove(var0.getUUID());
      FLPVClientCheck.Config var3 = config();
      String var4 = var1 == null ? "" : var1.trim().toLowerCase(Locale.ROOT);
      if (var4.length() > 64) {
         var4 = var4.substring(0, 64);
      }

      HASH_OF.put(var0.getUUID(), var4);
      synchronized (FLPVClientCheck.class) {
         FLPVClientCheck.Seen var6 = store.hashes.computeIfAbsent(var4.isEmpty() ? "?" : var4, var0x -> new FLPVClientCheck.Seen());
         var6.count++;
         var6.lastPlayer = var0.getGameProfile().getName();
         var6.lastTime = now();

         while (store.hashes.size() > 200) {
            store.hashes.remove(store.hashes.keySet().iterator().next());
         }
      }

      saveStore();
      String var9 = bannedModOf(var3, var2);
      if (var9 != null) {
         FLPVSuspicion.report(var0, "клиент", "запрещённый мод", var9);
         if (kick() && !var0.hasPermissions(2)) {
            var0.connection.disconnect(Component.literal("§cЗапрещённый мод: " + var9));
            return;
         }
      }

      if (!hashAllowed(var3, var4)) {
         FLPVSuspicion.report(var0, "клиент", "чужой jar мода", var4.isEmpty() ? "без хэша" : var4.substring(0, Math.min(16, var4.length())));
         if (kick() && !var0.hasPermissions(2)) {
            var0.connection.disconnect(Component.literal("§cЭтот jar мода не разрешён на сервере: скачайте актуальную сборку."));
         }
      }
   }

   public static String bannedModOf(FLPVClientCheck.Config var0, List<String> var1) {
      if (var1 == null) {
         return null;
      } else {
         for (String var3 : var1) {
            String var4 = var3.contains("@") ? var3.substring(0, var3.indexOf(64)) : var3;

            for (String var6 : var0.bannedMods) {
               if (!var6.isBlank() && var4.equalsIgnoreCase(var6.trim())) {
                  return var4;
               }
            }
         }

         return null;
      }
   }

   public static boolean hashAllowed(FLPVClientCheck.Config var0, String var1) {
      if (var0.allowedHashes != null && !var0.allowedHashes.isEmpty()) {
         if (var1 != null && !var1.isEmpty()) {
            for (String var3 : var0.allowedHashes) {
               String var4 = var3 == null ? "" : var3.trim().toLowerCase(Locale.ROOT);
               if (var4.length() >= 8 && var1.startsWith(var4)) {
                  return true;
               }
            }

            return false;
         } else {
            return false;
         }
      } else {
         return true;
      }
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("clientcheck")
                     .then(Commands.literal("list").executes(var0x -> list((CommandSourceStack)var0x.getSource()))))
                  .then(
                     Commands.literal("mode")
                        .then(
                           Commands.argument("mode", StringArgumentType.word())
                              .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(List.of("log", "kick"), var1))
                              .executes(var0x -> mode((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "mode")))
                        )
                  ))
               .then(
                  Commands.literal("allow")
                     .then(
                        Commands.argument("hash", StringArgumentType.word())
                           .executes(var0x -> allow((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "hash"), true))
                     )
               ))
            .then(
               Commands.literal("forget")
                  .then(
                     Commands.argument("hash", StringArgumentType.word())
                        .executes(var0x -> allow((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "hash"), false))
                  )
            )
      );
   }

   private static int list(CommandSourceStack var0) {
      FLPVClientCheck.Config var1 = config();
      var0.sendSuccess(
         () -> Component.literal(
            "§6Сверка клиента: режим §f"
               + var1.mode
               + "§6, разрешённых хэшей "
               + var1.allowedHashes.size()
               + (var1.allowedHashes.isEmpty() ? " (пусто = любой jar)" : "")
               + ", запрещённых модов "
               + var1.bannedMods.size()
         ),
         false
      );
      synchronized (FLPVClientCheck.class) {
         for (Entry var4 : store.hashes.entrySet()) {
            String var5 = (String)var4.getKey();
            boolean var6 = var1.allowedHashes.isEmpty() || hashAllowed(var1, var5);
            FLPVClientCheck.Seen var7 = (FLPVClientCheck.Seen)var4.getValue();
            var0.sendSuccess(
               () -> Component.literal(
                  (var6 ? "§a" : "§c") + var5.substring(0, Math.min(16, var5.length())) + " §7× " + var7.count + ", последний " + var7.lastPlayer
               ),
               false
            );
         }
      }

      var0.sendSuccess(() -> Component.literal("§7/fp clientcheck allow <хэш или его начало от 8 знаков> · forget <хэш> · mode log|kick"), false);
      return 1;
   }

   private static int mode(CommandSourceStack var0, String var1) {
      if (!"log".equalsIgnoreCase(var1) && !"kick".equalsIgnoreCase(var1)) {
         var0.sendFailure(Component.literal("mode: log или kick"));
         return 0;
      } else {
         config().mode = var1.toLowerCase(Locale.ROOT);
         saveConfig();
         var0.sendSuccess(
            () -> Component.literal("§aСверка клиента: режим " + config().mode + (kick() ? " §c(нарушители будут отключены)" : " (только журнал подозрений)")),
            true
         );
         return 1;
      }
   }

   private static int allow(CommandSourceStack var0, String var1, boolean var2) {
      String var3 = var1.trim().toLowerCase(Locale.ROOT);
      if (var3.length() < 8) {
         var0.sendFailure(Component.literal("Хэш слишком короткий: нужно 8 знаков или больше"));
         return 0;
      } else {
         FLPVClientCheck.Config var4 = config();
         String var5 = var3;
         synchronized (FLPVClientCheck.class) {
            for (String var8 : store.hashes.keySet()) {
               if (var8.startsWith(var3)) {
                  var5 = var8;
               }
            }
         }

         if (var2) {
            if (!var4.allowedHashes.contains(var5)) {
               var4.allowedHashes.add(var5);
            }
         } else {
            String var11 = var5;
            var4.allowedHashes.removeIf(var1x -> var1x.equalsIgnoreCase(var11) || var11.startsWith(var1x.toLowerCase(Locale.ROOT)));
         }

         saveConfig();
         String var12 = var5.substring(0, Math.min(16, var5.length()));
         var0.sendSuccess(
            () -> Component.literal((var2 ? "§aРазрешён jar " : "§eУбран из разрешённых ") + var12 + " §7(всего разрешено " + var4.allowedHashes.size() + ")"),
            true
         );
         return 1;
      }
   }

   public static synchronized void resetForTests(FLPVClientCheck.Config var0, long var1) {
      loaded = true;
      config = var0 == null ? new FLPVClientCheck.Config() : var0;
      store = new FLPVClientCheck.Store();
      WAITING.clear();
      HASH_OF.clear();
      testNow = var1;
   }

   public static boolean waitingFor(UUID var0) {
      return WAITING.containsKey(var0);
   }

   public static final class Config {
      public String mode = "log";
      public List<String> allowedHashes = new ArrayList<>();
      public List<String> bannedMods = new ArrayList<>(
         List.of(
            "xray",
            "forgehax",
            "liquidbounce",
            "rusherhack",
            "meteor-client",
            "wurst",
            "aristois",
            "impact",
            "futureclient",
            "nodus",
            "huzuni",
            "kamiblue",
            "lambda",
            "salhack"
         )
      );
      public boolean requireReport = true;
      public int graceSeconds = 60;
   }

   public static final class Seen {
      public int count;
      public String lastPlayer = "";
      public long lastTime;
   }

   private static final class Store {
      Map<String, FLPVClientCheck.Seen> hashes = new LinkedHashMap<>();
   }
}
