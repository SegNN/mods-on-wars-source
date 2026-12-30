package com.flpv.network;

import com.flpv.apps.FLPVBank;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVBackendClient;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.FLPVWalletOutbox;
import com.fpsvo.campaign.SvoCampaign;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record ConvertCoinsC2SPacket(int coinsAmount) {
   public static final int RATE_COIN_TO_DOLLARS = 15;
   public static final int COIN_RUB_PRICE = 5;

   public static void encode(ConvertCoinsC2SPacket var0, FriendlyByteBuf var1) {
      var1.writeInt(var0.coinsAmount());
   }

   public static ConvertCoinsC2SPacket decode(FriendlyByteBuf var0) {
      return new ConvertCoinsC2SPacket(var0.readInt());
   }

   public static void handle(ConvertCoinsC2SPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(
         () -> {
            ServerPlayer var2x = var2.getSender();
            if (var2x != null && FLPVAuthStorage.isAuthenticated(var2x.getUUID())) {
               if (!SvoCampaign.fpExchange()) {
                  var2x.sendSystemMessage(Component.literal("§c[FLPV] Обмен FP на доллары в этом вайпе отключён: доллары зарабатываются службой."));
               } else {
                  int var3 = var0.coinsAmount();
                  if (var3 <= 0) {
                     var2x.sendSystemMessage(Component.literal("§c[ОБМЕН] Укажите корректное количество монет!"));
                  } else {
                     String var4 = var2x.getGameProfile().getName();
                     FLPVUserDataManager.UserData var5 = FLPVUserDataManager.getUserData(var2x.getUUID(), var4);
                     if (var5 == null) {
                        var2x.sendSystemMessage(Component.literal("§c[ОБМЕН] Ошибка загрузки данных профиля!"));
                     } else if (var5.coins < var3) {
                        var2x.sendSystemMessage(
                           Component.literal("§c[ОБМЕН] Недостаточно золотых монет! Требуется: §e" + var3 + " ⛃§c, у вас: §e" + var5.coins + " ⛃")
                        );
                     } else {
                        String var6 = FLPVUserDataManager.coinSpendRefusal(var2x, var5);
                        if (var6 != null) {
                           var2x.sendSystemMessage(Component.literal("§c[ОБМЕН] " + var6));
                        } else if (FLPVUserDataManager.isProfileSyncPending(var4)) {
                           var2x.sendSystemMessage(Component.literal("§c[ОБМЕН] Профиль ещё загружается, подождите несколько секунд."));
                        } else {
                           long var7 = (long)var3 * FLPVBank.rate();
                           if (var7 <= 2147483647L && var5.dollars + var7 <= 2147483647L) {
                              FLPVBank.note(var4, "Обмен " + var3 + " FP");
                              var5.coins -= var3;
                              var5.dollars += (int)var7;

                              try (FLPVWalletOutbox.Scope var14 = FLPVWalletOutbox.reason("exchange")) {
                                 FLPVUserDataManager.saveUserData(var4, var5);
                              }

                              FLPVBackendClient.syncUserDataAsync(var4, var5);
                              FLPVUserDataManager.triggerSync(var2x);
                              String var15 = String.format(Locale.US, "%,d$", var7);
                              String var10 = String.format(Locale.US, "%,d$", var5.dollars);
                              var2x.sendSystemMessage(
                                 Component.literal(
                                    "§6★ [ОБМЕН ВАЛЮТЫ] §fУспешно обменяно: §e-"
                                       + var3
                                       + " ⛃ §7-> §a+"
                                       + var15
                                       + " §7(Баланс: §a"
                                       + var10
                                       + "§7, Остаток монет: §e"
                                       + var5.coins
                                       + " ⛃§7)"
                                 )
                              );
                           } else {
                              long var9 = Math.max(0L, (2147483647L - var5.dollars) / Math.max(1, FLPVBank.rate()));
                              var2x.sendSystemMessage(Component.literal("§c[ОБМЕН] Баланс долларов не вместит столько. Можно обменять не больше §e" + var9 + " ⛃§c."));
                           }
                        }
                     }
                  }
               }
            }
         }
      );
      var2.setPacketHandled(true);
   }
}
