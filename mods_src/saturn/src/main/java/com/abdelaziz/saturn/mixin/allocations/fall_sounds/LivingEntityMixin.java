package com.abdelaziz.saturn.mixin.allocations.fall_sounds;

import com.abdelaziz.saturn.common.util.constants.FallSoundConstants;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.LivingEntity.Fallsounds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin({LivingEntity.class})
public class LivingEntityMixin {
   @Overwrite
   public Fallsounds getFallSounds() {
      return FallSoundConstants.LIVING_ENTITY;
   }
}
