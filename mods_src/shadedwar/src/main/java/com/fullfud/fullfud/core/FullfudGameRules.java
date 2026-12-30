package com.fullfud.fullfud.core;

import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.GameRules.Category;
import net.minecraft.world.level.GameRules.Key;

public final class FullfudGameRules {
   public static final Key<BooleanValue> DISABLE_EXPLOSION_BLOCK_DAMAGE = GameRules.register(
      "DisableExplosionsFullfud", Category.MISC, BooleanValue.create(false)
   );

   private FullfudGameRules() {
   }

   public static void init() {
   }
}
