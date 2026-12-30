package com.flpv.mixin;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"com.fullfud.fullfud.common.entity.ShahedDroneEntity"},
   remap = false
)
public abstract class ShadedWarShahedHitsMixin {
   private static final int HITS_PER_HIT = 3;
   private static final Map<Entity, int[]> FLPV_TACZ_HITS = new WeakHashMap<>();

   @Inject(
      method = {"hurt", "m_6469_"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0,
      remap = false
   )
   private void flpv$hardToShoot(DamageSource var1, float var2, CallbackInfoReturnable<Boolean> var3) {
      Entity var4 = (Entity)(Object)this;
      if (!var4.level().isClientSide() && var1 != null) {
         Entity var5 = var1.getDirectEntity();
         if (var5 != null && var5.getClass().getName().startsWith("com.tacz.")) {
            synchronized (FLPV_TACZ_HITS) {
               int[] var7 = FLPV_TACZ_HITS.computeIfAbsent(var4, var0 -> new int[1]);
               var7[0]++;
               if (var7[0] % 3 != 0) {
                  var3.setReturnValue(true);
               }
            }
         }
      }
   }
}
