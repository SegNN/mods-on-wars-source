package com.flpv.network;

import com.flpv.client.gui.economy.FLPVFactoryClient;
import com.flpv.data.ZoneType;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVFactorySyncS2CPacket(
   List<FLPVFactorySyncS2CPacket.ZoneView> zones,
   List<FLPVFactorySyncS2CPacket.PointView> points,
   List<FLPVFactorySyncS2CPacket.MachineView> machines,
   int cooldownMs
) {
   public static final int MAX_ZONES = 32;
   public static final int MAX_POINTS = 96;
   public static final int MAX_MACHINES = 256;
   public static final int SEND_MACHINES = 32;
   public static final int KIND_FACTORY = 0;
   public static final int KIND_MINE = 1;
   public static final int KIND_OIL = 2;
   public static final int KIND_INDUSTRY = 3;
   public static final int KIND_LUMBER = 4;

   public FLPVFactorySyncS2CPacket(
      List<FLPVFactorySyncS2CPacket.ZoneView> var1, List<FLPVFactorySyncS2CPacket.PointView> var2, List<FLPVFactorySyncS2CPacket.MachineView> var3
   ) {
      this(var1, var2, var3, 0);
   }

   public static int kindOf(ZoneType var0) {
      if (var0 == null) {
         return -1;
      } else {
         return switch (var0) {
            case FACTORY -> 0;
            case MINE -> 1;
            case OIL -> 2;
            case INDUSTRY -> 3;
            case LUMBER -> 4;
            default -> -1;
         };
      }
   }

   private static String cut(String var0, int var1) {
      if (var0 == null) {
         return "";
      } else {
         return var0.length() > var1 ? var0.substring(0, var1) : var0;
      }
   }

   public static void encode(FLPVFactorySyncS2CPacket var0, FriendlyByteBuf var1) {
      int var2 = Math.min(32, var0.zones.size());
      var1.writeVarInt(var2);

      for (int var3 = 0; var3 < var2; var3++) {
         FLPVFactorySyncS2CPacket.ZoneView var4 = var0.zones.get(var3);
         var1.writeUtf(cut(var4.id(), 48), 48);
         var1.writeUtf(cut(var4.name(), 64), 64);
         var1.writeInt(var4.minX());
         var1.writeInt(var4.minY());
         var1.writeInt(var4.minZ());
         var1.writeInt(var4.maxX());
         var1.writeInt(var4.maxY());
         var1.writeInt(var4.maxZ());
         var1.writeVarInt(var4.integrity());
         var1.writeByte(var4.kind());
         var1.writeVarInt(var4.quality());
         var1.writeUtf(cut(var4.side(), 8), 8);
      }

      int var7 = Math.min(96, var0.points.size());
      var1.writeVarInt(var7);

      for (int var8 = 0; var8 < var7; var8++) {
         FLPVFactorySyncS2CPacket.PointView var5 = var0.points.get(var8);
         var1.writeVarInt(var5.id());
         var1.writeUtf(cut(var5.zone(), 48), 48);
         var1.writeFloat(var5.x());
         var1.writeFloat(var5.y());
         var1.writeFloat(var5.z());
         var1.writeInt(var5.minX());
         var1.writeInt(var5.minY());
         var1.writeInt(var5.minZ());
         var1.writeInt(var5.maxX());
         var1.writeInt(var5.maxY());
         var1.writeInt(var5.maxZ());
         var1.writeVarInt(var5.severity());
         var1.writeVarInt(var5.fault());
         var1.writeVarInt(var5.state());
         var1.writeVarInt(Math.max(0, var5.remainingMs()));
         var1.writeVarInt(Math.max(0, var5.totalMs()));
         var1.writeUtf(cut(var5.repairer(), 32), 32);
         var1.writeBoolean(var5.busy());
      }

      int var9 = Math.min(256, var0.machines.size());
      var1.writeVarInt(var9);

      for (int var10 = 0; var10 < var9; var10++) {
         FLPVFactorySyncS2CPacket.MachineView var6 = var0.machines.get(var10);
         var1.writeVarInt(var6.id());
         var1.writeUtf(cut(var6.name(), 48), 48);
         var1.writeFloat(var6.x());
         var1.writeFloat(var6.y());
         var1.writeFloat(var6.z());
         var1.writeVarInt(var6.state());
         var1.writeVarInt(Math.max(0, var6.remainingMs()));
         var1.writeVarInt(Math.max(0, var6.totalMs()));
         var1.writeUtf(cut(var6.user(), 32), 32);
         var1.writeBoolean(var6.powered());
         var1.writeVarInt(var6.integrity());
         var1.writeVarInt(Math.max(0, var6.rewardDollars()));
         var1.writeVarInt(Math.max(0, var6.rewardMaterials()));
      }

      var1.writeVarInt(Math.max(0, var0.cooldownMs));
   }

   public static FLPVFactorySyncS2CPacket decode(FriendlyByteBuf var0) {
      int var1 = Math.min(32, var0.readVarInt());
      ArrayList var2 = new ArrayList(var1);

      for (int var3 = 0; var3 < var1; var3++) {
         var2.add(
            new FLPVFactorySyncS2CPacket.ZoneView(
               var0.readUtf(48),
               var0.readUtf(64),
               var0.readInt(),
               var0.readInt(),
               var0.readInt(),
               var0.readInt(),
               var0.readInt(),
               var0.readInt(),
               var0.readVarInt(),
               var0.readByte(),
               var0.readVarInt(),
               var0.readUtf(8)
            )
         );
      }

      int var8 = Math.min(96, var0.readVarInt());
      ArrayList var4 = new ArrayList(var8);

      for (int var5 = 0; var5 < var8; var5++) {
         var4.add(
            new FLPVFactorySyncS2CPacket.PointView(
               var0.readVarInt(),
               var0.readUtf(48),
               var0.readFloat(),
               var0.readFloat(),
               var0.readFloat(),
               var0.readInt(),
               var0.readInt(),
               var0.readInt(),
               var0.readInt(),
               var0.readInt(),
               var0.readInt(),
               var0.readVarInt(),
               var0.readVarInt(),
               var0.readVarInt(),
               var0.readVarInt(),
               var0.readVarInt(),
               var0.readUtf(32),
               var0.readBoolean()
            )
         );
      }

      int var9 = Math.min(256, var0.readVarInt());
      ArrayList var6 = new ArrayList(var9);

      for (int var7 = 0; var7 < var9; var7++) {
         var6.add(
            new FLPVFactorySyncS2CPacket.MachineView(
               var0.readVarInt(),
               var0.readUtf(48),
               var0.readFloat(),
               var0.readFloat(),
               var0.readFloat(),
               var0.readVarInt(),
               var0.readVarInt(),
               var0.readVarInt(),
               var0.readUtf(32),
               var0.readBoolean(),
               var0.readVarInt(),
               var0.readVarInt(),
               var0.readVarInt()
            )
         );
      }

      int var10 = var0.isReadable() ? var0.readVarInt() : 0;
      return new FLPVFactorySyncS2CPacket(var2, var4, var6, var10);
   }

   public static void handle(FLPVFactorySyncS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FLPVFactoryClient.onSync(var0)));
      var2.setPacketHandled(true);
   }

   public record MachineView(
      int id,
      String name,
      float x,
      float y,
      float z,
      int state,
      int remainingMs,
      int totalMs,
      String user,
      boolean powered,
      int integrity,
      int rewardDollars,
      int rewardMaterials
   ) {
   }

   public record PointView(
      int id,
      String zone,
      float x,
      float y,
      float z,
      int minX,
      int minY,
      int minZ,
      int maxX,
      int maxY,
      int maxZ,
      int severity,
      int fault,
      int state,
      int remainingMs,
      int totalMs,
      String repairer,
      boolean busy
   ) {
   }

   public record ZoneView(String id, String name, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, int integrity, int kind, int quality, String side) {
   }
}
