package com.flpv.network;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class ScreenshotListPacket {
   private final List<ScreenshotListPacket.Entry> entries;

   public ScreenshotListPacket(List<ScreenshotListPacket.Entry> var1) {
      this.entries = var1;
   }

   public ScreenshotListPacket(FriendlyByteBuf var1) {
      int var2 = var1.readInt();
      this.entries = new ArrayList<>(var2);

      for (int var3 = 0; var3 < var2; var3++) {
         this.entries.add(new ScreenshotListPacket.Entry(var1));
      }
   }

   public void encode(FriendlyByteBuf var1) {
      var1.writeInt(this.entries.size());

      for (ScreenshotListPacket.Entry var3 : this.entries) {
         var3.toBytes(var1);
      }
   }

   public static void handle(ScreenshotListPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
         try {
            Class var2 = Class.forName("com.flpv.client.screenshot.ClientScreenshotPacketHandler");
            var2.getMethod("handleScreenshotList", ScreenshotListPacket.class, Supplier.class).invoke(null, var0, var1);
         } catch (Exception var3) {
            var3.printStackTrace();
         }
      }));
      ((Context)var1.get()).setPacketHandled(true);
   }

   public List<ScreenshotListPacket.Entry> getEntries() {
      return this.entries;
   }

   public static class Entry {
      private final String filename;
      private final String playerName;
      private final String dateTime;
      private final long fileSize;

      public Entry(String var1, String var2, String var3, long var4) {
         this.filename = var1;
         this.playerName = var2;
         this.dateTime = var3;
         this.fileSize = var4;
      }

      public Entry(FriendlyByteBuf var1) {
         this.filename = var1.readUtf();
         this.playerName = var1.readUtf();
         this.dateTime = var1.readUtf();
         this.fileSize = var1.readLong();
      }

      public void toBytes(FriendlyByteBuf var1) {
         var1.writeUtf(this.filename);
         var1.writeUtf(this.playerName);
         var1.writeUtf(this.dateTime);
         var1.writeLong(this.fileSize);
      }

      public String getFilename() {
         return this.filename;
      }

      public String getPlayerName() {
         return this.playerName;
      }

      public String getDateTime() {
         return this.dateTime;
      }

      public long getFileSize() {
         return this.fileSize;
      }
   }
}
