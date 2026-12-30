package com.flpv.mixin;

import com.flpv.client.axe.AxeClient;
import com.flpv.client.kpz.CuffDownedClient;
import com.flpv.client.shovel.ShovelDigClient;
import com.flpv.explosives.client.MinePlantClient;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {PlayerModel.class},
   priority = 3450
)
public class PlayerShovelDigMixin {
   @Inject(
      method = {"setupAnim", "m_6973_"},
      at = {@At("TAIL")},
      remap = false,
      require = 0
   )
   private void flpv$shovel(LivingEntity var1, float var2, float var3, float var4, float var5, float var6, CallbackInfo var7) {
      ShovelDigClient.pose(var1, (PlayerModel<?>)(Object)this);
      AxeClient.pose(var1, (PlayerModel<?>)(Object)this);
      MinePlantClient.pose(var1, (PlayerModel<?>)(Object)this);
      CuffDownedClient.pose(var1, (PlayerModel<?>)(Object)this);
   }
}
