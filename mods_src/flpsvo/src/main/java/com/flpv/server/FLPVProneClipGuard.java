package com.flpv.server;

import com.flpv.FLPV;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVProneClipGuard {
   static final double MAX_RISE = 1.5;
   static final double MAX_SIDE = 2.0;
   static final int GRACE_TICKS = 20;
   static final int ENOUGH = 10;
   private static final Map<UUID, FLPVProneClipGuard.Track> TRACKS = new ConcurrentHashMap<>();

   private FLPVProneClipGuard() {
   }

   public static boolean isClip(double var0, double var2, double var4) {
      return var2 > 1.5 && Math.sqrt(var0 * var0 + var4 * var4) < 2.0;
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      TRACKS.remove(var0.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void onTick(PlayerTickEvent var0) {
      if (var0.phase == Phase.END && var0.player instanceof ServerPlayer var1) {
         FLPVProneClipGuard.Track var9 = TRACKS.computeIfAbsent(var1.getUUID(), var0x -> new FLPVProneClipGuard.Track());
         long var3 = var1.level().getGameTime();
         boolean var5 = !var1.isAlive() || var1.isSpectator() || var1.isCreative() || var1.isPassenger() || var1.getAbilities().flying || var1.isFallFlying();
         if (var5) {
            var9.has = false;
         } else {
            if (var1.getPose() == Pose.SWIMMING && !var1.isInWater()) {
               var9.lyingUntil = var3 + 20L;
            }

            if (var9.has && var3 <= var9.lyingUntil && isClip(var1.getX() - var9.x, var1.getY() - var9.y, var1.getZ() - var9.z)) {
               double var6 = var1.getY();
               if (++var9.row >= 10) {
                  var9.row = 0;
                  Vec3 var8 = beside(var1, var9);
                  if (var8 == null) {
                     var9.x = var1.getX();
                     var9.y = var1.getY();
                     var9.z = var1.getZ();
                     return;
                  }

                  var9.x = var8.x;
                  var9.y = var8.y;
                  var9.z = var8.z;
               }

               var1.teleportTo(var1.serverLevel(), var9.x, var9.y, var9.z, var1.getYRot(), var1.getXRot());
               var1.setDeltaMovement(0.0, 0.0, 0.0);
               var1.fallDistance = 0.0F;
               if (var3 - var9.toldAt > 200L) {
                  var9.toldAt = var3;
                  FLPV.LOGGER
                     .warn(
                        "[ProneGuard] {} jumped from y={} to y={} out of the lying pose at {}, {}: put back",
                        new Object[]{
                           var1.getGameProfile().getName(), (int)Math.floor(var9.y), (int)Math.floor(var6), (int)Math.floor(var9.x), (int)Math.floor(var9.z)
                        }
                     );
               }
            } else {
               var9.row = 0;
               var9.x = var1.getX();
               var9.y = var1.getY();
               var9.z = var1.getZ();
               var9.has = true;
            }
         }
      }
   }

   private static Vec3 beside(ServerPlayer var0, FLPVProneClipGuard.Track var1) {
      for (double var2 = 0.35; var2 <= 1.05; var2 += 0.35) {
         for (int var4 = 0; var4 < 8; var4++) {
            double var5 = var4 * Math.PI / 4.0;
            double var7 = var1.x + Math.cos(var5) * var2;
            double var9 = var1.z + Math.sin(var5) * var2;
            if (var0.serverLevel().getChunkSource().getChunkNow((int)Math.floor(var7) >> 4, (int)Math.floor(var9) >> 4) != null) {
               for (double var11 = 0.0; var11 <= 0.5; var11 += 0.5) {
                  if (var0.level().noCollision(var0, new AABB(var7 - 0.3, var1.y + var11 + 0.01, var9 - 0.3, var7 + 0.3, var1.y + var11 + 0.6, var9 + 0.3))) {
                     return new Vec3(var7, var1.y + var11, var9);
                  }
               }
            }
         }
      }

      return null;
   }

   private static final class Track {
      double x;
      double y;
      double z;
      boolean has;
      long lyingUntil;
      long toldAt = -4611686018427387904L;
      int row;
   }
}
