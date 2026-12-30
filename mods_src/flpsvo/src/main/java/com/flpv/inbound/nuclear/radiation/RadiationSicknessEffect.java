package com.flpv.inbound.nuclear.radiation;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class RadiationSicknessEffect extends MobEffect {
   public RadiationSicknessEffect() {
      super(MobEffectCategory.HARMFUL, 7048739);
   }

   public boolean isDurationEffectTick(int var1, int var2) {
      return var1 % 20 == 0;
   }

   public void applyEffectTick(LivingEntity var1, int var2) {
      if (!(var1 instanceof Player) && var1.level() instanceof ServerLevel var4) {
         RadiationTicker.tickMob(var4, var1);
      }
   }
}
