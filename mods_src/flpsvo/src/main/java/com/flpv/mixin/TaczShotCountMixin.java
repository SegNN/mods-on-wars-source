package com.flpv.mixin;

import com.flpv.diag.DiagShots;
import com.tacz.guns.api.entity.ShootResult;
import com.tacz.guns.entity.shooter.LivingEntityShoot;
import com.tacz.guns.entity.shooter.ShooterDataHolder;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   value = {LivingEntityShoot.class},
   remap = false
)
public class TaczShotCountMixin {
   @Shadow
   private LivingEntity shooter;
   @Shadow
   private ShooterDataHolder data;

   @Inject(
      method = {"shoot(Ljava/util/function/Supplier;Ljava/util/function/Supplier;JFZ)Lcom/tacz/guns/api/entity/ShootResult;"},
      at = {@At("RETURN")},
      require = 0
   )
   private void flpv$count(Supplier<?> var1, Supplier<?> var2, long var3, float var5, boolean var6, CallbackInfoReturnable<ShootResult> var7) {
      if (this.shooter instanceof ServerPlayer var8) {
         DiagShots.shot(var8, (ShootResult)var7.getReturnValue(), this.data.baseTimestamp + var3);
      }
   }
}
