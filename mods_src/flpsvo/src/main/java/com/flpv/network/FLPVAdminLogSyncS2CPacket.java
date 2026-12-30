package com.flpv.network;

import com.flpv.client.admin.FLPVAdminClientHandler;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogQuery;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVAdminLogSyncS2CPacket(String player, List<FLPVActionLog.Entry> entries, FLPVLogQuery.Summary summary, int sig) {
   public static final int MAX_ENTRIES = 300;
   private static final int ACTION_MAX = 96;
   private static final int DETAILS_MAX = 256;

   public FLPVAdminLogSyncS2CPacket(String var1, List<FLPVActionLog.Entry> var2) {
      this(var1, var2, null, 0);
   }

   private static String cut(String var0, int var1) {
      if (var0 == null) {
         return "";
      } else {
         return var0.length() > var1 ? var0.substring(0, var1) : var0;
      }
   }

   public static void encode(FLPVAdminLogSyncS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeUtf(cut(var0.player, 64), 64);
      int var2 = Math.min(300, var0.entries.size());
      var1.writeVarInt(var2);

      for (int var3 = 0; var3 < var2; var3++) {
         FLPVActionLog.Entry var4 = var0.entries.get(var3);
         var1.writeLong(var4.time());
         var1.writeUtf(cut(var4.actor(), 64), 64);
         var1.writeUtf(cut(var4.target(), 64), 64);
         var1.writeUtf(cut(var4.action(), 96), 96);
         var1.writeUtf(cut(var4.details(), 256), 256);
      }

      for (int var5 = 0; var5 < var2; var5++) {
         FLPVActionLog.Entry var7 = var0.entries.get(var5);
         var1.writeUtf(cut(var7.code(), 40), 40);
         var1.writeUtf(cut(var7.category(), 24), 24);
         var1.writeLong(var7.amount());
         var1.writeUtf(cut(var7.currency(), 8), 8);
         var1.writeUtf(cut(var7.place(), 48), 48);
         var1.writeBoolean(var7.auto());
      }

      FLPVLogQuery.Summary var6 = var0.summary == null ? new FLPVLogQuery.Summary(var2, new long[3], new long[3]) : var0.summary;
      var1.writeVarInt(var6.total());

      for (int var8 = 0; var8 < 3; var8++) {
         var1.writeLong(var6.in()[var8]);
         var1.writeLong(var6.out()[var8]);
      }

      var1.writeInt(var0.sig);
   }

   public static FLPVAdminLogSyncS2CPacket decode(FriendlyByteBuf var0) {
      String var1 = var0.readUtf(64);
      int var2 = Math.min(300, var0.readVarInt());
      long[] var3 = new long[var2];
      String[][] var4 = new String[var2][4];

      for (int var5 = 0; var5 < var2; var5++) {
         var3[var5] = var0.readLong();
         var4[var5][0] = var0.readUtf(64);
         var4[var5][1] = var0.readUtf(64);
         var4[var5][2] = var0.readUtf(96);
         var4[var5][3] = var0.readUtf(256);
      }

      ArrayList var15 = new ArrayList(var2);
      boolean var6 = var0.isReadable();

      for (int var7 = 0; var7 < var2; var7++) {
         if (var6) {
            String var8 = var0.readUtf(40);
            String var9 = var0.readUtf(24);
            long var10 = var0.readLong();
            String var12 = var0.readUtf(8);
            String var13 = var0.readUtf(48);
            boolean var14 = var0.readBoolean();
            var15.add(new FLPVActionLog.Entry(var3[var7], var4[var7][0], var4[var7][1], var4[var7][2], var4[var7][3], var8, var9, var10, var12, var13, var14));
         } else {
            var15.add(new FLPVActionLog.Entry(var3[var7], var4[var7][0], var4[var7][1], var4[var7][2], var4[var7][3]));
         }
      }

      FLPVLogQuery.Summary var16 = null;
      int var17 = 0;
      if (var6) {
         int var18 = var0.readVarInt();
         long[] var19 = new long[3];
         long[] var11 = new long[3];

         for (int var20 = 0; var20 < 3; var20++) {
            var19[var20] = var0.readLong();
            var11[var20] = var0.readLong();
         }

         var16 = new FLPVLogQuery.Summary(var18, var19, var11);
         var17 = var0.readInt();
      }

      return new FLPVAdminLogSyncS2CPacket(var1, var15, var16, var17);
   }

   public static void handle(FLPVAdminLogSyncS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(
         () -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FLPVAdminClientHandler.onLog(var0.player, var0.entries, var0.summary, var0.sig))
      );
      var2.setPacketHandled(true);
   }
}
