package com.flpv.network;

import com.flpv.screen.SpeakerScreenHandler;
import com.flpv.server.FLPVAuthStorage;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVUpdateSpeakerPacket(boolean toggleActivate, double newFrequency) {
   public static void encode(FLPVUpdateSpeakerPacket var0, FriendlyByteBuf var1) {
      var1.writeBoolean(var0.toggleActivate);
      var1.writeDouble(var0.newFrequency);
   }

   public static FLPVUpdateSpeakerPacket decode(FriendlyByteBuf var0) {
      return new FLPVUpdateSpeakerPacket(var0.readBoolean(), var0.readDouble());
   }

   public static void handle(FLPVUpdateSpeakerPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> {
         ServerPlayer var2 = ((Context)var1.get()).getSender();
         if (var2 != null && FLPVAuthStorage.isAuthenticated(var2.getUUID())) {
            if (var2.containerMenu instanceof SpeakerScreenHandler var4) {
               boolean var5 = var4.isActivate();
               double var6 = var4.getFrequency();
               if (var0.toggleActivate) {
                  var5 = !var5;
               }

               if (validFrequency(var0.newFrequency)) {
                  var6 = var0.newFrequency;
               }

               var4.setPropertyDelegate(var5, var6);
            }
         }
      });
      ((Context)var1.get()).setPacketHandled(true);
   }

   private static boolean validFrequency(double var0) {
      return Double.isFinite(var0) && var0 >= 400.0 && var0 <= 500.0;
   }
}
