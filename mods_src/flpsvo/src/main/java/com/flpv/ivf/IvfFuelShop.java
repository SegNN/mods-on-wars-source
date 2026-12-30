package com.flpv.ivf;

import com.flpv.apps.FLPVBank;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVPriceBook;
import com.flpv.kpz.FLPVKpz;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.supplier.FLPVGrid;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class IvfFuelShop {
   public static final int PRICE = 30;
   public static final long COOLDOWN_MS = 60000L;
   public static final String[] ROOTS = new String[]{"заправка", "fuel", "zapravka"};
   private static final Map<UUID, Long> LAST = new ConcurrentHashMap<>();

   public static int price() {
      return FLPVPriceBook.scaleInt(30L);
   }

   private IvfFuelShop() {
   }

   public static String buy(ServerPlayer var0) {
      Entity var1 = IvfFleet.ridden(var0);
      if (var1 == null) {
         return "Сядьте в технику (IVF), бак которой нужно заправить.";
      } else if (IvfFleet.isDestroyed(var1) || IvfFleet.isWreck(var1)) {
         return "Техника уничтожена: заправлять нечего.";
      } else if (!FLPVKpz.isCuffed(var0.getUUID()) && !FLPVKpz.isJailed(var0.getUUID())) {
         FLPVTeam var2 = FLPVTeams.teamOf(var0);
         if (!var2.isPlayable()) {
            return "Сначала выберите сторону.";
         } else {
            FLPVTeam var3;
            try {
               var3 = FLPVGrid.ownerAt(var1.getX(), var1.getZ());
            } catch (Throwable var11) {
               var3 = FLPVTeam.NONE;
            }

            if (var3 != var2) {
               return "Заправка только на квадрате вашей стороны.";
            } else if (IvfFleet.speed(var1) > 1.0) {
               return "Остановите технику, чтобы заправиться.";
            } else {
               long var4 = System.currentTimeMillis();
               Long var6 = LAST.get(var1.getUUID());
               if (var6 != null && var4 - var6 < 60000L) {
                  return "Эту технику только что заправили: ещё " + (var6 + 60000L - var4 + 999L) / 1000L + " с.";
               } else {
                  synchronized (FLPVUserDataManager.class) {
                     FLPVUserDataManager.UserData var8 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
                     if (var8 == null) {
                        return "Данные игрока недоступны.";
                     }

                     int var9 = price();
                     if (var8.dollars < var9) {
                        return "Полный бак стоит " + var9 + " $, у вас " + var8.dollars + " $.";
                     }

                     if (!IvfFleet.setFuel(var1, 1.0)) {
                        return "Эту технику так не заправить (старая версия IVF).";
                     }

                     FLPVBank.note(var0.getGameProfile().getName(), "Заправка");
                     var8.dollars -= var9;
                     FLPVUserDataManager.saveUserData(var0.getUUID(), var8);
                  }

                  LAST.put(var1.getUUID(), var4);
                  FLPVUserDataManager.triggerSync(var0);
                  return null;
               }
            }
         }
      } else {
         return "Задержанный (в наручниках или в КПЗ) не распоряжается деньгами.";
      }
   }

   @SubscribeEvent
   public static void commands(RegisterCommandsEvent var0) {
      for (String var4 : ROOTS) {
         var0.getDispatcher().register((LiteralArgumentBuilder)Commands.literal(var4).executes(var0x -> run((CommandSourceStack)var0x.getSource())));
      }
   }

   private static int run(CommandSourceStack var0) throws CommandSyntaxException {
      ServerPlayer var1 = var0.getPlayerOrException();
      String var2 = buy(var1);
      if (var2 != null) {
         var0.sendFailure(Component.literal("§c[Заправка] " + var2));
         return 0;
      } else {
         var1.sendSystemMessage(Component.literal("§a[Заправка] §fБак полный. Списано §e" + price() + " $§f."));
         return 1;
      }
   }
}
