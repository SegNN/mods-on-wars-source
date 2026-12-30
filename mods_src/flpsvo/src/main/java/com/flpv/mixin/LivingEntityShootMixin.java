package com.flpv.mixin;

import com.flpv.knock.KnockLookup;
import com.tacz.guns.api.entity.ShootResult;
import com.tacz.guns.entity.shooter.LivingEntityShoot;
import com.tacz.guns.entity.shooter.ShooterDataHolder;
import java.util.function.Supplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {LivingEntityShoot.class},
   remap = false
)
public class LivingEntityShootMixin {
   @Shadow
   private LivingEntity shooter;
   @Shadow
   @Final
   private ShooterDataHolder data;
   @Unique
   private long flpv$base = Long.MIN_VALUE;

   @Unique
   private void flpv$rebase() {
      long var1 = this.data.baseTimestamp;
      if (var1 != this.flpv$base) {
         if (this.flpv$base != Long.MIN_VALUE) {
            long var3 = this.flpv$base - var1;
            if (this.data.shootTimestamp >= 0L) {
               this.data.shootTimestamp += var3;
            }

            if (this.data.lastShootTimestamp >= 0L) {
               this.data.lastShootTimestamp += var3;
            }
         }

         this.flpv$base = var1;
      }
   }

   @Inject(
      method = {"getShootCoolDown(J)J"},
      at = {@At("HEAD")}
   )
   private void flpv$rebaseCoolDown(long var1, CallbackInfoReturnable<Long> var3) {
      this.flpv$rebase();
   }

   @ModifyConstant(
      method = {"shoot(Ljava/util/function/Supplier;Ljava/util/function/Supplier;JFZ)Lcom/tacz/guns/api/entity/ShootResult;"},
      constant = {@Constant(
         doubleValue = 300.0
      )},
      require = 0
   )
   private double flpv$lateShot(double var1) {
      return 1000.0;
   }

   @ModifyConstant(
      method = {"shoot(Ljava/util/function/Supplier;Ljava/util/function/Supplier;JFZ)Lcom/tacz/guns/api/entity/ShootResult;"},
      constant = {@Constant(
         longValue = -300L
      )},
      require = 0
   )
   private long flpv$earlyShot(long var1) {
      return -1000L;
   }

   @Inject(
      method = {"shoot(Ljava/util/function/Supplier;Ljava/util/function/Supplier;JF)Lcom/tacz/guns/api/entity/ShootResult;"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$onShootCharged(Supplier<?> var1, Supplier<?> var2, long var3, float var5, CallbackInfoReturnable<ShootResult> var6) {
      this.onShoot(var1, var2, var3, var6);
   }

   @Inject(
      method = {"shoot(Ljava/util/function/Supplier;Ljava/util/function/Supplier;J)Lcom/tacz/guns/api/entity/ShootResult;"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onShoot(Supplier<?> var1, Supplier<?> var2, long var3, CallbackInfoReturnable<ShootResult> var5) {
      if (this.shooter instanceof Player var6) {
         boolean var8 = KnockLookup.knocked(var6);
         if (var8) {
            var5.setReturnValue(ShootResult.UNKNOWN_FAIL);
         }
      }
   }
}
