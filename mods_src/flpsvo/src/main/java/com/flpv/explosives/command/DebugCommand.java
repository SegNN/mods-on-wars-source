package com.flpv.explosives.command;

import com.flpv.explosives.Explosives;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public class DebugCommand {
   public static void register(CommandDispatcher<CommandSourceStack> var0) {
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("wbdebug").requires(var0x -> var0x.hasPermission(2))).executes(DebugCommand::toggleDebug)
      );
   }

   private static int toggleDebug(CommandContext<CommandSourceStack> var0) {
      Explosives.debugMode = !Explosives.debugMode;
      String var1 = Explosives.debugMode ? "ENABLED" : "DISABLED";
      ((CommandSourceStack)var0.getSource()).sendSuccess(() -> Component.literal("Explosives Debug Mode: " + var1), true);
      return 1;
   }
}
