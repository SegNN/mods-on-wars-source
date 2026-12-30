package com.flpv.client.gui.rp;

import com.flpv.network.interaction.FLPVDocumentSyncPacket;
import com.flpv.network.interaction.FLPVPassportSyncPacket;
import com.flpv.network.interaction.FLPVTradePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class FLPVRPClientHandler {
   public static void handlePassportSync(FLPVPassportSyncPacket var0) {
      Minecraft var1 = Minecraft.getInstance();
      var1.setScreen(
         new FLPVPassportScreen(
            var0.getOwnerUuid(),
            var0.getOwnerName(),
            var0.getFirstName(),
            var0.getLastName(),
            var0.getPassportNumber(),
            var0.getFactionId(),
            var0.getFactionName(),
            var0.getRankIndex(),
            var0.getRankName(),
            var0.isMilitaryTicket(),
            var0.getResidence(),
            var0.getIssueDate(),
            var0.isSelf(),
            var0.getAge(),
            var0.getGender(),
            var0.getSignature(),
            var0.isStamped()
         )
      );
   }

   public static void handleDocumentSync(FLPVDocumentSyncPacket var0) {
      Minecraft var1 = Minecraft.getInstance();
      int var2 = var0.getDocType();
      if (var2 == 1) {
         if (var1.screen instanceof FLPVReportBookScreen) {
            return;
         }

         var1.setScreen(
            new FLPVReportBookScreen(
               var0.getOwnerUuid(),
               var0.getOwnerName(),
               var0.getFactionId(),
               var0.getFactionName(),
               var0.getRankIndex(),
               var0.getRankName(),
               var0.isSelf(),
               var0.getPayload()
            )
         );
      } else if (var2 == 3) {
         var1.setScreen(new FLPVLicenceCardScreen(var0));
      } else if (var2 == 2 || var2 == 4) {
         var1.setScreen(new FLPVWorkBookScreen(var0));
      }
   }

   public static void handleTradeClientPacket(FLPVTradePacket var0) {
      Minecraft var1 = Minecraft.getInstance();
      int var2 = var0.getOp();
      if (var2 == 2) {
         var1.setScreen(new FLPVTradeScreen(var0.getTargetEntityId(), var0.getPartnerUuid(), var0.getPartnerName()));
      } else if (var2 == 4 || var2 == 5 || var2 == 6) {
         if (var1.screen instanceof FLPVTradeScreen var6) {
            var6.handlePartnerUpdate(var0.getOfferDollars(), var0.getOfferCoins(), var0.isReady(), var0.isConfirmed(), var0.getItemSummary(), var2 == 4);
         }
      } else if (var2 == 7) {
         if (var1.screen instanceof FLPVTradeScreen var3) {
            var3.finish(false);
            if (var1.player != null) {
               var1.player.displayClientMessage(Component.literal("§c[ОБМЕН] Сделка была отменена."), true);
            }
         }
      } else if (var2 == 8 && var1.screen instanceof FLPVTradeScreen var5) {
         var5.finish(true);
         if (var1.player != null) {
            var1.player.displayClientMessage(Component.literal("§a[ОБМЕН] Обмен успешно завершён!"), true);
         }
      }
   }
}
