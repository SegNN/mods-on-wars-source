package com.flpv.explosives.item;

import com.flpv.explosives.entity.BaseMineEntity;
import com.flpv.explosives.entity.Pmn1Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class Pmn1Item extends BaseMineItem {
   public Pmn1Item(Properties var1) {
      super(var1);
   }

   @Override
   public int plantTicks() {
      return 30;
   }

   @Override
   public float width() {
      return 0.4F;
   }

   @Override
   public float height() {
      return 0.2F;
   }

   @Override
   public BaseMineEntity createMine(Level var1, Vec3 var2, LivingEntity var3) {
      return new Pmn1Entity(var1, var2.x, var2.y, var2.z, var3);
   }
}
