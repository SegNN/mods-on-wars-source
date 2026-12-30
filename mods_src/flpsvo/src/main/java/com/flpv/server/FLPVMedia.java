package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVVanish;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVMedia {
   public static final boolean RIGHTS = false;
   public static final Set<String> ROOTS = Set.of("gamemode", "tp", "teleport", "vanish");
   private static final Set<String> MODES = Set.of("creative", "adventure", "spectator");
   private static FLPVMedia.Data data;

   public static boolean hasRights(ServerPlayer var0) {
      return false;
   }

   private FLPVMedia() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("media.json");
   }

   private static synchronized FLPVMedia.Data data() {
      if (data == null) {
         FLPVMedia.Data var0 = FLPVJson.read(file(), FLPVMedia.Data.class);
         if (var0 == null) {
            var0 = new FLPVMedia.Data();
         }

         if (var0.players == null) {
            var0.players = new LinkedHashMap<>();
         }

         data = var0;
      }

      return data;
   }

   private static synchronized void save() {
      FLPVJson.write(file(), data(), true);
   }

   public static synchronized void resetForTests() {
      data = new FLPVMedia.Data();
   }

   public static synchronized boolean isMedia(UUID var0) {
      return var0 != null && data().players.containsKey(var0.toString());
   }

   public static boolean isMedia(ServerPlayer var0) {
      return var0 != null && isMedia(var0.getUUID());
   }

   public static MutableComponent tabPrefix() {
      return Component.literal("[")
         .withStyle(ChatFormatting.DARK_GRAY)
         .append(Component.literal("MEDIA").withStyle(new ChatFormatting[]{ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD}))
         .append(Component.literal("] ").withStyle(ChatFormatting.DARK_GRAY));
   }

   public static String chatTag() {
      return "§d[MEDIA] ";
   }

   public static boolean allowsRoot(CommandSourceStack var0, String var1) {
      return var1 != null && ROOTS.contains(var1.toLowerCase(Locale.ROOT)) && var0.getEntity() instanceof ServerPlayer var2 && hasRights(var2);
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void commands(RegisterCommandsEvent var0) {
      CommandDispatcher var1 = var0.getDispatcher();
      var1.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("media")
                        .requires(var0x -> var0x.hasPermission(3)))
                     .then(
                        Commands.literal("give")
                           .then(
                              Commands.argument("player", EntityArgument.player())
                                 .executes(var0x -> give((CommandSourceStack)var0x.getSource(), EntityArgument.getPlayer(var0x, "player")))
                           )
                     ))
                  .then(
                     Commands.literal("take")
                        .then(
                           Commands.argument("name", StringArgumentType.word())
                              .executes(var0x -> take((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name")))
                        )
                  ))
               .then(Commands.literal("ungive").then(Commands.argument("name", StringArgumentType.word()).suggests((var0x, var1x) -> {
                  synchronized (FLPVMedia.class) {
                     for (String var4x : data().players.values()) {
                        var1x.suggest(var4x);
                     }
                  }

                  return var1x.buildFuture();
               }).executes(var0x -> take((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name"))))))
            .then(Commands.literal("list").executes(var0x -> list((CommandSourceStack)var0x.getSource())))
      );

      try {
         Field var2 = CommandNode.class.getDeclaredField("requirement");
         var2.setAccessible(true);

         for (String var4 : ROOTS) {
            CommandNode var5 = var1.getRoot().getChild(var4);
            if (var5 != null) {
               Predicate var6 = var5.getRequirement();
               var2.set(var5, (Predicate<CommandSourceStack>)var2x -> var6.test(var2x) || allowsRoot(var2x, var4));
            }
         }
      } catch (RuntimeException | ReflectiveOperationException var7) {
         FLPV.LOGGER.error("Media: the command tree could not be opened for the media role (the commands stay closed to it)", var7);
      }
   }

   private static int give(CommandSourceStack var0, ServerPlayer var1) {
      synchronized (FLPVMedia.class) {
         data().players.put(var1.getUUID().toString(), var1.getGameProfile().getName());
         save();
      }

      refresh(var1);
      var0.sendSuccess(() -> Component.literal("§a[Медиа] " + var1.getGameProfile().getName() + " теперь [MEDIA] в табе и чате (без прав)."), true);
      var1.sendSystemMessage(Component.literal("§d[Медиа] §fВам выдана роль MEDIA: метка [MEDIA] в табе и чате."));
      FLPVActionLog.log(var1.getGameProfile().getName(), "-", "роль MEDIA выдана", var0.getTextName());
      return 1;
   }

   private static int take(CommandSourceStack var0, String var1) {
      UUID var2 = null;
      synchronized (FLPVMedia.class) {
         for (Entry var5 : data().players.entrySet()) {
            if (((String)var5.getValue()).equalsIgnoreCase(var1)) {
               var2 = UUID.fromString((String)var5.getKey());
            }
         }

         if (var2 != null) {
            data().players.remove(var2.toString());
            save();
         }
      }

      if (var2 == null) {
         var0.sendFailure(Component.literal("§c[Медиа] В списке нет игрока «" + var1 + "» (/media list)."));
         return 0;
      } else {
         ServerPlayer var8 = var0.getServer().getPlayerList().getPlayer(var2);
         if (var8 != null) {
            refresh(var8);
            FLPVAdventureMode.enforce(var8);
            if (FLPVVanish.isVanished(var8.getUUID())) {
               FLPVVanish.toggle(var8);
            }

            var8.sendSystemMessage(Component.literal("§7[Медиа] Роль MEDIA снята."));
         }

         var0.sendSuccess(() -> Component.literal("§a[Медиа] Роль MEDIA снята с " + var1 + "."), true);
         FLPVActionLog.log(var1, "-", "роль MEDIA снята", var0.getTextName());
         return 1;
      }
   }

   private static int list(CommandSourceStack var0) {
      LinkedHashMap<?, String> var1;
      synchronized (FLPVMedia.class) {
         var1 = new LinkedHashMap<>(data().players);
      }

      if (var1.isEmpty()) {
         var0.sendSuccess(() -> Component.literal("§7[Медиа] Список пуст. /media give <игрок>"), false);
         return 0;
      } else {
         for (String var3 : var1.values()) {
            var0.sendSuccess(() -> Component.literal("§d[Медиа] §f" + var3), false);
         }

         return var1.size();
      }
   }

   private static void forgetAxiom(UUID var0) {
      try {
         Class var1 = Class.forName("com.moulberry.axiom.AxiomServer");

         for (String var5 : new String[]{"playerPermissions", "playerRestrictions"}) {
            Field var6 = var1.getDeclaredField(var5);
            var6.setAccessible(true);
            if (var6.get(null) instanceof Map var7) {
               var7.remove(var0);
            }
         }
      } catch (Throwable var9) {
      }
   }

   private static void refresh(ServerPlayer var0) {
      try {
         var0.refreshTabListName();
         boolean var1 = hasRights(var0);
         FLPVApps.send(var0, "media", 1, var1x -> var1x.writeBoolean(var1));
         forgetAxiom(var0.getUUID());
         MinecraftServer var2 = var0.getServer();
         if (var2 != null) {
            var2.getCommands().sendCommands(var0);
         }
      } catch (Throwable var3) {
         FLPV.LOGGER.warn("Media: refresh of {} failed", var0.getGameProfile().getName(), var3);
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && isMedia(var1)) {
         refresh(var1);
         if (!hasRights(var1) && !var1.hasPermissions(2)) {
            FLPVAdventureMode.enforce(var1);
            if (FLPVVanish.isVanished(var1.getUUID())) {
               FLPVVanish.toggle(var1);
            }
         }
      }
   }

   private static boolean coordinate(String var0) {
      return var0.matches("[~^]?-?[0-9.]*");
   }

   public static String judge(String var0, String var1) {
      String var2 = var0 == null ? "" : var0.trim();
      if (var2.startsWith("/")) {
         var2 = var2.substring(1);
      }

      String[] var3 = var2.split("\\s+");
      if (var3.length == 0) {
         return null;
      } else {
         String var4 = var3[0].toLowerCase(Locale.ROOT);

         for (String var8 : var3) {
            if (var8.startsWith("@")) {
               return "Селекторы (@a, @s, @p) недоступны: пишите ник.";
            }
         }

         if (var4.equals("vanish")) {
            return var3.length == 1 ? null : "Ваниш: просто /vanish.";
         } else if (!var4.equals("gamemode")) {
            if (var3.length < 2) {
               return "Телепорт: /tp <игрок> или /tp <x> <y> <z>.";
            } else if (coordinate(var3[1])) {
               return null;
            } else if (var3.length == 2) {
               return null;
            } else {
               return var3[1].equalsIgnoreCase(var1) ? null : "Телепортировать можно только себя: /tp <игрок> или /tp x y z.";
            }
         } else if (var3.length >= 2 && MODES.contains(var3[1].toLowerCase(Locale.ROOT))) {
            return var3.length <= 3 && (var3.length != 3 || var3[2].equalsIgnoreCase(var1))
               ? null
               : "Режим игры можно менять только себе: /gamemode " + var3[1] + ".";
         } else {
            return "Режим: creative, adventure или spectator.";
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onCommand(CommandEvent var0) {
      CommandSourceStack var1 = (CommandSourceStack)var0.getParseResults().getContext().getSource();
      if (var1.getEntity() instanceof ServerPlayer var2 && !var2.hasPermissions(2) && hasRights(var2)) {
         String var8 = var0.getParseResults().getReader().getString();
         String var4 = var8 == null ? "" : var8.trim();
         if (var4.startsWith("/")) {
            var4 = var4.substring(1);
         }

         int var5 = var4.indexOf(32);
         String var6 = (var5 < 0 ? var4 : var4.substring(0, var5)).toLowerCase(Locale.ROOT);
         if (ROOTS.contains(var6)) {
            String var7 = judge(var4, var2.getGameProfile().getName());
            if (var7 == null) {
               FLPVActionLog.log(var2.getGameProfile().getName(), "-", "MEDIA: команда", "/" + var4);
               var0.setParseResults(var1.getServer().getCommands().getDispatcher().parse(var4, var1.withPermission(2)));
            } else {
               var0.setCanceled(true);
               var2.sendSystemMessage(Component.literal("§c[Медиа] " + var7));
            }
         }
      }
   }

   private static final class Data {
      Map<String, String> players = new LinkedHashMap<>();
   }
}
