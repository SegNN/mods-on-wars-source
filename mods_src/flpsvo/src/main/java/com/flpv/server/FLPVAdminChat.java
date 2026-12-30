package com.flpv.server;

import com.flpv.FLPV;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVAdminChat {
   public static final int LEVEL = 2;

   private FLPVAdminChat() {
   }

   @SubscribeEvent
   public static void commands(RegisterCommandsEvent var0) {
      for (String var4 : new String[]{"admchat", "ac"}) {
         var0.getDispatcher()
            .register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(var4).requires(var0x -> var0x.hasPermission(2)))
                  .then(
                     Commands.argument("text", StringArgumentType.greedyString())
                        .executes(var0x -> send((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "text")))
                  )
            );
      }
   }

   private static int send(CommandSourceStack var0, String var1) {
      String var2 = var0.getEntity() instanceof ServerPlayer var3 ? var3.getGameProfile().getName() : "Консоль";
      return broadcast(var0.getServer(), var2, var1);
   }

   public static int broadcast(MinecraftServer var0, String var1, String var2) {
      String var3 = var2 == null ? "" : var2.replace('§', '&').trim();
      if (var3.isEmpty()) {
         return 0;
      } else {
         MutableComponent var4 = Component.literal("§c[АДМ-ЧАТ] §e" + var1 + "§7: §f" + var3);
         int var5 = 0;

         for (ServerPlayer var7 : var0.getPlayerList().getPlayers()) {
            if (var7.hasPermissions(2)) {
               var7.sendSystemMessage(var4);
               var5++;
            }
         }

         FLPV.LOGGER.info("[ADMCHAT] {}: {}", var1, var3);
         return Math.max(1, var5);
      }
   }
}
