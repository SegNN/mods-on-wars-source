package com.flpv.weed;

import com.flpv.item.FLPVItems;
import com.flpv.server.admin.FLPVActionLog;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class WeedAdmin {
   private WeedAdmin() {
   }

   public static String cleanId(String var0) {
      if (var0 == null) {
         return null;
      } else {
         String var1 = var0.trim();
         if (!var1.isEmpty() && var1.length() <= 32) {
            for (int var2 = 0; var2 < var1.length(); var2++) {
               char var3 = var1.charAt(var2);
               if (!Character.isLetterOrDigit(var3) && var3 != '_' && var3 != '-' && var3 != '.') {
                  return null;
               }
            }

            return var1;
         } else {
            return null;
         }
      }
   }

   public static String idOf(CommandContext<CommandSourceStack> var0) throws CommandSyntaxException {
      String var1 = cleanId(StringArgumentType.getString(var0, "id"));
      if (var1 == null) {
         throw new SimpleCommandExceptionType(Component.literal("Имя: буквы, цифры, _ - . и не длиннее 32 знаков.")).create();
      } else {
         return var1;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onCommands(RegisterCommandsEvent var0) {
      register(var0.getDispatcher());
   }

   static void register(CommandDispatcher<CommandSourceStack> var0) {
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("fp")
                        .requires(var0x -> var0x.hasPermission(2)))
                     .then(
                        Commands.literal("weedkit")
                           .then(
                              Commands.argument("player", EntityArgument.player())
                                 .executes(var0x -> kit((CommandSourceStack)var0x.getSource(), EntityArgument.getPlayer(var0x, "player")))
                           )
                     ))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("weedorders")
                           .then(Commands.literal("list").executes(var0x -> list((CommandSourceStack)var0x.getSource()))))
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("reset").executes(var0x -> reset((CommandSourceStack)var0x.getSource(), false)))
                              .then(Commands.literal("all").executes(var0x -> reset((CommandSourceStack)var0x.getSource(), true)))
                        )
                  ))
               .then(
                  Commands.literal("weedcap")
                     .then(
                        ((RequiredArgumentBuilder)Commands.argument("player", EntityArgument.player())
                              .executes(var0x -> cap((CommandSourceStack)var0x.getSource(), EntityArgument.getPlayer(var0x, "player"), false)))
                           .then(
                              Commands.literal("reset")
                                 .executes(var0x -> cap((CommandSourceStack)var0x.getSource(), EntityArgument.getPlayer(var0x, "player"), true))
                           )
                     )
               ))
            .then(Commands.literal("weedreload").executes(var0x -> reload((CommandSourceStack)var0x.getSource())))
      );
   }

   private static ItemStack[] kitStacks() {
      return new ItemStack[]{
         new ItemStack((ItemLike)FLPVItems.WEED_TABLE.get()),
         new ItemStack((ItemLike)FLPVItems.WEED_POT.get()),
         new ItemStack((ItemLike)FLPVItems.WEED_BUCKET.get()),
         new ItemStack((ItemLike)FLPVItems.WEED_WATERING_CAN.get()),
         new ItemStack((ItemLike)FLPVItems.WEED_SEED.get()),
         new ItemStack((ItemLike)FLPVItems.WEED_PRUNER.get()),
         new ItemStack((ItemLike)FLPVItems.WEED_ZIPBAG.get(), 9),
         new ItemStack((ItemLike)FLPVItems.WEED_TAPE_BLACK.get()),
         new ItemStack((ItemLike)FLPVItems.WEED_TAPE_ORANGE.get())
      };
   }

   private static int kit(CommandSourceStack var0, ServerPlayer var1) {
      for (ItemStack var5 : kitStacks()) {
         if (!var1.getInventory().add(var5)) {
            var1.drop(var5, false);
         }
      }

      String var6 = var1.getGameProfile().getName();
      FLPVActionLog.log(var0.getTextName(), "Подработка", "выдан набор травника", var6);
      var0.sendSuccess(() -> Component.literal("§a" + var6 + ": стол, горшок, ведро, лейка, семя, секатор, 9 пакетов и две изоленты."), true);
      return 1;
   }

   private static int list(CommandSourceStack var0) {
      List var1 = WeedOrders.boardLines(var0.getServer());
      var0.sendSuccess(() -> Component.literal("§6Даркнет, заказы (" + var1.size() + "):\n" + String.join("\n", var1)), false);
      return var1.size();
   }

   private static int reset(CommandSourceStack var0, boolean var1) {
      int var2 = WeedOrders.resetBoard(var0.getServer(), var1);
      FLPVActionLog.log(var0.getTextName(), "Подработка", var1 ? "доска даркнета сброшена полностью" : "свободные заказы даркнета обновлены", String.valueOf(var2));
      var0.sendSuccess(
         () -> Component.literal(
            "§aЗаказов заменено: " + var2 + (var1 ? " (вместе с теми, что в работе)." : " (заказы в работе не тронуты, для них: reset all).")
         ),
         true
      );
      return var2;
   }

   private static int cap(CommandSourceStack var0, ServerPlayer var1, boolean var2) {
      String var3 = var1.getGameProfile().getName();
      if (var2) {
         WeedOrders.resetPaid(var1.getUUID());
         FLPVActionLog.log(var0.getTextName(), "Подработка", "сброшен часовой лимит даркнета", var3);
         var0.sendSuccess(() -> Component.literal("§aЧасовой лимит даркнета у " + var3 + " сброшен."), true);
         return 1;
      } else {
         long var4 = WeedOrders.paidInHour(var1.getUUID());
         int var6 = WeedConfig.get().hourCap;
         var0.sendSuccess(
            () -> Component.literal("§6" + var3 + ": даркнет заплатил за последний час " + var4 + " $" + (var6 > 0 ? " из " + var6 : " (лимита нет)") + "."),
            false
         );
         return (int)Math.min(var4, 2147483647L);
      }
   }

   private static int reload(CommandSourceStack var0) {
      WeedConfig.reload();
      WeedOrders.resetBoard(var0.getServer(), false);
      WeedConfig.Data var1 = WeedConfig.get();
      var0.sendSuccess(
         () -> Component.literal(
            "§aweed_config.json прочитан: заказы "
               + var1.minCount
               + ".."
               + var1.maxCount
               + " шт. по "
               + var1.priceMin
               + ".."
               + var1.priceMax
               + " $, лимит "
               + var1.hourCap
               + " $ в час, штраф "
               + var1.fine
               + " $; торговец каждые "
               + var1.dealerPeriodHours
               + " ч на "
               + var1.dealerStayHours
               + " ч."
         ),
         true
      );
      return 1;
   }
}
