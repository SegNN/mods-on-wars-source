package com.flpv.network;

import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogQuery;
import com.flpv.server.admin.FLPVSuspicion;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVAdminLogRequestC2SPacket(String player, FLPVLogQuery.Query query, int sig) {
   public static final int LIMIT = 300;

   public FLPVAdminLogRequestC2SPacket(String var1) {
      this(var1, FLPVLogQuery.Query.ALL, 0);
   }

   public static void encode(FLPVAdminLogRequestC2SPacket var0, FriendlyByteBuf var1) {
      var1.writeUtf(var0.player == null ? "" : var0.player, 64);
      FLPVLogQuery.Query var2 = var0.query == null ? FLPVLogQuery.Query.ALL : var0.query;
      var1.writeInt(var2.catMask());
      var1.writeByte(var2.sign());
      var1.writeByte(var2.sort());
      var1.writeUtf(var2.currency(), 8);
      var1.writeUtf(var2.text().length() > 48 ? var2.text().substring(0, 48) : var2.text(), 48);
      var1.writeInt(var0.sig);
   }

   public static FLPVAdminLogRequestC2SPacket decode(FriendlyByteBuf var0) {
      String var1 = var0.readUtf(64);
      if (!var0.isReadable(4)) {
         return new FLPVAdminLogRequestC2SPacket(var1);
      } else {
         int var2 = var0.readInt();
         byte var3 = var0.readByte();
         byte var4 = var0.readByte();
         String var5 = var0.readUtf(8);
         String var6 = var0.readUtf(48);
         int var7 = var0.isReadable(4) ? var0.readInt() : 0;
         return new FLPVAdminLogRequestC2SPacket(var1, new FLPVLogQuery.Query(var2, var3, var4, var5, var6), var7);
      }
   }

   public static void handle(FLPVAdminLogRequestC2SPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(
         () -> {
            ServerPlayer var2x = var2.getSender();
            if (var2x != null && !var2x.hasPermissions(2)) {
               FLPVSuspicion.report(var2x, "пакеты", "запрос журнала админа без прав", var0.player == null ? "" : var0.player);
            } else if (var2x != null && FLPVAuthStorage.isAuthenticated(var2x.getUUID())) {
               if (var0.player != null && !var0.player.isBlank()) {
                  FLPVLogQuery.Query var3 = var0.query == null ? FLPVLogQuery.Query.ALL : var0.query;
                  FLPVLogQuery.Result var4;
                  if ("!".equals(var0.player)) {
                     List var5 = FLPVSuspicion.latest(300);
                     var4 = new FLPVLogQuery.Result(var5, new FLPVLogQuery.Summary(var5.size(), new long[3], new long[3]));
                  } else {
                     List var6 = "*".equals(var0.player) ? FLPVActionLog.all() : FLPVActionLog.allForPlayer(var0.player);
                     var4 = FLPVLogQuery.run(var6, var3, 300);
                  }

                  FLPVNetwork.CHANNEL
                     .send(PacketDistributor.PLAYER.with(() -> var2x), new FLPVAdminLogSyncS2CPacket(var0.player, var4.shown(), var4.summary(), var0.sig));
               }
            }
         }
      );
      var2.setPacketHandled(true);
   }
}
