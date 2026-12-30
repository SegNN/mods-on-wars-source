package com.flpv.inbound.nuclear.radiation;

import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.model.EyeInjury;
import com.flpv.inbound.registry.ModAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class FlashEyes {
   private static final double FIELD_COS = 0.5;

   private FlashEyes() {
   }

   public static double darkness(Level var0, Vec3 var1) {
      return EyeInjury.darkness(var0.getMaxLocalRawBrightness(BlockPos.containing(var1), skyDarken(var0)));
   }

   static int skyDarken(Level var0) {
      double var1 = 1.0 - var0.getRainLevel(1.0F) * 5.0F / 16.0;
      double var3 = 1.0 - var0.getThunderLevel(1.0F) * 5.0F / 16.0;
      double var5 = 0.5 + 2.0 * Mth.clamp(Mth.cos(var0.getTimeOfDay(1.0F) * (float) (Math.PI * 2)), -0.25, 0.25);
      return (int)((1.0 - var5 * var1 * var3) * 11.0);
   }

   public static double reach(Detonation var0) {
      return var0.blocks(EyeInjury.retinaRange(var0.yieldKt(), 1.0, var0.visibility()));
   }

   public static void flash(Level var0, Detonation var1, ServerPlayer var2, @Nullable Entity var3) {
      if (!var2.isSleeping()) {
         if (var3 instanceof Player var4 && !var2.canHarmPlayer(var4)) {
            return;
         }

         RetinaScars.Scar var6 = scar(var1, var2, darkness(var0, var2.getEyePosition()));
         if (var6 != null) {
            RetinaScars var5 = scars(var2).with(var6);
            ModAttachments.set(var2, ModAttachments.RETINA, var5);
            InboundNetwork.sendToPlayer(var2, new S2C.RetinaScars(var5));
         }
      }
   }

   @Nullable
   public static RetinaScars.Scar scar(Detonation var0, LivingEntity var1, double var2) {
      Vec3 var4 = var1.getEyePosition();
      Vec3 var5 = var1.getViewVector(1.0F);
      Vec3 var6 = var0.burst().subtract(var4);
      double var7 = var6.length();
      if (var7 < 0.001) {
         return null;
      } else {
         double var9 = var6.dot(var5);
         if (var9 < 0.5 * var7) {
            return null;
         } else if (var0.metres(var7) > EyeInjury.retinaRange(var0.yieldKt(), var2, var0.visibility())) {
            return null;
         } else {
            double var11 = Math.toRadians(var1.getViewYRot(1.0F));
            Vec3 var13 = new Vec3(-Math.cos(var11), 0.0, -Math.sin(var11));
            Vec3 var14 = var13.cross(var5);
            return new RetinaScars.Scar((float)(var6.dot(var13) / var9), (float)(var6.dot(var14) / var9), (float)(var0.fireballRadius() / var9));
         }
      }
   }

   public static RetinaScars scars(LivingEntity var0) {
      return ModAttachments.get(var0, ModAttachments.RETINA);
   }

   public static void sync(ServerPlayer var0) {
      InboundNetwork.sendToPlayer(var0, new S2C.RetinaScars(scars(var0)));
   }
}
