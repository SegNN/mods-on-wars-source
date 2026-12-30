package com.flpv.ragdoll.net;

import com.flpv.ragdoll.entity.RagdollEntity;
import com.flpv.ragdoll.server.PlayerRagdolls;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public final class FLPVRagdollInteractPacket {
   private final int ragdollEntityId;
   private final FLPVRagdollInteractPacket.Action action;

   public FLPVRagdollInteractPacket(int var1, FLPVRagdollInteractPacket.Action var2) {
      this.ragdollEntityId = var1;
      this.action = var2;
   }

   public static void encode(FLPVRagdollInteractPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.ragdollEntityId);
      var1.writeEnum(var0.action);
   }

   public static FLPVRagdollInteractPacket decode(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      FLPVRagdollInteractPacket.Action var2 = (FLPVRagdollInteractPacket.Action)var0.readEnum(FLPVRagdollInteractPacket.Action.class);
      return new FLPVRagdollInteractPacket(var1, var2);
   }

   public static void handle(FLPVRagdollInteractPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      ServerPlayer var3 = var2.getSender();
      if (var3 == null) {
         var2.setPacketHandled(true);
      } else {
         var2.enqueueWork(() -> {
            if (var3.level().getEntity(var0.ragdollEntityId) instanceof RagdollEntity var3x) {
               if (var0.action == FLPVRagdollInteractPacket.Action.REVIVE_TICK) {
                  PlayerRagdolls.handleReviveTick(var3, var3x);
               } else if (var0.action == FLPVRagdollInteractPacket.Action.REVIVE_CANCEL) {
                  PlayerRagdolls.handleReviveCancel(var3, var3x);
               } else if (var0.action == FLPVRagdollInteractPacket.Action.LOOT_CORPSE) {
                  var3x.openLootMenu(var3);
               }
            }
         });
         var2.setPacketHandled(true);
      }
   }

   public static enum Action {
      REVIVE_TICK,
      REVIVE_CANCEL,
      LOOT_CORPSE;
   }
}
