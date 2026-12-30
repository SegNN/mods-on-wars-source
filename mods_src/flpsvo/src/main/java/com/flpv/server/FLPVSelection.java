package com.flpv.server;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

public final class FLPVSelection {
   private static final Map<UUID, BlockPos> FIRST = new HashMap<>();
   private static final UUID CONSOLE = new UUID(0L, 0L);

   private FLPVSelection() {
   }

   private static UUID key(CommandSourceStack var0) {
      return var0.getEntity() != null ? var0.getEntity().getUUID() : CONSOLE;
   }

   public static synchronized BlockPos first(CommandSourceStack var0) {
      return FIRST.get(key(var0));
   }

   public static synchronized void clearForTests() {
      FIRST.clear();
   }

   private static BlockPos here(CommandSourceStack var0) {
      return var0.getEntity() == null ? null : var0.getEntity().blockPosition();
   }

   private static String text(BlockPos var0) {
      return var0.getX() + " " + var0.getY() + " " + var0.getZ();
   }

   public static LiteralArgumentBuilder<CommandSourceStack> pos1(String var0) {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)Commands.literal("pos1")
            .executes(var1 -> first((CommandSourceStack)var1.getSource(), here((CommandSourceStack)var1.getSource()), var0)))
         .then(
            Commands.argument("at", BlockPosArgument.blockPos())
               .executes(var1 -> first((CommandSourceStack)var1.getSource(), BlockPosArgument.getBlockPos(var1, "at"), var0))
         );
   }

   private static int first(CommandSourceStack var0, BlockPos var1, String var2) {
      if (var1 == null) {
         var0.sendFailure(Component.literal("§cИз консоли укажите блок: pos1 <x y z>"));
         return 0;
      } else {
         synchronized (FLPVSelection.class) {
            FIRST.put(key(var0), var1.immutable());
         }

         var0.sendSuccess(() -> Component.literal("§aУгол 1: " + text(var1) + ". §7Встаньте в другой угол: §e" + var2), false);
         return 1;
      }
   }

   public static LiteralArgumentBuilder<CommandSourceStack> pos2(String var0, String var1, List<String> var2, boolean var3, FLPVSelection.Finish var4) {
      RequiredArgumentBuilder var5 = Commands.argument("at", BlockPosArgument.blockPos());
      RequiredArgumentBuilder var6 = (RequiredArgumentBuilder)Commands.argument(var1, StringArgumentType.word())
         .suggests((var1x, var2x) -> SharedSuggestionProvider.suggest(var2, var2x))
         .executes(
            var4x -> second(
               (CommandSourceStack)var4x.getSource(), var0, here((CommandSourceStack)var4x.getSource()), StringArgumentType.getString(var4x, var1), var3, var4
            )
         );
      RequiredArgumentBuilder var7 = (RequiredArgumentBuilder)Commands.argument(var1, StringArgumentType.word())
         .suggests((var1x, var2x) -> SharedSuggestionProvider.suggest(var2, var2x))
         .executes(var4x -> second((CommandSourceStack)var4x.getSource(), var0, pos(var4x), StringArgumentType.getString(var4x, var1), var3, var4));
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("pos2")
               .executes(var3x -> second((CommandSourceStack)var3x.getSource(), var0, here((CommandSourceStack)var3x.getSource()), null, var3, var4)))
            .then(var6))
         .then(((RequiredArgumentBuilder)var5.executes(var3x -> second((CommandSourceStack)var3x.getSource(), var0, pos(var3x), null, var3, var4))).then(var7));
   }

   private static BlockPos pos(CommandContext<CommandSourceStack> var0) throws CommandSyntaxException {
      return BlockPosArgument.getBlockPos(var0, "at");
   }

   private static int second(CommandSourceStack var0, String var1, BlockPos var2, String var3, boolean var4, FLPVSelection.Finish var5) {
      if (var2 == null) {
         var0.sendFailure(Component.literal("§cИз консоли укажите блок: " + var1 + " pos2 <x y z>"));
         return 0;
      } else {
         BlockPos var6 = first(var0);
         if (var6 == null) {
            var0.sendFailure(Component.literal("§cСначала первый угол: §e" + var1 + " pos1"));
            return 0;
         } else if (var4 && var3 == null) {
            var0.sendFailure(Component.literal("§cНе хватает стороны: §e" + var1 + " pos2 red|blue"));
            return 0;
         } else {
            int var7 = var5.run(var0, var6, var2.immutable(), var3);
            if (var7 > 0) {
               synchronized (FLPVSelection.class) {
                  FIRST.remove(key(var0));
               }
            }

            return var7;
         }
      }
   }

   @FunctionalInterface
   public interface Finish {
      int run(CommandSourceStack var1, BlockPos var2, BlockPos var3, String var4);
   }
}
