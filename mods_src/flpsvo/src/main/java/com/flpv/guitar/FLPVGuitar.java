package com.flpv.guitar;

import com.flpv.apps.FLPVApps;
import com.flpv.item.GuitarItem;
import com.flpv.knock.FLPVKnockState;
import com.flpv.kpz.FLPVKpz;
import com.flpv.network.FLPVPacketLimiter;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVGuitar {
   public static final String APP = "gtr";
   public static final int C_NOTES = 1;
   public static final int C_STOP = 2;
   public static final int S_NOTES = 1;
   public static final int S_STOP = 2;
   public static final int MAX_NOTES = 16;
   public static final int LOW = 40;
   public static final int HIGH = 88;
   public static final double RANGE = 40.0;

   private FLPVGuitar() {
   }

   public static boolean plays(ServerPlayer var0) {
      return var0.isAlive()
         && !var0.isSpectator()
         && var0.getMainHandItem().getItem() instanceof GuitarItem
         && !FLPVKpz.handsTied(var0)
         && !FLPVKnockState.isKnocked(var0.getUUID());
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 2) {
         if (FLPVPacketLimiter.allow(var0, "gtr_stop", 5.0, 15.0)) {
            near(var0, 2, null);
         }
      } else if (var1 == 1 && plays(var0) && FLPVPacketLimiter.allow(var0, "gtr", 12.0, 40.0)) {
         int[] var3 = read(var2);
         if (var3 != null) {
            near(var0, 1, var3);
         }
      }
   }

   public static int[] read(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      int var2 = var0.readVarInt();
      byte var3 = var0.readByte();
      if (var2 >= 0 && var3 >= 1 && var3 <= 16) {
         int[] var4 = new int[2 + var3 * 3];
         var4[0] = var1;
         var4[1] = var2;

         for (int var5 = 0; var5 < var3; var5++) {
            int var6 = var0.readVarInt();
            byte var7 = var0.readByte();
            byte var8 = var0.readByte();
            if (var6 < 0 || var6 > 2000 || var7 < 40 || var7 > 88 || var8 < 1) {
               return null;
            }

            var4[2 + var5 * 3] = var6;
            var4[3 + var5 * 3] = var7;
            var4[4 + var5 * 3] = var8;
         }

         return var4;
      } else {
         return null;
      }
   }

   public static void write(FriendlyByteBuf var0, int[] var1) {
      var0.writeVarInt(var1[0]);
      var0.writeVarInt(var1[1]);
      var0.writeByte((var1.length - 2) / 3);

      for (byte var2 = 2; var2 < var1.length; var2 += 3) {
         var0.writeVarInt(var1[var2]);
         var0.writeByte(var1[var2 + 1]);
         var0.writeByte(var1[var2 + 2]);
      }
   }

   private static void near(ServerPlayer var0, int var1, int[] var2) {
      for (ServerPlayer var4 : var0.serverLevel().players()) {
         if (var4 != var0 && !(var4.distanceToSqr(var0) > 1600.0)) {
            FLPVApps.send(var4, "gtr", var1, var2x -> {
               var2x.writeVarInt(var0.getId());
               if (var2 != null) {
                  write(var2x, var2);
               }
            });
         }
      }
   }
}
