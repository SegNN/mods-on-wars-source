package com.flpv.util;

import com.flpv.entity.FLPVDummyEntity;
import com.flpv.hangar.FLPVHangarSessions;
import com.flpv.server.FLPVSpawnZone;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class FLPVCrowd {
   public static final double RADIUS = 14.0;
   private static final Int2ObjectOpenHashMap<double[]> NEAR = new Int2ObjectOpenHashMap();

   private FLPVCrowd() {
   }

   public static boolean noPush(LivingEntity var0) {
      if (!(var0 instanceof Player) || var0.level() == null) {
         return false;
      } else if (!var0.level().isClientSide && FLPVSpawnZone.inZone(var0)) {
         return true;
      } else if (!var0.level().isClientSide && FLPVHangarSessions.inSession(var0.getUUID())) {
         return true;
      } else {
         MinecraftServer var1 = var0.level().getServer();
         if (var1 != null && var1.isSameThread()) {
            long var2 = var1.getTickCount();
            double[] var4 = (double[])NEAR.get(var0.getId());
            if (var4 != null && var4[0] == var2 && var4[1] == var0.getX() && var4[2] == var0.getY() && var4[3] == var0.getZ()) {
               return var4[4] != 0.0;
            } else {
               boolean var5 = nearRecruiter(var0);
               if (NEAR.size() > 4096) {
                  NEAR.clear();
               }

               NEAR.put(var0.getId(), new double[]{var2, var0.getX(), var0.getY(), var0.getZ(), var5 ? 1.0 : 0.0});
               return var5;
            }
         } else {
            return nearRecruiter(var0);
         }
      }
   }

   private static boolean nearRecruiter(LivingEntity var0) {
      return !var0.level().getEntitiesOfClass(FLPVDummyEntity.class, var0.getBoundingBox().inflate(14.0), var0x -> var0x.isRecruiter() && var0x.isAlive()).isEmpty();
   }
}
