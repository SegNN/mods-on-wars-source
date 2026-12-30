package com.flpv.network;

import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVPromotion;
import com.flpv.server.network.ServerNetworkHelper;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVPromotionSignC2SPacket(String targetPlayerName, String taskId) {
   public static void encode(FLPVPromotionSignC2SPacket var0, FriendlyByteBuf var1) {
      var1.writeUtf(var0.targetPlayerName != null ? var0.targetPlayerName : "");
      var1.writeUtf(var0.taskId != null ? var0.taskId : "");
   }

   public static FLPVPromotionSignC2SPacket decode(FriendlyByteBuf var0) {
      return new FLPVPromotionSignC2SPacket(var0.readUtf(64), var0.readUtf(64));
   }

   public static void handle(FLPVPromotionSignC2SPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(
         () -> {
            ServerPlayer var2x = var2.getSender();
            if (var2x != null && var2x.server != null && FLPVAuthStorage.isAuthenticated(var2x.getUUID())) {
               ServerPlayer var3 = var2x.server.getPlayerList().getPlayerByName(var0.targetPlayerName);
               if (var3 == null) {
                  var2x.sendSystemMessage(Component.literal("§c[Рапорт] Игрок не найден или не в сети."));
               } else {
                  FLPVPromotion.SignResult var4 = FLPVPromotion.sign(var2x, var3, var0.taskId);
                  switch (var4) {
                     case OK:
                        var2x.sendSystemMessage(Component.literal("§a[Рапорт] Вы успешно подписали рапорт бойца §e" + var3.getGameProfile().getName() + "§a!"));
                        var3.sendSystemMessage(Component.literal("§6[Рапорт] Офицер §e" + var2x.getGameProfile().getName() + " §6подписал ваше задание в отчётной книге."));
                        ServerNetworkHelper.updateReportBook(var2x, FLPVPromotion.buildView(var3));
                        ServerNetworkHelper.updateReportBook(var3, FLPVPromotion.buildView(var3));
                        break;
                     case COOLDOWN:
                        var2x.sendSystemMessage(
                           Component.literal(
                              "§e[Рапорт] Этому бойцу уже ставили штамп недавно: следующий можно через "
                                 + FLPVPromotion.stampWaitSeconds(var3.getUUID())
                                 + " с (не чаще раза в 3 минуты)."
                           )
                        );
                        break;
                     case ALREADY_SIGNED:
                        var2x.sendSystemMessage(Component.literal("§e[Рапорт] Вы уже подписали это задание ранее."));
                        break;
                     case ALREADY_COMPLETE:
                        var2x.sendSystemMessage(Component.literal("§e[Рапорт] Задание уже полностью выполнено."));
                        break;
                     case LOW_RANK:
                        var2x.sendSystemMessage(Component.literal("§c[Рапорт] Ваше звание недостаточно для подтверждения этого норматива."));
                        break;
                     case FACTION_MISMATCH:
                        var2x.sendSystemMessage(Component.literal("§c[Рапорт] Вы можете подписывать рапорты только бойцам своей фракции."));
                        break;
                     case SELF_SIGN:
                        var2x.sendSystemMessage(Component.literal("§c[Рапорт] Вы не можете подписать рапорт самому себе."));
                        break;
                     case WRONG_TYPE:
                        var2x.sendSystemMessage(Component.literal("§c[Рапорт] Этот норматив не требует подписи (учитывается автоматически)."));
                        break;
                     default:
                        var2x.sendSystemMessage(Component.literal("§c[Рапорт] Не удалось подписать задание."));
                  }
               }
            }
         }
      );
      var2.setPacketHandled(true);
   }
}
