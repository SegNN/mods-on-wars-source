package com.flpv.server.admin;

import com.flpv.knock.FLPVKnockState;
import com.flpv.medical.FLPVBodyDamageSystem;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Collection;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVHeal {
   private FLPVHeal() {
   }

   @SubscribeEvent
   public static void onCommands(RegisterCommandsEvent var0) {
      register(var0.getDispatcher());
   }

   public static void register(CommandDispatcher<CommandSourceStack> var0) {
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("heal").requires(var0x -> var0x.hasPermission(2)))
               .executes(var0x -> run((CommandSourceStack)var0x.getSource(), List.of(((CommandSourceStack)var0x.getSource()).getPlayerOrException()))))
            .then(
               Commands.argument("targets", EntityArgument.players())
                  .executes(var0x -> run((CommandSourceStack)var0x.getSource(), EntityArgument.getPlayers(var0x, "targets")))
            )
      );
   }

   private static int run(CommandSourceStack var0, Collection<ServerPlayer> var1) {
      int var2 = 0;

      for (ServerPlayer var4 : var1) {
         if (heal(var4)) {
            var2++;
         }
      }

      if (var2 == 0) {
         var0.sendFailure(Component.literal("Некого лечить: игрок мёртв или в наблюдателях"));
         return 0;
      } else {
         String var5 = var1.size() == 1 ? ((ServerPlayer)var1.iterator().next()).getGameProfile().getName() : var2 + " игр.";
         int var6 = var2;
         var0.sendSuccess(() -> Component.literal("§a[Heal] Вылечено: " + (var6 == 1 ? var5 : var6 + " игр.")), true);
         FLPVActionLog.log(var0.getTextName(), "Админ", "Админ: heal", var5);
         return var2;
      }
   }

   public static boolean heal(ServerPlayer var0) {
      if (var0 != null && var0.isAlive() && !var0.isSpectator()) {
         boolean var1 = FLPVKnockState.isKnocked(var0.getUUID());
         if (var1) {
            FLPVKnockState.revive(var0);
            FLPVKnockState.setKnocked(var0.getUUID(), false);
         }

         FLPVBodyDamageSystem.resetPlayer(var0);
         var0.setHealth(var0.getMaxHealth());
         var0.getFoodData().setFoodLevel(20);
         var0.getFoodData().setSaturation(20.0F);
         var0.clearFire();
         var0.setAirSupply(var0.getMaxAirSupply());
         var0.fallDistance = 0.0F;
         var0.sendSystemMessage(Component.literal(var1 ? "§a[Heal] Вас подняли и вылечили." : "§a[Heal] Вы вылечены."));
         return true;
      } else {
         return false;
      }
   }
}
