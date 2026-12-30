package com.flpv.network;

import com.flpv.FLPVSoundEvents;
import com.flpv.WalkieTalkieUtil;
import com.flpv.server.FLPVAuthStorage;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVActivateKeyPressedPacket() {
   public static void encode(FLPVActivateKeyPressedPacket var0, FriendlyByteBuf var1) {
   }

   public static FLPVActivateKeyPressedPacket decode(FriendlyByteBuf var0) {
      return new FLPVActivateKeyPressedPacket();
   }

   public static void handle(FLPVActivateKeyPressedPacket var0, Supplier<Context> var1) {
      ((Context)var1.get())
         .enqueueWork(
            () -> {
               ServerPlayer var1x = ((Context)var1.get()).getSender();
               if (var1x != null && FLPVAuthStorage.isAuthenticated(var1x.getUUID())) {
                  ItemStack var2 = WalkieTalkieUtil.getOptimalWalkieTalkieRange(var1x);
                  if (var2 != null && var2.hasTag() && var2.getTag() != null) {
                     boolean var3 = var2.getTag().getBoolean("walkietalkie.activate");
                     var2.getTag().putBoolean("walkietalkie.activate", !var3);
                     WalkieTalkieUtil.playLocalWalkieTalkieSound(
                        var1x.level(),
                        var1x.getX(),
                        var1x.getY(),
                        var1x.getZ(),
                        var3 ? (SoundEvent)FLPVSoundEvents.OFF_SOUND_EVENT.get() : (SoundEvent)FLPVSoundEvents.ON_SOUND_EVENT.get(),
                        SoundSource.PLAYERS,
                        0.5F,
                        1.0F
                     );
                  }
               }
            }
         );
      ((Context)var1.get()).setPacketHandled(true);
   }
}
