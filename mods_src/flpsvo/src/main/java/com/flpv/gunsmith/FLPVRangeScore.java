package com.flpv.gunsmith;

import com.flpv.apps.FLPVApps;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class FLPVRangeScore {
   public static final int S_HIT = 6;
   static final double CHEST_Y = 1.324;
   static final double HEAD_Y = 1.625;
   static final double RING = 0.04;
   static final double RING_VANILLA = 0.05;
   private static final int PER_TICK = 4;
   private static final Map<UUID, long[]> SENT = new ConcurrentHashMap<>();

   private FLPVRangeScore() {
   }

   private static Comparable<?> prop(BlockState var0, String var1) {
      for (Property var3 : var0.getProperties()) {
         if (var3.getName().equals(var1)) {
            return var0.getValue(var3);
         }
      }

      return null;
   }

   public static boolean standing(BlockState var0) {
      return !(prop(var0, "stand") instanceof Boolean var2 && !var2);
   }

   public static void hit(ServerPlayer var0, BlockState var1, BlockHitResult var2, boolean var3) {
      if (var0 != null && var1 != null && var2 != null && var3) {
         long var4 = var0.serverLevel().getGameTime();
         long[] var6 = SENT.computeIfAbsent(var0.getUUID(), var0x -> new long[2]);
         if (var6[0] != var4) {
            var6[0] = var4;
            var6[1] = 0L;
         }

         if (++var6[1] <= 4L) {
            Vec3 var7 = var2.getLocation();
            BlockPos var8 = var2.getBlockPos();
            Direction var9 = var2.getDirection();
            String var10 = String.valueOf(BuiltInRegistries.BLOCK.getKey(var1.getBlock()));
            boolean var19 = false;
            Direction var21 = var9;
            double var11;
            double var13;
            double var15;
            double var17;
            BlockPos var20;
            if (var10.equals("tacz:target")) {
               Comparable var22 = prop(var1, "half");
               if (prop(var1, "facing") instanceof Direction var24) {
                  if (var9.getOpposite() != var24) {
                     return;
                  }

                  var21 = var24.getOpposite();
               }

               BlockPos var39 = var22 != null && "upper".equals(String.valueOf(var22)) ? var8.below() : var8;
               var20 = var39;
               var11 = var39.getX() + 0.5;
               var13 = var39.getY() + 1.324;
               var15 = var39.getZ() + 0.5;
               var17 = 0.04;
               var19 = var7.y >= var39.getY() + 1.625;
            } else {
               var20 = var8;
               var11 = var8.getX() + 0.5 + var9.getStepX() * 0.5;
               var13 = var8.getY() + 0.5 + var9.getStepY() * 0.5;
               var15 = var8.getZ() + 0.5 + var9.getStepZ() * 0.5;
               var17 = 0.05;
            }

            double var38 = var7.x - var11;
            double var40 = var7.y - var13;
            double var26 = var7.z - var15;
            float var28;
            float var29;
            if (var21.getAxis().isHorizontal()) {
               Direction var30 = var21.getCounterClockWise();
               var28 = (float)(var38 * var30.getStepX() + var26 * var30.getStepZ());
               var29 = (float)var40;
            } else {
               var28 = (float)var38;
               var29 = (float)var26;
            }

            double var41 = Math.sqrt((double)var28 * var28 + (double)var29 * var29);
            int var32 = var19 ? 10 : Math.max(1, 10 - (int)Math.floor(var41 / var17));
            float var33 = (float)var0.getEyePosition().distanceTo(var7);
            float var34 = var28;
            float var35 = var29;
            boolean var37 = var19;
            FLPVApps.send(var0, "gsmith", 6, var9x -> {
               var9x.writeDouble(var7.x);
               var9x.writeDouble(var7.y);
               var9x.writeDouble(var7.z);
               var9x.writeLong(var20.asLong());
               var9x.writeFloat(var34);
               var9x.writeFloat(var35);
               var9x.writeByte(var32);
               var9x.writeByte(var37 ? 1 : 0);
               var9x.writeFloat(var33);
               var9x.writeVarLong(var4);
            });
         }
      }
   }

   public static void forget(UUID var0) {
      SENT.remove(var0);
   }
}
