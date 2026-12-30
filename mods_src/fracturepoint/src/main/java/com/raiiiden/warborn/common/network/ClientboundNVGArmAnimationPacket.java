package com.raiiiden.warborn.common.network;

import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent.Context;

public class ClientboundNVGArmAnimationPacket {
   public final int entityId;
   public final boolean start;

   public ClientboundNVGArmAnimationPacket(int entityId, boolean start) {
      this.entityId = entityId;
      this.start = start;
   }

   public ClientboundNVGArmAnimationPacket(FriendlyByteBuf buf) {
      this.entityId = buf.readInt();
      this.start = buf.readBoolean();
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeInt(this.entityId);
      buf.writeBoolean(this.start);
   }

   public static void handle(ClientboundNVGArmAnimationPacket msg, Supplier<Context> ctx) {
      ctx.get().enqueueWork(() -> {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            Entity entity = mc.level.getEntity(msg.entityId);
            if (entity != null) {
               if (msg.start) {
                  entity.getPersistentData().putInt("NVG_ANIM_TICK", 1);
               } else {
                  entity.getPersistentData().putInt("NVG_ANIM_TICK", 0);
               }
            }
         }
      });
      ctx.get().setPacketHandled(true);
   }
}
