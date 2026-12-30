package com.flpv.network;

import com.flpv.client.FLPVReportData;
import com.flpv.data.ReportData;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record ReportSyncS2CPacket(
   boolean admin, boolean open, int activeTicket, int activeStatus, long cooldownEnd, List<ReportData.Ticket> tickets, List<ReportData.Msg> chat
) {
   public static void encode(ReportSyncS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeBoolean(var0.admin);
      var1.writeBoolean(var0.open);
      var1.writeInt(var0.activeTicket);
      var1.writeInt(var0.activeStatus);
      var1.writeLong(var0.cooldownEnd);
      var1.writeVarInt(var0.tickets.size());

      for (ReportData.Ticket var3 : var0.tickets) {
         var1.writeInt(var3.id());
         var1.writeUtf(var3.sender());
         var1.writeUtf(var3.violator() == null ? "" : var3.violator());
         var1.writeVarInt(var3.status());
         var1.writeUtf(var3.adminName() == null ? "" : var3.adminName());
         var1.writeUtf(var3.message() == null ? "" : var3.message());
         var1.writeUtf(var3.date() == null ? "" : var3.date());
      }

      var1.writeVarInt(var0.chat.size());

      for (ReportData.Msg var6 : var0.chat) {
         var1.writeUtf(var6.sender());
         var1.writeUtf(var6.text());
         var1.writeBoolean(var6.fromAdmin());
      }

      for (ReportData.Msg var7 : var0.chat) {
         var1.writeLong(var7.at());
      }
   }

   public static ReportSyncS2CPacket decode(FriendlyByteBuf var0) {
      boolean var1 = var0.readBoolean();
      boolean var2 = var0.readBoolean();
      int var3 = var0.readInt();
      int var4 = var0.readInt();
      long var5 = var0.readLong();
      int var7 = var0.readVarInt();
      ArrayList var8 = new ArrayList();

      for (int var9 = 0; var9 < var7; var9++) {
         var8.add(
            new ReportData.Ticket(var0.readInt(), var0.readUtf(), var0.readUtf(), var0.readVarInt(), var0.readUtf(), var0.readUtf(), var0.readUtf())
         );
      }

      int var13 = var0.readVarInt();
      ArrayList var10 = new ArrayList();

      for (int var11 = 0; var11 < var13; var11++) {
         var10.add(new ReportData.Msg(var0.readUtf(), var0.readUtf(), var0.readBoolean()));
      }

      if (var0.readableBytes() >= var13 * 8L) {
         for (int var14 = 0; var14 < var13; var14++) {
            ReportData.Msg var12 = (ReportData.Msg)var10.get(var14);
            var10.set(var14, new ReportData.Msg(var12.sender(), var12.text(), var12.fromAdmin(), var0.readLong()));
         }
      }

      return new ReportSyncS2CPacket(var1, var2, var3, var4, var5, var8, var10);
   }

   public static void handle(ReportSyncS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVReportData.handleSync(var0));
      var2.setPacketHandled(true);
   }
}
