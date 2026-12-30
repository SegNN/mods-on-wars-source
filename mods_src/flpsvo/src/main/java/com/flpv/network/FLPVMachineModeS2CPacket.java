package com.flpv.network;

import com.flpv.client.gui.economy.FLPVMachineModeScreen;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVMachineModeS2CPacket(
   int machineId, int current, int[] quota, int[] dollars, int[] materials, int[] seconds, int hourCap, int hourRoom, int[] goals
) {
   public static final int MODES = 3;
   public static final int GOALS = 2;
   public static final int FIGURES = 6;
   public static final int OPEN = 0;
   public static final int WANTED = 1;
   public static final int FULL = 2;
   public static final int NO_STORE = 3;

   public static void encode(FLPVMachineModeS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.machineId);
      var1.writeByte(var0.current);

      for (int var2 = 0; var2 < 3; var2++) {
         var1.writeVarInt(var0.quota[var2]);
         var1.writeVarInt(var0.dollars[var2]);
         var1.writeVarInt(var0.materials[var2]);
         var1.writeVarInt(var0.seconds[var2]);
      }

      var1.writeVarInt(var0.hourCap);
      var1.writeVarInt(var0.hourRoom);
      var1.writeByte(var0.goals.length);

      for (int var5 : var0.goals) {
         var1.writeVarInt(var5);
      }
   }

   public static FLPVMachineModeS2CPacket decode(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      byte var2 = var0.readByte();
      int[] var3 = new int[3];
      int[] var4 = new int[3];
      int[] var5 = new int[3];
      int[] var6 = new int[3];

      for (int var7 = 0; var7 < 3; var7++) {
         var3[var7] = var0.readVarInt();
         var4[var7] = var0.readVarInt();
         var5[var7] = var0.readVarInt();
         var6[var7] = var0.readVarInt();
      }

      int var11 = var0.readVarInt();
      int var8 = var0.readVarInt();
      int[] var9 = new int[var0.isReadable() ? Math.min(12, var0.readUnsignedByte()) : 0];

      for (int var10 = 0; var10 < var9.length; var10++) {
         var9[var10] = var0.readVarInt();
      }

      return new FLPVMachineModeS2CPacket(var1, var2, var3, var4, var5, var6, var11, var8, var9.length == 12 ? var9 : new int[0]);
   }

   public static void handle(FLPVMachineModeS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FLPVMachineModeScreen.open(var0)));
      var2.setPacketHandled(true);
   }
}
