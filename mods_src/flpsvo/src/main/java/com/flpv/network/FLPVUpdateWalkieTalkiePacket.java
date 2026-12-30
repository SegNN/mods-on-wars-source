package com.flpv.network;

import com.flpv.FLPVSoundEvents;
import com.flpv.WalkieTalkieUtil;
import com.flpv.item.WalkieTalkieItem;
import com.flpv.server.FLPVAuthStorage;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVUpdateWalkieTalkiePacket(boolean toggleActivate, boolean toggleMute, double newFrequency) {
   public static void encode(FLPVUpdateWalkieTalkiePacket var0, FriendlyByteBuf var1) {
      var1.writeBoolean(var0.toggleActivate);
      var1.writeBoolean(var0.toggleMute);
      var1.writeDouble(var0.newFrequency);
   }

   public static FLPVUpdateWalkieTalkiePacket decode(FriendlyByteBuf var0) {
      return new FLPVUpdateWalkieTalkiePacket(var0.readBoolean(), var0.readBoolean(), var0.readDouble());
   }

   public static void handle(FLPVUpdateWalkieTalkiePacket var0, Supplier<Context> var1) {
      ((Context)var1.get())
         .enqueueWork(
            () -> {
               ServerPlayer var2 = ((Context)var1.get()).getSender();
               if (var2 != null && FLPVAuthStorage.isAuthenticated(var2.getUUID())) {
                  ItemStack var3 = WalkieTalkieUtil.getWalkieTalkieInHand(var2);
                  if (var3 != null && var3.getItem() instanceof WalkieTalkieItem && var3.hasTag()) {
                     boolean var4 = var3.getTag().getBoolean("walkietalkie.activate");
                     boolean var5 = var3.getTag().getBoolean("walkietalkie.mute");
                     if (var0.toggleActivate) {
                        var4 = !var4;
                        var3.getTag().putBoolean("walkietalkie.activate", var4);
                        WalkieTalkieUtil.playLocalWalkieTalkieSound(
                           var2.level(),
                           var2.getX(),
                           var2.getY(),
                           var2.getZ(),
                           var4 ? (SoundEvent)FLPVSoundEvents.ON_SOUND_EVENT.get() : (SoundEvent)FLPVSoundEvents.OFF_SOUND_EVENT.get(),
                           SoundSource.PLAYERS,
                           0.5F,
                           1.0F
                        );
                     }

                     if (var0.toggleMute) {
                        var5 = !var5;
                        var3.getTag().putBoolean("walkietalkie.mute", var5);
                     }

                     if (validFrequency(var0.newFrequency)) {
                        var3.getTag().putDouble("walkietalkie.frequency", var0.newFrequency);
                     }

                     FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var2), new FLPVUpdateWalkieTalkieS2CPacket(var3));
                  }
               }
            }
         );
      ((Context)var1.get()).setPacketHandled(true);
   }

   private static boolean validFrequency(double var0) {
      return Double.isFinite(var0) && var0 >= 400.0 && var0 <= 500.0;
   }
}
