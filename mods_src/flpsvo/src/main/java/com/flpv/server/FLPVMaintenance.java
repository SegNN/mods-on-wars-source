package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.server.admin.FLPVActionLog;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVMaintenance {
   public static final int KICK_DELAY_TICKS = 200;
   private static FLPVMaintenance.State state;

   private FLPVMaintenance() {
   }

   private static synchronized FLPVMaintenance.State state() {
      if (state == null) {
         FLPVMaintenance.State var0 = FLPVJson.read(FLPVJson.dir().resolve("maintenance.json"), FLPVMaintenance.State.class);
         state = var0 == null ? new FLPVMaintenance.State() : var0;
         if (state.reason == null) {
            state.reason = "";
         }
      }

      return state;
   }

   private static synchronized void save() {
      FLPVJson.write(FLPVJson.dir().resolve("maintenance.json"), state(), true);
   }

   public static synchronized boolean active() {
      return state().on;
   }

   public static synchronized void setForTests(boolean var0, String var1) {
      state().on = var0;
      state().reason = var1 == null ? "" : var1;
      save();
   }

   public static Component screen() {
      String var0 = state().reason;
      return Component.literal(
         "§6§lТЕХНИЧЕСКИЕ РАБОТЫ\n\n§fСервер FrontPole временно закрыт.\n"
            + (var0.isBlank() ? "" : "§7Причина: §f" + var0 + "\n")
            + "\n§7Зайдите позже — следите за новостями в нашем Discord / Telegram."
      );
   }

   public static Component loginRefusal(GameProfile var0) {
      if (active() && var0 != null) {
         MinecraftServer var1 = ServerLifecycleHooks.getCurrentServer();
         return var1 != null && var1.getPlayerList().isOp(var0) ? null : screen();
      } else {
         return null;
      }
   }

   @SubscribeEvent
   public static void register(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("maintenance")
                        .requires(var0x -> var0x.hasPermission(3)))
                     .executes(var0x -> status((CommandSourceStack)var0x.getSource())))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("on").executes(var0x -> on((CommandSourceStack)var0x.getSource(), "")))
                        .then(
                           Commands.argument("reason", StringArgumentType.greedyString())
                              .executes(var0x -> on((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "reason")))
                        )
                  ))
               .then(Commands.literal("off").executes(var0x -> off((CommandSourceStack)var0x.getSource())))
         );
   }

   private static int status(CommandSourceStack var0) {
      FLPVMaintenance.State var1 = state();
      var0.sendSuccess(
         () -> Component.literal(
            var1.on ? "§6[Тех.работы] Включены" + (var1.reason.isBlank() ? "" : ": " + var1.reason) + " (" + var1.by + ")" : "§a[Тех.работы] Выключены"
         ),
         false
      );
      return var1.on ? 1 : 0;
   }

   private static int on(CommandSourceStack var0, String var1) {
      MinecraftServer var2 = var0.getServer();
      String var3 = var0.getEntity() instanceof ServerPlayer var4 ? var4.getGameProfile().getName() : "Консоль";
      synchronized (FLPVMaintenance.class) {
         FLPVMaintenance.State var10 = state();
         var10.on = true;
         var10.reason = var1 == null ? "" : var1.replace('§', ' ').trim();
         var10.by = var3;
         var10.since = System.currentTimeMillis();
         save();
      }

      String var9 = "На сервере начинаются технические работы"
         + (state().reason.isBlank() ? "" : ": " + state().reason)
         + ". Через 10 секунд сервер закроется для игроков.";
      FLPVBroadcast.send(var2, var9);
      FLPVActionLog.log(var3, "", "тех.работы включены", state().reason);
      FLPV.LOGGER.info("[FLPV] maintenance ON by {}: {}", var3, state().reason);
      int var11 = var2.getTickCount() + 200;
      var2.tell(new TickTask(var11, () -> kickAll(var2)));
      var0.sendSuccess(() -> Component.literal("§6[Тех.работы] Включены. Игроки (не операторы) будут отключены через 10 секунд, новые входы закрыты."), true);
      return 1;
   }

   public static int kickAll(MinecraftServer var0) {
      if (!active()) {
         return 0;
      } else {
         int var1 = 0;

         for (ServerPlayer var3 : List.copyOf(var0.getPlayerList().getPlayers())) {
            if (!var0.getPlayerList().isOp(var3.getGameProfile())) {
               var3.connection.disconnect(screen());
               var1++;
            }
         }

         return var1;
      }
   }

   private static int off(CommandSourceStack var0) {
      String var1 = var0.getEntity() instanceof ServerPlayer var2 ? var2.getGameProfile().getName() : "Консоль";
      synchronized (FLPVMaintenance.class) {
         state().on = false;
         save();
      }

      FLPVActionLog.log(var1, "", "тех.работы выключены", "");
      FLPV.LOGGER.info("[FLPV] maintenance OFF by {}", var1);
      var0.sendSuccess(() -> Component.literal("§a[Тех.работы] Выключены: сервер открыт для всех."), true);
      return 1;
   }

   private static final class State {
      boolean on;
      String reason = "";
      String by = "";
      long since;
   }
}
