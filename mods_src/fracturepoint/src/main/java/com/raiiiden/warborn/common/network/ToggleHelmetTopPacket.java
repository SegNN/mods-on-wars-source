package com.raiiiden.warborn.common.network;

import com.raiiiden.warborn.common.item.WBArmorItem;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent.Context;

public class ToggleHelmetTopPacket {
   private final boolean open;

   public ToggleHelmetTopPacket(boolean open) {
      this.open = open;
   }

   public ToggleHelmetTopPacket(FriendlyByteBuf buf) {
      this.open = buf.readBoolean();
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeBoolean(this.open);
   }

   public void handle(Supplier<Context> ctx) {
      ctx.get().enqueueWork(() -> {
         ServerPlayer player = ctx.get().getSender();
         if (player != null) {
            ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
            if (helmet.getItem() instanceof WBArmorItem WBArmorItem) {
               WBArmorItem.setTopOpen(helmet, this.open);
            }
         }
      });
      ctx.get().setPacketHandled(true);
   }
}
