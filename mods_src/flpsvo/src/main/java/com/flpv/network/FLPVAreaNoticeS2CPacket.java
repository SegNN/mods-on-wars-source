package com.flpv.network;

import com.flpv.client.hud.FLPVAreaHud;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVAreaNoticeS2CPacket(int mode, int kind, int team, int seconds, int total, String label) {
   public static final int CLEAR = 0;
   public static final int ENTER = 1;
   public static final int WARN = 2;

   public FLPVAreaNoticeS2CPacket(int var1, int var2, int var3, int var4, int var5) {
      this(var1, var2, var3, var4, var5, "");
   }

   public static void encode(FLPVAreaNoticeS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeByte(var0.mode);
      var1.writeByte(var0.kind);
      var1.writeByte(var0.team);
      var1.writeVarInt(var0.seconds);
      var1.writeVarInt(var0.total);
      var1.writeUtf(var0.label == null ? "" : var0.label, 40);
   }

   public static FLPVAreaNoticeS2CPacket decode(FriendlyByteBuf var0) {
      byte var1 = var0.readByte();
      byte var2 = var0.readByte();
      byte var3 = var0.readByte();
      int var4 = var0.readVarInt();
      int var5 = var0.readVarInt();
      return new FLPVAreaNoticeS2CPacket(var1, var2, var3, var4, var5, var0.isReadable() ? var0.readUtf(40) : "");
   }

   public static void handle(FLPVAreaNoticeS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(
         () -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FLPVAreaHud.accept(var0.mode, var0.kind, var0.team, var0.seconds, var0.total, var0.label))
      );
      var2.setPacketHandled(true);
   }
}
