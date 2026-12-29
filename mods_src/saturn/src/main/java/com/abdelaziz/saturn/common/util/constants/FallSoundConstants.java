package com.abdelaziz.saturn.common.util.constants;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity.Fallsounds;

public interface FallSoundConstants {
   Fallsounds LIVING_ENTITY = new Fallsounds(SoundEvents.GENERIC_SMALL_FALL, SoundEvents.GENERIC_BIG_FALL);
   Fallsounds PLAYER = new Fallsounds(SoundEvents.PLAYER_SMALL_FALL, SoundEvents.PLAYER_BIG_FALL);
   Fallsounds MONSTER = new Fallsounds(SoundEvents.HOSTILE_SMALL_FALL, SoundEvents.HOSTILE_BIG_FALL);
   Fallsounds ARMOR_STAND = new Fallsounds(SoundEvents.ARMOR_STAND_FALL, SoundEvents.ARMOR_STAND_FALL);
}
