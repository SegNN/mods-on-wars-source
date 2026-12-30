package com.flpv.server;

import com.flpv.FLPV;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVLoginUnstuck {
   static final int WATCH_TICKS = 600;
   static final int LOOKS_NEEDED = 2;
   static final int LOOK_EVERY = 10;
   static final int MAX_LIFT = 96;
   private static final Map<UUID, FLPVLoginUnstuck.Watch> WATCHED = new ConcurrentHashMap<>();

   private FLPVLoginUnstuck() {
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         WATCHED.put(var1.getUUID(), new FLPVLoginUnstuck.Watch());
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      WATCHED.remove(var0.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void onTick(PlayerTickEvent var0) {
      if (var0.phase == Phase.END && var0.player instanceof ServerPlayer var1) {
         FLPVLoginUnstuck.Watch var3 = WATCHED.get(var1.getUUID());
         if (var3 != null) {
            if (var1.isAlive() && !var1.isSpectator() && FLPVAuthStorage.isAuthenticated(var1.getUUID())) {
               if (var3.ticks == 0) {
                  FLPVLoginShield.begin(var1);
               }

               if (++var3.ticks > 600) {
                  WATCHED.remove(var1.getUUID());
               } else if (var3.ticks % 10 == 0) {
                  if (!isBuried(var1)) {
                     var3.stuckLooks = 0;
                  } else if (++var3.stuckLooks >= 2 && var3.lifts < 3) {
                     var3.stuckLooks = 0;
                     if (liftOut(var1)) {
                        var3.lifts++;
                     }
                  }
               }
            }
         }
      }
   }

   public static boolean isBuried(ServerPlayer var0) {
      if (var0.getVehicle() == null && !var0.isPassenger()) {
         ServerLevel var1 = var0.serverLevel();
         AABB var2 = var0.getBoundingBox().deflate(0.01);
         return !var1.hasChunksAt(BlockPos.containing(var2.minX, var2.minY, var2.minZ), BlockPos.containing(var2.maxX, var2.maxY, var2.maxZ))
            ? false
            : !var1.noCollision(var0, var2);
      } else {
         return false;
      }
   }

   public static boolean liftOut(ServerPlayer var0) {
      ServerLevel var1 = var0.serverLevel();
      AABB var2 = var0.getBoundingBox();
      double var3 = var0.getX();
      double var5 = var0.getZ();
      double var7 = Math.floor(var0.getY());
      int var9 = var1.getMaxBuildHeight() - 2;
      double[] var10 = beside(var0, var1, var2);
      if (var10 != null) {
         move(var0, var1, var10[0], var10[1], var10[2]);
         return true;
      } else {
         Double var11 = null;

         for (int var12 = 1; var12 <= 96 && var7 + var12 < var9; var12++) {
            double var13 = var7 + var12;
            AABB var15 = var2.move(0.0, var13 - var0.getY(), 0.0).deflate(0.01);
            if (!var1.hasChunksAt(
               BlockPos.containing(var15.minX, var15.minY - 1.0, var15.minZ), BlockPos.containing(var15.maxX, var15.maxY, var15.maxZ)
            )) {
               break;
            }

            if (var1.noCollision(var0, var15)) {
               BlockPos var16 = BlockPos.containing(var3, var13 - 0.5, var5);
               if (!var1.getBlockState(var16).getCollisionShape(var1, var16).isEmpty()) {
                  var11 = var13;
                  break;
               }
            }
         }

         if (var11 == null) {
            int var17 = var1.getHeight(Types.MOTION_BLOCKING, (int)Math.floor(var3), (int)Math.floor(var5));
            if (var17 > var0.getY()) {
               var11 = (double)var17;
            }
         }

         if (var11 == null) {
            return false;
         } else {
            move(var0, var1, var3, var11, var5);
            return true;
         }
      }
   }

   private static void move(ServerPlayer var0, ServerLevel var1, double var2, double var4, double var6) {
      String var8 = var0.blockPosition().toShortString();
      var0.teleportTo(var1, var2, var4, var6, var0.getYRot(), var0.getXRot());
      var0.setDeltaMovement(0.0, 0.0, 0.0);
      var0.fallDistance = 0.0F;
      FLPV.LOGGER
         .warn(
            "[Unstuck] {} was inside blocks at {} after coming back: moved to {}", new Object[]{var0.getGameProfile().getName(), var8, var0.blockPosition().toShortString()}
         );
   }

   private static double[] beside(ServerPlayer var0, ServerLevel var1, AABB var2) {
      for (double var3 = 0.0; var3 <= 3.0; var3 += 0.5) {
         for (double var5 = 0.0; var5 <= 2.0; var5 += 0.125) {
            for (int var7 = 0; var7 < (var3 == 0.0 ? 1 : 12); var7++) {
               double var8 = var7 * Math.PI / 6.0;
               double var10 = Math.cos(var8) * var3;
               double var12 = Math.sin(var8) * var3;
               if (stands(var0, var1, var2.move(var10, var5, var12))) {
                  return new double[]{var0.getX() + var10, var0.getY() + var5, var0.getZ() + var12};
               }

               if (var5 > 0.0 && var5 <= 1.0 && stands(var0, var1, var2.move(var10, -var5, var12))) {
                  return new double[]{var0.getX() + var10, var0.getY() - var5, var0.getZ() + var12};
               }
            }
         }
      }

      return null;
   }

   private static boolean stands(ServerPlayer var0, ServerLevel var1, AABB var2) {
      return !var1.hasChunksAt(
            BlockPos.containing(var2.minX, var2.minY - 1.0, var2.minZ), BlockPos.containing(var2.maxX, var2.maxY, var2.maxZ)
         )
         ? false
         : var1.noCollision(var0, var2.deflate(0.01))
            && !var1.noCollision(
               var0, new AABB(var2.minX + 0.05, var2.minY - 0.2, var2.minZ + 0.05, var2.maxX - 0.05, var2.minY, var2.maxZ - 0.05)
            );
   }

   private static final class Watch {
      int ticks;
      int stuckLooks;
      int lifts;
   }
}
