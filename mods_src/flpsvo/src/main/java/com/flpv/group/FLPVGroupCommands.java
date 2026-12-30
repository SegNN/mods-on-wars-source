package com.flpv.group;

import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVNrpChat;
import com.flpv.server.admin.FLPVVanish;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVGroupCommands {
   public static final List<String> ROOTS = List.of("group", "группа");
   private static final List<String> WORDS = List.of("add", "delete", "remove", "accept", "deny", "leave", "list", "disband");

   private FLPVGroupCommands() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onCommands(RegisterCommandsEvent var0) {
      for (String var2 : ROOTS) {
         var0.getDispatcher()
            .register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(var2).executes(var0x -> run((CommandSourceStack)var0x.getSource(), "list")))
                  .then(Commands.argument("what", StringArgumentType.greedyString()).suggests((var0x, var1) -> {
                     suggest((CommandSourceStack)var0x.getSource(), var1);
                     return var1.buildFuture();
                  }).executes(var0x -> run((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "what").trim())))
            );
      }
   }

   private static void suggest(CommandSourceStack var0, SuggestionsBuilder var1) {
      String var2 = var1.getRemaining();
      int var3 = var2.indexOf(32);
      if (var3 < 0) {
         for (String var15 : WORDS) {
            if (var15.startsWith(var2.toLowerCase(Locale.ROOT))) {
               var1.suggest(var15);
            }
         }
      } else if (var0.getEntity() instanceof ServerPlayer var4) {
         String var14 = var2.substring(0, var3 + 1);
         String var6 = var2.substring(var3 + 1).toLowerCase(Locale.ROOT);
         String var7 = var14.trim().toLowerCase(Locale.ROOT);
         switch (var7) {
            case "add":
               for (ServerPlayer var17 : var4.server.getPlayerList().getPlayers()) {
                  if (FLPVGroups.unfit(var4, var17) == null
                     && !FLPVGroups.together(var4.getUUID(), var17.getUUID())
                     && !FLPVVanish.isVanished(var17.getUUID())) {
                     String var11 = FLPVGroups.name(var17);
                     String var12 = FLPVNrpChat.rpName(var17);
                     if (var11.toLowerCase(Locale.ROOT).startsWith(var6)) {
                        var1.suggest(var14 + var11, Component.literal(var12));
                     } else if (var12.toLowerCase(Locale.ROOT).startsWith(var6)) {
                        var1.suggest(var14 + var12, Component.literal(var11));
                     }
                  }
               }
               break;
            case "delete":
            case "remove":
               for (String var10 : FLPVGroups.others(var4.getUUID())) {
                  if (var10.toLowerCase(Locale.ROOT).startsWith(var6)) {
                     var1.suggest(var14 + var10);
                  }
               }
         }
      }
   }

   private static int help(CommandSourceStack var0) {
      for (String var4 : new String[]{
         "§a[Группа] §fГруппа друзей, до 12 человек своей стороны. Друзья зелёные на карте и с меткой над головой.",
         "§e/group add <ник> §7— позвать, §e/group accept§7 / §edeny §7— вступить, отказать",
         "§e/group remove <ник>§7 или §edelete <ник> §7— убрать (командир группы)",
         "§e/group §7— кто в группе, §e/group leave §7— выйти, §e/group disband §7— распустить",
         "§7Позвать можно и через колесо действий, глядя на игрока."
      }) {
         var0.sendSuccess(() -> Component.literal(var4), false);
      }

      return 1;
   }

   private static int run(CommandSourceStack var0, String var1) {
      if (!(var0.getEntity() instanceof ServerPlayer var2)) {
         return fail(var0, "Команда для игрока.");
      } else if (!FLPVAuthStorage.isAuthenticated(var2.getUUID())) {
         return 0;
      } else {
         int var12 = var1.indexOf(32);
         String var4 = (var12 < 0 ? var1 : var1.substring(0, var12)).toLowerCase(Locale.ROOT);
         String var5 = var12 < 0 ? "" : var1.substring(var12 + 1).trim();

         String var6 = switch (var4) {
            case "list", "список" -> {
               List<Component> var9 = FLPVGroups.list(var2);
               if (var9.isEmpty()) {
                  help(var0);
               }

               for (Component var11 : var9) {
                  var0.sendSuccess(() -> var11, false);
               }

               yield null;
            }
            case "add", "invite", "добавить", "позвать" -> var5.isEmpty() ? "Напишите ник: /group add <ник>" : add(var2, var5);
            case "delete", "remove", "kick", "убрать", "удалить" -> var5.isEmpty() ? "Напишите ник: /group remove <ник>" : FLPVGroups.remove(var2, var5);
            case "accept", "да" -> FLPVGroups.answer(var2, var5, true);
            case "deny", "нет" -> FLPVGroups.answer(var2, var5, false);
            case "leave", "выйти" -> FLPVGroups.leave(var2);
            case "disband", "распустить" -> FLPVGroups.disband(var2);
            default -> {
               help(var0);
               yield null;
            }
         };
         return var6 == null ? 1 : fail(var0, var6);
      }
   }

   private static String add(ServerPlayer var0, String var1) {
      ArrayList<ServerPlayer> var2 = new ArrayList<>();

      for (ServerPlayer var4 : var0.server.getPlayerList().getPlayers()) {
         if (var4 == var0 || !FLPVVanish.hides(var4, var0)) {
            if (FLPVGroups.name(var4).equalsIgnoreCase(var1)) {
               return FLPVGroups.invite(var0, var4);
            }

            if (FLPVNrpChat.rpName(var4).equalsIgnoreCase(var1)) {
               var2.add(var4);
            }
         }
      }

      if (var2.size() > 1) {
         return "Таких несколько, напишите ник: " + String.join(", ", var2.stream().map(FLPVGroups::name).toList());
      } else {
         return var2.isEmpty() ? "Игрока «" + var1 + "» нет в сети." : FLPVGroups.invite(var0, (ServerPlayer)var2.get(0));
      }
   }

   private static int fail(CommandSourceStack var0, String var1) {
      var0.sendFailure(Component.literal("§c[Группа] " + var1));
      return 0;
   }
}
