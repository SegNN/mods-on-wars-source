package com.flpv.network;

import com.flpv.client.gui.screen.WalkieTalkieScreen;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVUpdateWalkieTalkieS2CPacket(ItemStack stack) {
   public static void encode(FLPVUpdateWalkieTalkieS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeItem(var0.stack);
   }

   public static FLPVUpdateWalkieTalkieS2CPacket decode(FriendlyByteBuf var0) {
      return new FLPVUpdateWalkieTalkieS2CPacket(var0.readItem());
   }

   public static void handle(FLPVUpdateWalkieTalkieS2CPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
         WalkieTalkieScreen var1x = WalkieTalkieScreen.getInstance();
         if (var1x != null) {
            var1x.updateButtons(var0.stack);
         }
      }));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
