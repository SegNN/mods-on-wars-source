package com.flpv.server.command;

import com.flpv.network.FLPVNetwork;
import com.flpv.network.RequestScreenshotPacket;
import com.flpv.server.network.ServerPacketHandler;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

public final class ScreenshotCommand {
   private ScreenshotCommand() {
   }

   public static void register(CommandDispatcher<CommandSourceStack> var0) {
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("screenshot").requires(var0x -> var0x.hasPermission(2)))
               .then(Commands.literal("gui").executes(ScreenshotCommand::openGui)))
            .then(Commands.argument("player", EntityArgument.player()).executes(ScreenshotCommand::requestScreenshot))
      );
   }

   private static int openGui(CommandContext<CommandSourceStack> var0) {
      try {
         if (!(((CommandSourceStack)var0.getSource()).getEntity() instanceof ServerPlayer)) {
            ((CommandSourceStack)var0.getSource()).sendFailure(Component.literal("§c[ScreenshotMod] This command can only be executed by a player."));
            return 0;
         }

         ServerPlayer var1 = (ServerPlayer)((CommandSourceStack)var0.getSource()).getEntity();
         ServerPacketHandler.sendScreenshotListToPlayer(var1);
      } catch (Exception var2) {
         ((CommandSourceStack)var0.getSource()).sendFailure(Component.literal("§c[ScreenshotMod] Failed to open GUI: " + var2.getMessage()));
         var2.printStackTrace();
      }

      return 1;
   }

   private static int requestScreenshot(CommandContext<CommandSourceStack> var0) {
      try {
         ServerPlayer var1 = EntityArgument.getPlayer(var0, "player");
         String var2 = ((CommandSourceStack)var0.getSource()).getTextName();
         UUID var3 = UUID.randomUUID();
         ServerPacketHandler.registerRequest(var3, var1, var2);
         ((CommandSourceStack)var0.getSource())
            .sendSuccess(() -> Component.literal("§e[ScreenshotMod] Requesting silent screenshot of player " + var1.getName().getString() + "..."), true);
         RequestScreenshotPacket var4 = new RequestScreenshotPacket(var3, var2);
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var1), var4);
      } catch (Exception var5) {
         ((CommandSourceStack)var0.getSource()).sendFailure(Component.literal("§c[ScreenshotMod] Failed to request screenshot: " + var5.getMessage()));
         var5.printStackTrace();
      }

      return 1;
   }
}
