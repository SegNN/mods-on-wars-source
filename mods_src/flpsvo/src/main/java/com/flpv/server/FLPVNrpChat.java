package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.util.FLPVPlayerText;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
import java.lang.reflect.Field;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVNrpChat {
   public static final double RADIUS = 60.0;

   private FLPVNrpChat() {
   }

   public static MutableComponent line(ServerPlayer var0, String var1) {
      MutableComponent var2 = Component.literal("[НРП] ").withStyle(var0x -> var0x.withColor(9421296));
      if (var0.hasPermissions(2)) {
         var2.append(Component.literal("ADM ").withStyle(var0x -> var0x.withColor(16747130)));
      }

      return var2.append(Component.literal(var0.getGameProfile().getName() + ": (( "))
         .append(FLPVPlayerText.of(var1).withStyle(var0x -> var0x.withColor(15397884)))
         .append(Component.literal(" ))"));
   }

   public static int say(ServerPlayer var0, String var1) {
      var1 = var1 == null ? "" : var1.replaceAll("[§\\p{Cntrl}]", "").trim();
      if (var1.isEmpty()) {
         return 0;
      } else {
         if (var1.length() > 256) {
            var1 = var1.substring(0, 256);
         }

         MutableComponent var2 = line(var0, var1);
         int var3 = 0;

         for (ServerPlayer var5 : var0.server.getPlayerList().getPlayers()) {
            if (var5.level() == var0.level() && var5.distanceToSqr(var0) <= 3600.0 && !FLPVIgnore.hides(var5.getUUID(), var0.getUUID())) {
               var5.sendSystemMessage(var2);
               var3++;
            }
         }

         FLPV.LOGGER.info("[НРП] {}: {}", var0.getGameProfile().getName(), var1);
         return var3;
      }
   }

   public static String rpName(ServerPlayer var0) {
      FLPVUserDataManager.UserData var1 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      String var2 = var1 != null && var1.firstName != null && !var1.firstName.isBlank()
         ? var1.firstName + (var1.lastName != null && !var1.lastName.isBlank() ? " " + var1.lastName : "")
         : var0.getGameProfile().getName();
      var2 = var2.replaceAll("[§&\\p{Cntrl}]", "");
      return var2.length() > 40 ? var2.substring(0, 40) : var2;
   }

   public static MutableComponent rpLine(ServerPlayer var0, FLPVNrpChat.Rp var1, String var2, boolean var3) {
      String var4 = rpName(var0);
      MutableComponent var5 = FLPVPlayerText.of(var2);

      return switch (var1) {
         case ME -> Component.literal("§d* " + var4 + " ").append(var5.withStyle(ChatFormatting.LIGHT_PURPLE));
         case DO -> Component.literal("§b* ").append(var5.withStyle(ChatFormatting.AQUA)).append(Component.literal(" §7(( " + var4 + " ))"));
         case TRY -> Component.literal("§d* " + var4 + " ")
            .append(var5.withStyle(ChatFormatting.LIGHT_PURPLE))
            .append(Component.literal(var3 ? " §a§l[УДАЧНО]" : " §c§l[НЕУДАЧНО]"));
      };
   }

   public static int rp(ServerPlayer var0, FLPVNrpChat.Rp var1, String var2) {
      var2 = var2 == null ? "" : var2.replaceAll("[§\\p{Cntrl}]", "").trim();
      if (var2.isEmpty()) {
         return 0;
      } else {
         if (var2.length() > 200) {
            var2 = var2.substring(0, 200);
         }

         boolean var3 = var1 == FLPVNrpChat.Rp.TRY && ThreadLocalRandom.current().nextBoolean();
         MutableComponent var4 = rpLine(var0, var1, var2, var3);
         String var5 = var0.getGameProfile().getName();
         MutableComponent var6 = var5.equals(rpName(var0)) ? var4 : var4.copy().append(Component.literal(" §7(" + var5 + ")"));
         int var7 = 0;

         for (ServerPlayer var9 : var0.server.getPlayerList().getPlayers()) {
            if (var9.level() == var0.level() && var9.distanceToSqr(var0) <= 3600.0 && !FLPVIgnore.hides(var9.getUUID(), var0.getUUID())) {
               var9.sendSystemMessage(var9.hasPermissions(2) ? var6 : var4);
               var7++;
            }
         }

         FLPV.LOGGER
            .info(
               "[РП /{}] {}: {}{}",
               new Object[]{
                  var1.name().toLowerCase(Locale.ROOT), var0.getGameProfile().getName(), var2, var1 == FLPVNrpChat.Rp.TRY ? (var3 ? " [удачно]" : " [неудачно]") : ""
               }
            );
         return var7;
      }
   }

   private static void removeRoot(CommandDispatcher<?> var0, String var1) {
      try {
         RootCommandNode var2 = var0.getRoot();

         for (String var6 : new String[]{"children", "literals", "arguments"}) {
            Field var7 = CommandNode.class.getDeclaredField(var6);
            var7.setAccessible(true);
            ((Map)var7.get(var2)).remove(var1);
         }
      } catch (Throwable var8) {
         FLPV.LOGGER.warn("[FLPV] /{} of vanilla not replaced: {}", var1, var8.toString());
      }
   }

   private static LiteralArgumentBuilder<CommandSourceStack> rpCommand(String var0, FLPVNrpChat.Rp var1) {
      return (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal(var0)
         .then(Commands.argument("text", StringArgumentType.greedyString()).executes(var1x -> {
            ServerPlayer var2 = ((CommandSourceStack)var1x.getSource()).getPlayerOrException();
            if (!FLPVAuthStorage.isAuthenticated(var2.getUUID())) {
               return 0;
            } else {
               return rp(var2, var1, StringArgumentType.getString(var1x, "text")) > 0 ? 1 : 0;
            }
         }));
   }

   @SubscribeEvent
   public static void register(RegisterCommandsEvent var0) {
      removeRoot(var0.getDispatcher(), "me");
      var0.getDispatcher().register(rpCommand("me", FLPVNrpChat.Rp.ME));
      var0.getDispatcher().register(rpCommand("do", FLPVNrpChat.Rp.DO));
      var0.getDispatcher().register(rpCommand("try", FLPVNrpChat.Rp.TRY));
      var0.getDispatcher()
         .register((LiteralArgumentBuilder)Commands.literal("looc").then(Commands.argument("text", StringArgumentType.greedyString()).executes(var0x -> {
            ServerPlayer var1 = ((CommandSourceStack)var0x.getSource()).getPlayerOrException();
            if (!FLPVAuthStorage.isAuthenticated(var1.getUUID())) {
               return 0;
            } else {
               return say(var1, StringArgumentType.getString(var0x, "text")) > 0 ? 1 : 0;
            }
         })));
   }

   public static enum Rp {
      ME,
      DO,
      TRY;
   }
}
