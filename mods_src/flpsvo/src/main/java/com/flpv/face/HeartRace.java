package com.flpv.face;

import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraftforge.registries.ForgeRegistries;

public final class HeartRace {
   public static final int CANS = 3;
   public static final int PAUSE = 2400;
   public static final int DEADLY = 6;
   public static final double LESS = 3.0;
   private static final UUID ID = UUID.fromString("6d1f2f0a-240b-4c6e-9b3e-2a5f0c7d3e11");
   private static final ResourceLocation MAX = new ResourceLocation("parcool", "parcool.max_stamina");
   private static Attribute max;

   private HeartRace() {
   }

   private static AttributeInstance stamina(LivingEntity var0) {
      if (max == null) {
         max = (Attribute)ForgeRegistries.ATTRIBUTES.getValue(MAX);
      }

      return max != null && var0 != null ? var0.getAttribute(max) : null;
   }

   public static boolean on(LivingEntity var0) {
      AttributeInstance var1 = stamina(var0);
      return var1 != null && var1.getModifier(ID) != null;
   }

   public static double full(LivingEntity var0, double var1) {
      return on(var0) ? var1 * 3.0 : var1;
   }

   static void set(LivingEntity var0, boolean var1) {
      AttributeInstance var2 = stamina(var0);
      if (var2 != null && var2.getModifier(ID) != null != var1) {
         if (var1) {
            var2.addTransientModifier(new AttributeModifier(ID, "flpv racing heart", -0.6666666666666667, Operation.MULTIPLY_TOTAL));
         } else {
            var2.removeModifier(ID);
         }
      }
   }
}
