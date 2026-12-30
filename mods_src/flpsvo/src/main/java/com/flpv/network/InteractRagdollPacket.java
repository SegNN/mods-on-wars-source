package com.flpv.network;

import com.flpv.server.FLPVDeadPlayerLootManager;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent.Context;

public record InteractRagdollPacket(UUID deadPlayerUuid, double x, double y, double z) {
   public static void encode(InteractRagdollPacket var0, FriendlyByteBuf var1) {
      var1.writeBoolean(var0.deadPlayerUuid() != null);
      if (var0.deadPlayerUuid() != null) {
         var1.writeUUID(var0.deadPlayerUuid());
      }

      var1.writeDouble(var0.x());
      var1.writeDouble(var0.y());
      var1.writeDouble(var0.z());
   }

   public static InteractRagdollPacket decode(FriendlyByteBuf var0) {
      UUID var1 = var0.readBoolean() ? var0.readUUID() : null;
      double var2 = var0.readDouble();
      double var4 = var0.readDouble();
      double var6 = var0.readDouble();
      return new InteractRagdollPacket(var1, var2, var4, var6);
   }

   public static void handle(InteractRagdollPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var2x = var2.getSender();
         if (var2x != null && var2x.isAlive()) {
            Vec3 var3 = new Vec3(var0.x(), var0.y(), var0.z());
            if (var2x.position().distanceToSqr(var3) <= 25.0) {
               if (var0.deadPlayerUuid() != null) {
                  if (!FLPVDeadPlayerLootManager.openLootMenu(var2x, var0.deadPlayerUuid())) {
                     FLPVDeadPlayerLootManager.openNearestLootMenu(var2x, var3, 3.5);
                  }
               } else {
                  FLPVDeadPlayerLootManager.openNearestLootMenu(var2x, var3, 3.5);
               }
            }
         }
      });
      var2.setPacketHandled(true);
   }
}
