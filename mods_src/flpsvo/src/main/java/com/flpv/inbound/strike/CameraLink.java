package com.flpv.inbound.strike;

import com.flpv.inbound.compat.SubLevels;
import com.flpv.inbound.entity.StrikeProjectile;
import com.flpv.inbound.registry.ModAttachments;
import com.flpv.inbound.target.Sight;
import com.flpv.inbound.target.Target;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public record CameraLink(UUID projectile, Vec3 look, long tick) {
   private static final int FRESH = 10;
   private static final double FRAME_DEGREES = 25.0;
   private static final double FRAME_COS = Math.cos(Math.toRadians(25.0));
   public static final double REACH = 1024.0;

   public static void receive(ServerPlayer var0, UUID var1, float var2, float var3) {
      if (Float.isFinite(var2)
         && Float.isFinite(var3)
         && var0.serverLevel().getEntity(var1) instanceof StrikeProjectile var5
         && var0.getUUID().equals(var5.ownerId())) {
         ModAttachments.set(var0, ModAttachments.CAMERA_LINK, Optional.of(new CameraLink(var1, Vec3.directionFromRotation(var3, var2), var0.serverLevel().getGameTime())));
      }
   }

   public static Optional<CameraLink> current(ServerPlayer var0) {
      long var1 = var0.serverLevel().getGameTime();
      return ModAttachments.get(var0, ModAttachments.CAMERA_LINK).filter(var2 -> var1 - var2.tick <= 10L);
   }

   public boolean frames(Vec3 var1, Vec3 var2) {
      Vec3 var3 = var2.subtract(var1);
      double var4 = var3.length();
      return var4 <= 1024.0 && (var4 <= 1.0E-6 || var3.dot(this.look) >= var4 * FRAME_COS);
   }

   public static boolean holds(ServerLevel var0, StrikeProjectile var1, Target var2, Vec3 var3) {
      ServerPlayer var4 = var1.ownerPlayer();
      return var4 != null && var4.serverLevel() == var0 && holds(var4, var1, var2, var3);
   }

   public static boolean holds(ServerPlayer var0, StrikeProjectile var1, Target var2, Vec3 var3) {
      ServerLevel var4 = var0.serverLevel();
      Optional var5 = current(var0);
      Vec3 var6 = var1.getEyePosition();
      if (var5.isEmpty() || !((CameraLink)var5.get()).projectile.equals(var1.getUUID()) || !((CameraLink)var5.get()).frames(var6, var3)) {
         return false;
      } else if (!Sight.within(var0, var3)) {
         return false;
      } else if (var2 instanceof Target.OfEntity var9) {
         Entity var8 = var4.getEntity(var9.uuid());
         return var8 != null && Sight.sees(var0, var6, var8);
      } else {
         return var2 instanceof Target.OfSubLevel var7 ? SubLevels.visibleFrom(var4, var6, var7.plotPos()) : Sight.clear(var4, var6, var3);
      }
   }
}
