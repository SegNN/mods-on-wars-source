package com.flpv.network;

import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVBackendClient;
import com.flpv.server.FLPVUserDataManager;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;

public record PurchaseCasePacket(int caseType) {
   private static final Map<UUID, Long> LAST_PURCHASE = new ConcurrentHashMap<>();

   public static void encode(PurchaseCasePacket var0, FriendlyByteBuf var1) {
      var1.writeInt(var0.caseType());
   }

   public static PurchaseCasePacket decode(FriendlyByteBuf var0) {
      return new PurchaseCasePacket(var0.readInt());
   }

   public static void handle(PurchaseCasePacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var2x = var2.getSender();
         if (var2x != null && FLPVAuthStorage.isAuthenticated(var2x.getUUID())) {
            long var3 = System.currentTimeMillis();
            Long var5 = LAST_PURCHASE.get(var2x.getUUID());
            if (var5 != null && var3 - var5 < 400L) {
               return;
            }

            LAST_PURCHASE.put(var2x.getUUID(), var3);
            int var6 = var0.caseType();
            short var7 = 80;
            if (var6 == 2) {
               var7 = 175;
            } else if (var6 == 0) {
               var7 = 80;
            } else if (var6 == 1) {
               var7 = 80;
            } else if (var6 == 3) {
               var7 = 80;
            } else if (var6 == 10) {
               var7 = 2000;
            } else if (var6 == 11) {
               var7 = 200;
            }

            String var8 = var2x.getGameProfile().getName();
            synchronized (FLPVUserDataManager.class) {
               FLPVUserDataManager.UserData var10 = FLPVUserDataManager.getUserData(var2x.getUUID(), var8);
               if (var10 == null) {
                  return;
               }

               String var11 = FLPVUserDataManager.coinSpendRefusal(var2x, var10);
               if (var11 != null) {
                  var2x.sendSystemMessage(Component.literal("§c" + var11));
                  return;
               }

               if (var10.coins < var7) {
                  FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var2x), new FLPVPurchaseResultPacket(var6, false));
               } else {
                  var10.coins -= var7;
                  if (var6 == 10) {
                     var10.inventory.add(new FLPVUserDataManager.ItemData("Нашивка ССО (Спецназ)", "COVERT", "Патч", "centurion_patch", null, 1));
                  } else if (var6 == 11) {
                     long var12 = System.currentTimeMillis();
                     int var14 = (int)(Math.random() * 900.0) + 100;
                     String var15 = "custom_patch_" + var12 + "_" + var14;
                     int var16 = 1;

                     for (FLPVUserDataManager.ItemData var18 : var10.inventory) {
                        if (var18.patchId != null && var18.patchId.startsWith("custom_patch_")) {
                           var16++;
                        }
                     }

                     for (String var25 : var10.equippedItems) {
                        if (var25.contains("нашивка") || var25.contains("Нашивка")) {
                           var16++;
                        }
                     }

                     var10.inventory.add(new FLPVUserDataManager.ItemData("Пустая нашивка #" + var16, "COVERT", "Патч", var15, null, 1));
                  } else {
                     byte var22 = 30;
                     String var13;
                     String var21;
                     if (var6 == 2) {
                        var21 = "Кейс Ножевой";
                        var13 = "COVERT";
                        var22 = -1;
                     } else if (var6 == 0) {
                        var21 = "Кейс Обвесы";
                        var13 = "UNCOMMON";
                        var22 = 30;
                     } else if (var6 == 1) {
                        var21 = "Кейс Тех.обвесы";
                        var13 = "CLASSIFIED";
                        var22 = 30;
                     } else {
                        var21 = "Кейс Доп.оружие";
                        var13 = "COVERT";
                        var22 = 30;
                     }

                     var10.inventory.add(new FLPVUserDataManager.ItemData(var21, var13, "Контейнер", null, null, 1, var22));
                  }

                  FLPVUserDataManager.saveUserData(var8, var10);
                  FLPVBackendClient.syncUserDataAsync(var8, var10);
                  FLPVUserDataManager.triggerSync(var2x);
                  FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var2x), new FLPVPurchaseResultPacket(var6, true));
               }
            }
         }
      });
      var2.setPacketHandled(true);
   }
}
