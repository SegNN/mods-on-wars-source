package com.flpv.inbound.compat.mc120;

import net.minecraft.resources.ResourceLocation;

public interface CustomPacketPayload {
   CustomPacketPayload.Type<? extends CustomPacketPayload> type();

   public record Type<T extends CustomPacketPayload>(ResourceLocation id) {
   }
}
