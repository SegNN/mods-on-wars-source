package com.flpv.network;

import com.flpv.client.heads.ClientHeads;
import com.flpv.heads.HeadFormat;
import java.io.ByteArrayOutputStream;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVHeadS2CPacket(UUID player, int side, String hash, byte[] pixels) {
   public static void encode(FLPVHeadS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeUUID(var0.player);
      var1.writeByte(var0.side);
      var1.writeBytes(HeadFormat.hashToBytes(var0.hash));
      var1.writeByteArray(deflate(var0.pixels));
   }

   public static FLPVHeadS2CPacket decode(FriendlyByteBuf var0) {
      UUID var1 = var0.readUUID();
      short var2 = var0.readUnsignedByte();
      byte[] var3 = new byte[20];
      var0.readBytes(var3);
      byte[] var4 = var0.readByteArray(8192);
      return new FLPVHeadS2CPacket(var1, var2, HeadFormat.hashFromBytes(var3), inflate(var4));
   }

   public static void handle(FLPVHeadS2CPacket var0, Supplier<Context> var1) {
      ((Context)var1.get())
         .enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> ClientHeads.onUpdate(var0.player, var0.side, var0.hash, var0.pixels)));
      ((Context)var1.get()).setPacketHandled(true);
   }

   static byte[] deflate(byte[] var0) {
      Deflater var1 = new Deflater(9);

      byte[] var4;
      try {
         var1.setInput(var0);
         var1.finish();
         ByteArrayOutputStream var2 = new ByteArrayOutputStream(var0.length / 2 + 16);
         byte[] var3 = new byte[1024];

         while (!var1.finished()) {
            var2.write(var3, 0, var1.deflate(var3));
         }

         var4 = var2.toByteArray();
      } finally {
         var1.end();
      }

      return var4;
   }

   static byte[] inflate(byte[] var0) {
      Inflater var1 = new Inflater();

      Object var12;
      try {
         var1.setInput(var0);
         byte[] var2 = new byte[4096];
         int var11 = 0;

         while (var11 < var2.length && !var1.finished()) {
            int var4 = var1.inflate(var2, var11, var2.length - var11);
            if (var4 == 0 && (var1.needsInput() || var1.needsDictionary())) {
               break;
            }

            var11 += var4;
         }

         if (var11 == 4096) {
            int var13 = var1.inflate(new byte[1]);
            return var13 == 0 && var1.finished() ? var2 : null;
         }

         var12 = null;
      } catch (DataFormatException var9) {
         return null;
      } finally {
         var1.end();
      }

      return (byte[])var12;
   }
}
