package com.flpv.inbound.nuclear.radiation;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.registry.ModDamageTypes;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;

public class BurnsEffect extends MobEffect {
   public static final int SHOCK = 10;
   static final ResourceLocation ID = Inbound.id("burns");
   static final UUID UUID_ID = UUID.nameUUIDFromBytes(ID.toString().getBytes(StandardCharsets.UTF_8));

   public BurnsEffect() {
      super(MobEffectCategory.HARMFUL, 11879966);
      this.addAttributeModifier(Attributes.MAX_HEALTH, UUID_ID.toString(), -0.1, Operation.MULTIPLY_TOTAL);
   }

   public boolean isDurationEffectTick(int var1, int var2) {
      return var2 >= 10 && var1 == 1;
   }

   public void applyEffectTick(LivingEntity var1, int var2) {
      var1.hurt(ModDamageTypes.source(var1.level(), ModDamageTypes.BURN_SHOCK, (Entity)null, (Entity)null), Float.MAX_VALUE);
   }
}
