package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.contracts.FLPVDailyContracts;
import com.flpv.pass.FLPVBattlePass;
import com.flpv.server.admin.FLPVActionLog;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVBroadcast {
   public static final int DONATE_EVERY_TICKS = 72000;
   public static final int PASS_EVERY_TICKS = 36000;
   public static final String SITE_URL = "https://frontpole.ru";
   public static final String[] PASS_COMMANDS = new String[]{"bp", "бп", "battlepass", "батлпасс"};
   public static final String CARD_MARK = "flpv:announce:";
   public static final String KIND_INFO = "info";
   public static final String KIND_ALERT = "alert";
   public static final String KIND_DONATE = "donate";
   public static final String KIND_PASS = "pass";

   private FLPVBroadcast() {
   }

   @SubscribeEvent
   public static void register(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("broadcast").requires(var0x -> var0x.hasPermission(2)))
               .then(
                  Commands.argument("text", StringArgumentType.greedyString())
                     .executes(var0x -> broadcast((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "text")))
               )
         );

      for (String var4 : PASS_COMMANDS) {
         var0.getDispatcher()
            .register(
               (LiteralArgumentBuilder)Commands.literal(var4)
                  .executes(
                     var0x -> {
                        ((CommandSourceStack)var0x.getSource())
                           .sendSuccess(
                              () -> Component.literal("§6[Батлпасс] §fОткрывается в планшете (приложение «Батлпасс») и на Esc, вкладка «Батлпасс»."), false
                           );
                        return 1;
                     }
                  )
            );
      }
   }

   private static int broadcast(CommandSourceStack var0, String var1) {
      String var2 = var1.replace('&', '§').trim();
      if (var2.isEmpty()) {
         var0.sendFailure(Component.literal("Пустое объявление."));
         return 0;
      } else {
         MinecraftServer var3 = var0.getServer();
         String var4 = var0.getEntity() instanceof ServerPlayer var5 ? var5.getGameProfile().getName() : "Сервер";
         send(var3, var2);
         FLPVActionLog.log(var4, "", "объявление серверу", var2);
         FLPV.LOGGER.info("[FLPV] broadcast by {}: {}", var4, var2);
         return 1;
      }
   }

   public static Component card(String var0, String var1, String var2) {
      boolean var3 = "alert".equals(var0);
      MutableComponent var4 = Component.literal(var1)
         .withStyle(var2x -> var2x.withColor(var3 ? 15224890 : 14469544).withInsertion("flpv:announce:" + var0 + ":head"));
      MutableComponent var5 = Component.literal("\n" + var2).withStyle(var1x -> var1x.withColor(15722198).withInsertion("flpv:announce:" + var0 + ":body"));
      return Component.empty().append(var4).append(var5);
   }

   public static void send(MinecraftServer var0, String var1) {
      Component var2 = card("info", "ОБЪЯВЛЕНИЕ", var1);

      for (ServerPlayer var4 : var0.getPlayerList().getPlayers()) {
         var4.sendSystemMessage(var2);
         var4.connection.send(new ClientboundSetTitlesAnimationPacket(10, 80, 20));
         var4.connection.send(new ClientboundSetTitleTextPacket(Component.literal("§6§lОБЪЯВЛЕНИЕ")));
         var4.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("§f" + (var1.length() > 60 ? var1.substring(0, 57) + "..." : var1))));
         var4.playNotifySound((SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.MASTER, 0.6F, 1.0F);
      }
   }

   @SubscribeEvent
   public static void tick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         MinecraftServer var1 = var0.getServer();
         if (var1 != null) {
            if (var1.getTickCount() % 36000 == 9000) {
               remindPass(var1);
            }

            if (var1.getTickCount() % 72000 == 36000) {
               if (var1.getPlayerList().getPlayerCount() != 0) {
                  Component var2 = donateReminder();

                  for (ServerPlayer var4 : var1.getPlayerList().getPlayers()) {
                     var4.sendSystemMessage(var2);
                  }
               }
            }
         }
      }
   }

   public static void remindPass(MinecraftServer var0) {
      for (ServerPlayer var2 : var0.getPlayerList().getPlayers()) {
         try {
            Component var3 = FLPVAuthStorage.isAuthenticated(var2.getUUID()) ? passReminder(var2) : null;
            if (var3 != null) {
               var2.sendSystemMessage(var3);
            }
         } catch (Throwable var4) {
            FLPV.LOGGER.warn("[FLPV] the card of the pass failed: {}", var4.toString());
         }
      }
   }

   public static Component passReminder(ServerPlayer var0) {
      FLPVBattlePass.Brief var1 = FLPVBattlePass.brief(var0);
      if (var1 == null) {
         return null;
      } else {
         int[] var2 = FLPVDailyContracts.doneOf(var0);
         String var3 = "flpv:announce:pass";
         String var4 = ":" + var1.level() + ":" + var1.percent();
         String var5 = var1.season().isEmpty() ? "" : " «" + var1.season().charAt(0) + var1.season().substring(1).toLowerCase(Locale.ROOT) + "»";
         String var6 = var1.level() >= var1.last() ? "Пройден до конца" : "До уровня " + (var1.level() + 1) + ": " + var1.left() + " XP";
         String var7 = var1.rewards() > 0 ? "ждут награды: " + var1.rewards() : (var2[1] > 0 ? "задания дня: " + var2[0] + " из " + var2[1] : "");
         MutableComponent var8 = Component.literal("/bp")
            .withStyle(
               var1x -> var1x.withColor(1380621)
                  .withInsertion(var3 + ":foot:btn")
                  .withClickEvent(new ClickEvent(Action.RUN_COMMAND, "/bp"))
                  .withHoverEvent(new HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.literal("Открыть батлпасс")))
            );
         return Component.empty()
            .append(Component.literal(" ").withStyle(var2x -> var2x.withInsertion(var3 + ":top" + var4)))
            .append(Component.literal("\n Батлпасс" + var5).withStyle(var1x -> var1x.withColor(16777215).withInsertion(var3 + ":head")))
            .append(Component.literal("\n " + var6).withStyle(var1x -> var1x.withColor(12575733).withInsertion(var3 + ":body")))
            .append(
               Component.literal(var7.isEmpty() ? "" : ", " + var7)
                  .withStyle(var2x -> var2x.withColor(var1.rewards() > 0 ? 16766554 : 12575733).withInsertion(var3 + ":body"))
            )
            .append(Component.literal("\n ").withStyle(var2x -> var2x.withInsertion(var3 + ":bar" + var4)))
            .append(Component.literal("\n Открыть:  ").withStyle(var1x -> var1x.withColor(14469544).withInsertion(var3 + ":foot")))
            .append(var8)
            .append(Component.literal("   в планшете или на Esc").withStyle(var1x -> var1x.withColor(14469544).withInsertion(var3 + ":foot")))
            .append(Component.literal("\n ").withStyle(var1x -> var1x.withInsertion(var3 + ":end")));
      }
   }

   public static Component donateReminder() {
      String var0 = "flpv:announce:donate";
      MutableComponent var1 = Component.literal("\n FP-коины").withStyle(var1x -> var1x.withColor(16766554).withInsertion(var0 + ":body"));
      MutableComponent var2 = Component.literal(" — это снаряжение, аксессуары и статусы!")
         .withStyle(var1x -> var1x.withColor(16774364).withInsertion(var0 + ":body"));
      MutableComponent var3 = Component.literal("/donate")
         .withStyle(
            var1x -> var1x.withColor(2759686)
               .withInsertion(var0 + ":foot:btn")
               .withClickEvent(new ClickEvent(Action.RUN_COMMAND, "/donate"))
               .withHoverEvent(new HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.literal("Открыть маркет")))
         );
      MutableComponent var4 = Component.literal("frontpole.ru")
         .withStyle(
            var1x -> var1x.withColor(2759686)
               .withInsertion(var0 + ":foot:btn")
               .withClickEvent(new ClickEvent(Action.OPEN_URL, "https://frontpole.ru"))
               .withHoverEvent(new HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.literal("Открыть сайт FrontPole")))
         );
      return Component.empty()
         .append(Component.literal(" ").withStyle(var1x -> var1x.withInsertion(var0 + ":top")))
         .append(Component.literal("\n Хочешь поддержать сервер?").withStyle(var1x -> var1x.withColor(16771496).withInsertion(var0 + ":head")))
         .append(var1)
         .append(var2)
         .append(Component.literal("\n Напиши  ").withStyle(var1x -> var1x.withColor(14270602).withInsertion(var0 + ":foot")))
         .append(var3)
         .append(Component.literal("   или заходи на  ").withStyle(var1x -> var1x.withColor(14270602).withInsertion(var0 + ":foot")))
         .append(var4)
         .append(Component.literal("\n ").withStyle(var1x -> var1x.withInsertion(var0 + ":end")));
   }
}
