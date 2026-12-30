package com.flpv.couple;

import com.flpv.server.admin.FLPVVanish;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVCoupleCommands {
   private static final List<String> WORDS = List.of("accept", "deny", "divorce", "info", "list", "hug", "kiss", "carry", "off", "on");

   private FLPVCoupleCommands() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onCommands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("marry").executes(var0x -> help((CommandSourceStack)var0x.getSource())))
               .then(Commands.argument("nick", StringArgumentType.greedyString()).suggests((var0x, var1) -> {
                  ArrayList var2 = new ArrayList();
                  String var3 = var1.getRemaining();
                  int var4 = var3.indexOf(32);
                  String var5 = var4 < 0 ? "" : var3.substring(0, var4 + 1);
                  if (var4 < 0) {
                     var2.addAll(WORDS);
                  }

                  for (ServerPlayer var7 : ((CommandSourceStack)var0x.getSource()).getServer().getPlayerList().getPlayers()) {
                     if (var7 != ((CommandSourceStack)var0x.getSource()).getEntity() && !FLPVVanish.isVanished(var7.getUUID())) {
                        var2.add(var5 + var7.getGameProfile().getName());
                     }
                  }

                  return SharedSuggestionProvider.suggest(var2, var1);
               }).executes(var0x -> run((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "nick").trim())))
         );
   }

   private static int help(CommandSourceStack var0) {
      CoupleConfig.Data var1 = CoupleConfig.get();

      for (String var5 : new String[]{
         "§6[Пара] §fПары и свадьбы:",
         "§e/marry <ник> §7— предложить встречаться, своей паре — пожениться (" + FLPVCouples.money(var1.weddingPrice) + ")",
         "§e/marry accept§7, §e/marry deny §7— согласиться, отказать",
         "§e/marry hug§7, §e/marry kiss§7, §e/marry carry §7— обнять, поцеловать в щёку, взять на руки (Shift — поставить)",
         "§e/marry info [ник]§7, §e/marry list §7— кто с кем",
         "§e/marry divorce §7— расстаться, §e/marry off§7 / §eon §7— не принимать предложения"
      }) {
         var0.sendSuccess(() -> Component.literal(var5), false);
      }

      return 1;
   }

   private static int run(CommandSourceStack var0, String var1) {
      int var2 = var1.indexOf(32);
      String var3 = (var2 < 0 ? var1 : var1.substring(0, var2)).toLowerCase(Locale.ROOT);
      String var4 = var2 < 0 ? "" : var1.substring(var2 + 1).trim();
      ServerPlayer var5 = var0.getEntity() instanceof ServerPlayer var6 ? var6 : null;
      if (var3.equals("list") || var3.equals("список")) {
         int var13 = 1;

         try {
            var13 = Integer.parseInt(var4);
         } catch (NumberFormatException var10) {
         }

         for (String var15 : FLPVCouples.list(var13)) {
            var0.sendSuccess(() -> Component.literal(var15), false);
         }

         return 1;
      } else if (!var3.equals("info") && !var3.equals("инфо")) {
         if (var3.equals("help") || var3.equals("помощь")) {
            return help(var0);
         } else if (var5 == null) {
            return fail(var0, "Команда для игрока.");
         } else {
            String var12 = switch (var3) {
               case "accept", "да" -> FLPVCouples.answer(var5, var4, true);
               case "deny", "нет" -> FLPVCouples.answer(var5, var4, false);
               case "divorce", "развод" -> {
                  Component var17 = FLPVCouples.divorce(var5, var4.equalsIgnoreCase("yes") || var4.equalsIgnoreCase("да"));
                  var0.sendSuccess(() -> var17, false);
                  yield null;
               }
               case "off", "on" -> {
                  String var16 = FLPVCouples.close(var5, var3.equals("off"));
                  var0.sendSuccess(() -> Component.literal("§6[Пара] §f" + var16), false);
                  yield null;
               }
               case "hug", "обнять" -> act(var5, var4, 34);
               case "kiss", "поцеловать" -> act(var5, var4, 35);
               case "carry", "руки" -> act(var5, var4, 33);
               default -> {
                  ServerPlayer var9 = seen(var5, var1);
                  yield var9 == null ? "Игрока «" + var1 + "» нет в сети." : FLPVCouples.ask(var5, var9);
               }
            };
            return var12 == null ? 1 : fail(var0, var12);
         }
      } else if (var5 == null && var4.isEmpty()) {
         return fail(var0, "Напишите ник.");
      } else {
         Component var11 = FLPVCouples.info(var0.getServer(), var4.isEmpty() ? var5.getGameProfile().getName() : var4);
         var0.sendSuccess(() -> var11, false);
         return 1;
      }
   }

   private static String act(ServerPlayer var0, String var1, int var2) {
      if (var2 == 33 && FLPVCarry.busy(var0.getUUID())) {
         FLPVCarry.stop(var0.getUUID(), "");
         return null;
      } else {
         UUID var3 = FLPVCouples.partner(var0.getUUID());
         ServerPlayer var4 = !var1.isEmpty() ? seen(var0, var1) : (var3 == null ? null : var0.server.getPlayerList().getPlayer(var3));
         if (var4 != null) {
            return FLPVCouples.act(var0, var4, var2);
         } else {
            return !var1.isEmpty()
               ? "Игрока «" + var1 + "» нет в сети."
               : (var3 == null ? "У вас нет пары. Предложить встречаться: /marry <ник>" : "Вашей пары нет в сети.");
         }
      }
   }

   private static ServerPlayer seen(ServerPlayer var0, String var1) {
      ServerPlayer var2 = var0.server.getPlayerList().getPlayerByName(var1);
      return var2 != null && (var2 == var0 || !FLPVVanish.hides(var2, var0)) ? var2 : null;
   }

   private static int fail(CommandSourceStack var0, String var1) {
      var0.sendFailure(Component.literal("§c[Пара] " + var1));
      return 0;
   }
}
