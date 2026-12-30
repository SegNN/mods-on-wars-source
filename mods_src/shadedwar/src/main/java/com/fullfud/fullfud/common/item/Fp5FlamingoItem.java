package com.fullfud.fullfud.common.item;

import com.fullfud.fullfud.common.entity.Fp5FlamingoEntity;
import com.fullfud.fullfud.core.FullfudRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;

public class Fp5FlamingoItem extends Item {
   public Fp5FlamingoItem(Properties properties) {
      super(properties);
   }

   public Fp5FlamingoEntity createMissile(ServerLevel level) {
      return (Fp5FlamingoEntity)((EntityType)FullfudRegistries.FP5_FLAMINGO_ENTITY.get()).create(level);
   }

   public Fp5FlamingoEntity createMissile(ServerLevel level, ItemStack stack) {
      Fp5FlamingoEntity missile = this.createMissile(level);
      if (missile != null) {
         missile.restoreItemDamage(stack);
      }

      return missile;
   }
}
