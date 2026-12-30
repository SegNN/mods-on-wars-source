package com.flpv.network;

import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVUserDataManager;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record SyncEquippedKnifePacket(String knifeId) {
   private static final int MAX_KNIFE_ID_LENGTH = 64;

   public static void encode(SyncEquippedKnifePacket var0, FriendlyByteBuf var1) {
      var1.writeUtf(var0.knifeId() == null ? "" : var0.knifeId(), 64);
   }

   public static SyncEquippedKnifePacket decode(FriendlyByteBuf var0) {
      return new SyncEquippedKnifePacket(var0.readUtf(64));
   }

   public static void handle(SyncEquippedKnifePacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var2x = var2.getSender();
         if (var2x != null && FLPVAuthStorage.isAuthenticated(var2x.getUUID())) {
            String var3 = var0.knifeId() == null ? "" : var0.knifeId().trim();
            if (!var3.isEmpty() && !var3.matches("[A-Za-z0-9_.:-]{1,64}")) {
               return;
            }

            FLPVUserDataManager.UserData var4 = FLPVUserDataManager.getUserData(var2x.getUUID(), var2x.getGameProfile().getName());
            if (var3.isEmpty()) {
               FLPVServerEvents.EQUIPPED_KNIVES.remove(var2x.getUUID());
            } else {
               boolean var5 = false;

               for (FLPVUserDataManager.ItemData var7 : var4.inventory) {
                  if (var3.equals(var7.knifeId) && var7.count > 0) {
                     var5 = true;
                     break;
                  }
               }

               if (!var5) {
                  return;
               }

               FLPVServerEvents.EQUIPPED_KNIVES.put(var2x.getUUID(), var3);
            }

            var4.equippedKnife = var3;
            FLPVUserDataManager.saveUserData(var2x.getGameProfile().getName(), var4);
            FLPVUserDataManager.triggerSync(var2x);
         }
      });
      var2.setPacketHandled(true);
   }
}
