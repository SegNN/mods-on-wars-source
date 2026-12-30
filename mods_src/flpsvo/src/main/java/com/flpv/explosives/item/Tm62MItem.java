package com.flpv.explosives.item;

import com.flpv.explosives.entity.BaseMineEntity;
import com.flpv.explosives.entity.Tm62MEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class Tm62MItem extends BaseMineItem {
   public Tm62MItem(Properties var1) {
      super(var1);
   }

   @Override
   public int plantTicks() {
      return 60;
   }

   @Override
   public float width() {
      return 0.6F;
   }

   @Override
   public float height() {
      return 0.2F;
   }

   @Override
   public BaseMineEntity createMine(Level var1, Vec3 var2, LivingEntity var3) {
      return new Tm62MEntity(var1, var2.x, var2.y, var2.z, var3);
   }
}
