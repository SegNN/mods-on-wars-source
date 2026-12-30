package com.flpv.client.kpk;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;

final class MapCommands {
   private MapCommands() {
   }

   static void register(RegisterClientCommandsEvent var0) {
      var0.getDispatcher().register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("kpkmap").executes(var0x -> {
         forward("");
         return 1;
      })).then(Commands.argument("args", StringArgumentType.greedyString()).executes(var0x -> {
         forward(StringArgumentType.getString(var0x, "args"));
         return 1;
      })));
   }

   private static void forward(String var0) {
      LocalPlayer var1 = Minecraft.getInstance().player;
      ClientPacketListener var2 = Minecraft.getInstance().getConnection();
      String var3 = var0.isBlank() ? "fp map info" : "fp map " + var0.trim();
      if (var1 != null) {
         var1.displayClientMessage(Component.literal("КПК: команда переехала, теперь это /" + var3), false);
      }

      if (var2 != null) {
         var2.sendCommand(var3);
      }
   }
}
