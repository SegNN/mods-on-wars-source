package com.flpv.compat.parcool;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVParCoolS2CPacket(int kind, double value, boolean exhausted, List<String> blocks, String message) {
   public static final int STAMINA = 1;
   public static final int BLACKLIST = 2;

   public static FLPVParCoolS2CPacket stamina(double var0, boolean var2) {
      return new FLPVParCoolS2CPacket(1, var0, var2, List.of(), "");
   }

   public static FLPVParCoolS2CPacket blacklist(List<String> var0, String var1) {
      return new FLPVParCoolS2CPacket(2, 0.0, false, var0, var1);
   }

   public static void encode(FLPVParCoolS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeByte(var0.kind);
      var1.writeDouble(var0.value);
      var1.writeBoolean(var0.exhausted);
      var1.writeVarInt(var0.blocks.size());

      for (String var3 : var0.blocks) {
         var1.writeUtf(var3, 128);
      }

      var1.writeUtf(var0.message, 256);
   }

   public static FLPVParCoolS2CPacket decode(FriendlyByteBuf var0) {
      byte var1 = var0.readByte();
      double var2 = var0.readDouble();
      boolean var4 = var0.readBoolean();
      int var5 = Math.min(var0.readVarInt(), 4096);
      ArrayList var6 = new ArrayList(var5);

      for (int var7 = 0; var7 < var5; var7++) {
         var6.add(var0.readUtf(128));
      }

      return new FLPVParCoolS2CPacket(var1, var2, var4, var6, var0.readUtf(256));
   }

   public static void handle(FLPVParCoolS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FLPVParCoolClient.accept(var0)));
      var2.setPacketHandled(true);
   }
}
