package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.apps.FLPVMessenger;
import com.flpv.apps.FLPVPlayerIds;
import com.flpv.server.admin.FLPVVanish;
import com.flpv.server.combat.FLPVFriendlyFire;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVIgnore {
   private static final String TAG = "§6[Игнор] §f";
   private static final String FILE = "ignore.json";
   private static final int LIMIT = 100;
   private static final List<String> ROOTS = List.of("ignore", "игнор");
   private static final Map<UUID, Map<UUID, String>> BY = new ConcurrentHashMap<>();
   private static volatile boolean loaded;

   private FLPVIgnore() {
   }

   public static boolean hides(UUID var0, UUID var1) {
      if (!loaded) {
         load();
      }

      Map var2 = BY.get(var0);
      return var2 != null && var1 != null && var2.containsKey(var1);
   }

   private static synchronized void load() {
      if (!loaded) {
         try {
            FLPVIgnore.Saved var0 = FLPVJson.read(FLPVJson.dir().resolve("ignore.json"), FLPVIgnore.Saved.class);
            if (var0 != null && var0.players != null) {
               var0.players.forEach((var0x, var1x) -> {
                  ConcurrentHashMap var2 = new ConcurrentHashMap();
                  if (var1x != null) {
                     var1x.forEach((var1xx, var2x) -> var2.put(UUID.fromString(var1xx), var2x == null ? "?" : var2x));
                  }

                  if (!var2.isEmpty()) {
                     BY.put(UUID.fromString(var0x), var2);
                  }
               });
            }
         } catch (Exception var1) {
            FLPV.LOGGER.error("[FLPV] ignore.json was not read", var1);
         }

         loaded = true;
      }
   }

   private static synchronized void save() {
      FLPVIgnore.Saved var0 = new FLPVIgnore.Saved();
      BY.forEach((var1, var2) -> {
         TreeMap var3 = new TreeMap();
         var2.forEach((var1x, var2x) -> var3.put(var1x.toString(), var2x));
         if (!var3.isEmpty()) {
            var0.players.put(var1.toString(), var3);
         }
      });
      FLPVJson.write(FLPVJson.dir().resolve("ignore.json"), var0, true);
   }

   public static String set(ServerPlayer var0, UUID var1, String var2, boolean var3) {
      if (!loaded) {
         load();
      }

      Map var4 = BY.computeIfAbsent(var0.getUUID(), var0x -> new ConcurrentHashMap<>());
      if (var3) {
         if (var4.size() >= 100) {
            return "§cВ списке уже 100 человек. Уберите кого-нибудь: /ignore <ник>.";
         }

         var4.put(var1, var2);
      } else {
         var4.remove(var1);
         if (var4.isEmpty()) {
            BY.remove(var0.getUUID());
         }
      }

      save();
      FLPVMessenger.ignore(var0, var1, var2, var3);
      return var3
         ? "§e" + var2 + "§f заглушён: вы не видите его чат и сообщения, не слышите голос и рацию. Вернуть: §e/ignore " + var2
         : "§e" + var2 + "§f снова слышен.";
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onCommands(RegisterCommandsEvent var0) {
      for (String var2 : ROOTS) {
         var0.getDispatcher()
            .register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(var2).executes(var0x -> list((CommandSourceStack)var0x.getSource())))
                  .then(Commands.argument("nick", StringArgumentType.greedyString()).suggests((var0x, var1) -> {
                     String var2x = var1.getRemaining().toLowerCase(Locale.ROOT);
                     if ("list".startsWith(var2x)) {
                        var1.suggest("list");
                     }

                     if (((CommandSourceStack)var0x.getSource()).getEntity() instanceof ServerPlayer var3) {
                        Map<UUID, String> var9 = BY.getOrDefault(var3.getUUID(), Map.of());

                        for (String var6 : var9.values()) {
                           if (var6.toLowerCase(Locale.ROOT).startsWith(var2x)) {
                              var1.suggest(var6, Component.literal("вернуть"));
                           }
                        }

                        for (ServerPlayer var11 : var3.server.getPlayerList().getPlayers()) {
                           if (var11 != var3 && !var9.containsKey(var11.getUUID()) && why(var3, var11) == null) {
                              String var7 = var11.getGameProfile().getName();
                              String var8 = FLPVNrpChat.rpName(var11);
                              if (var7.toLowerCase(Locale.ROOT).startsWith(var2x)) {
                                 var1.suggest(var7, Component.literal(var8));
                              } else if (var8.toLowerCase(Locale.ROOT).startsWith(var2x)) {
                                 var1.suggest(var8, Component.literal(var7));
                              }
                           }
                        }

                        return var1.buildFuture();
                     } else {
                        return var1.buildFuture();
                     }
                  }).executes(var0x -> run((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "nick").trim())))
            );
      }
   }

   private static String why(ServerPlayer var0, ServerPlayer var1) {
      if (var1 == var0) {
         return "Себя заглушить нельзя.";
      } else if (FLPVVanish.isVanished(var1.getUUID())) {
         return "Такого игрока нет.";
      } else if (var1.hasPermissions(2)) {
         return "Администратора заглушить нельзя.";
      } else {
         return FLPVFriendlyFire.hostile(var0.getUUID(), var1.getUUID()) ? "Заглушить можно только своего." : null;
      }
   }

   private static int run(CommandSourceStack var0, String var1) {
      if (!(var0.getEntity() instanceof ServerPlayer var2 && FLPVAuthStorage.isAuthenticated(var2.getUUID()))) {
         return 0;
      } else if (!var1.equalsIgnoreCase("list") && !var1.equalsIgnoreCase("список")) {
         for (Entry var4 : BY.getOrDefault(var2.getUUID(), Map.of()).entrySet()) {
            ServerPlayer var5 = var2.server.getPlayerList().getPlayer((UUID)var4.getKey());
            if (((String)var4.getValue()).equalsIgnoreCase(var1) || var5 != null && FLPVNrpChat.rpName(var5).equalsIgnoreCase(var1)) {
               return tell(var0, set(var2, (UUID)var4.getKey(), (String)var4.getValue(), false));
            }
         }

         List<ServerPlayer> var9 = new ArrayList<>();
         int var10 = var1.matches("#?\\d{1,9}") ? Integer.parseInt(var1.replace("#", "")) : -1;

         for (ServerPlayer var6 : var2.server.getPlayerList().getPlayers()) {
            if (var6.getGameProfile().getName().equalsIgnoreCase(var1)) {
               var9 = List.of(var6);
               break;
            }

            if (FLPVNrpChat.rpName(var6).equalsIgnoreCase(var1) || var10 >= 0 && FLPVPlayerIds.idOf(var6) == var10) {
               var9.add(var6);
            }
         }

         if (var9.isEmpty()) {
            return fail(var0, "Игрока «" + var1 + "» нет в игре. Пишите ник или имя с фамилией.");
         } else if (var9.size() > 1) {
            return fail(var0, "Таких несколько, напишите ник: " + String.join(", ", var9.stream().map(var0x -> var0x.getGameProfile().getName()).toList()));
         } else {
            ServerPlayer var12 = (ServerPlayer)var9.get(0);
            String var13 = why(var2, var12);
            boolean var7 = hides(var2.getUUID(), var12.getUUID());
            return !var7 && var13 != null ? fail(var0, var13) : tell(var0, set(var2, var12.getUUID(), var12.getGameProfile().getName(), !var7));
         }
      } else {
         return list(var0);
      }
   }

   private static int list(CommandSourceStack var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         if (!loaded) {
            load();
         }

         Collection var3 = BY.getOrDefault(var1.getUUID(), Map.of()).values();
         return tell(
            var0,
            (
                  var3.isEmpty()
                     ? "Вы никого не заглушили."
                     : "Заглушены: §e" + String.join("§f, §e", var3.stream().sorted(String.CASE_INSENSITIVE_ORDER).toList()) + "§f."
               )
               + " §7/ignore <ник или имя> — убрать чат, голос и рацию своего, ещё раз — вернуть."
         );
      } else {
         return 0;
      }
   }

   private static int tell(CommandSourceStack var0, String var1) {
      var0.sendSuccess(() -> Component.literal("§6[Игнор] §f" + var1), false);
      return 1;
   }

   private static int fail(CommandSourceStack var0, String var1) {
      var0.sendFailure(Component.literal("§6[Игнор] §f§c" + var1));
      return 0;
   }

   public static final class Saved {
      public Map<String, Map<String, String>> players = new TreeMap<>();
   }
}
