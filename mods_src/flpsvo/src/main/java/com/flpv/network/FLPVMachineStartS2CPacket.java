package com.flpv.network;

import com.flpv.client.gui.economy.FLPVMachineScreen;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVMachineStartS2CPacket(
   int sessionId, int machineId, int weapon, int glueMs, int limitMs, int game, int mode, int shiftsDone, int quota, boolean weighted
) {
   public FLPVMachineStartS2CPacket(int var1, int var2, int var3, int var4, int var5) {
      this(var1, var2, var3, var4, var5, 0, 0, 0, 10, false);
   }

   public static void encode(FLPVMachineStartS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.sessionId);
      var1.writeVarInt(var0.machineId);
      var1.writeByte(var0.weapon);
      var1.writeVarInt(var0.glueMs);
      var1.writeVarInt(var0.limitMs);
      var1.writeByte(var0.game);
      var1.writeByte(var0.mode);
      var1.writeVarInt(var0.shiftsDone);
      var1.writeVarInt(var0.quota);
      var1.writeBoolean(var0.weighted);
   }

   public static FLPVMachineStartS2CPacket decode(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      int var2 = var0.readVarInt();
      byte var3 = var0.readByte();
      int var4 = var0.readVarInt();
      int var5 = var0.readVarInt();
      return !var0.isReadable()
         ? new FLPVMachineStartS2CPacket(var1, var2, var3, var4, var5)
         : new FLPVMachineStartS2CPacket(var1, var2, var3, var4, var5, var0.readByte(), var0.readByte(), var0.readVarInt(), var0.readVarInt(), var0.readBoolean());
   }

   public static void handle(FLPVMachineStartS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FLPVMachineScreen.open(var0)));
      var2.setPacketHandled(true);
   }
}
