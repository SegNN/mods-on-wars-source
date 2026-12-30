package com.flpv.inbound.nuclear.radiation;

import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.model.BurnInjury;
import com.flpv.inbound.nuclear.model.Fragility;
import com.flpv.inbound.registry.ModDamageTypes;
import com.flpv.inbound.registry.ModEffects;
import it.unimi.dsi.fastutil.HashCommon;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.npc.Npc;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.FluidState;
import org.jetbrains.annotations.Nullable;

public final class FlashBurns {
   private static final double HEAD = 4.5;
   private static final double BODY = 27.0;
   private static final double LEGS = 16.5;
   private static final double FEET = 1.5;
   private static final double FOREARMS = 5.4;
   private static final int THIN_FIRE_S = 10;
   private static final int HEAVY_FIRE_S = 20;
   private static final int TICKS_PER_HOUR = 1000;
   private static final int TICKS_PER_DAY = 24000;
   private static final EquipmentSlot[] SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

   private FlashBurns() {
   }

   public static void burn(ServerLevel var0, Detonation var1, LivingEntity var2, double var3, @Nullable Entity var5) {
      burn(var0, var1, var2, var3, var5, true);
   }

   public static void burn(ServerLevel var0, Detonation var1, LivingEntity var2, double var3, @Nullable Entity var5, boolean var6) {
      if (!var2.fireImmune()
         && !(var2 instanceof ArmorStand)
         && !(var2 instanceof AbstractGolem)
         && !var2.isInvulnerable()
         && !underWater(var0, var2)
         && !var2.hasEffect(MobEffects.FIRE_RESISTANCE)
         && !(var3 < BurnInjury.lowest(var1.yieldKt()))) {
         if (var2 instanceof Player var7 && var5 instanceof Player var8 && !var7.canHarmPlayer(var8)) {
            return;
         }

         long var22 = HashCommon.mix(
            var2.getUUID().getMostSignificantBits() ^ HashCommon.mix(var2.getUUID().getLeastSignificantBits() ^ var1.id() * -7046029254386353131L)
         );
         double var9 = Fragility.inverse(unit(var22));
         boolean var11 = dressed(var2);
         double var12 = 0.0;
         int var14 = 0;

         for (EquipmentSlot var18 : SLOTS) {
            BurnInjury.Cover var19 = cover(var2.getItemBySlot(var18), var18, var11);
            double var20 = area(var18);
            if (var18 == EquipmentSlot.CHEST && var19 == BurnInjury.Cover.THIN) {
               var12 += 5.4;
               var20 -= 5.4;
            }

            if (var19 == BurnInjury.Cover.SKIN) {
               var12 += var20;
            } else if (BurnInjury.ignites(var19, var3, var1.yieldKt())) {
               var14 = Math.max(var14, var19 == BurnInjury.Cover.THIN ? 10 : 20);
            }
         }

         if (var14 > 0 && var6) {
            var2.setSecondsOnFire(var14);
         }

         int var23 = BurnInjury.degree(var3, var1.yieldKt(), var9);
         if (var23 != 0 && !(var12 <= 0.0) && var2.getMobType() != MobType.UNDEAD) {
            MobEffectInstance var24 = var2.getEffect((MobEffect)ModEffects.BURNS.get());
            int var25 = var24 == null ? -1 : var24.getAmplifier();
            if (var25 < 10) {
               int var26 = BurnInjury.level(BurnInjury.shock(var23 == 2 ? var12 : 0.0, var23 == 3 ? var12 : 0.0));
               int var27 = var26 == 10
                  ? (int)Math.round(BurnInjury.shockHours(unit(HashCommon.mix(var22))) * 1000.0)
                  : (int)Math.round(BurnInjury.HEAL_DAYS[var23 - 1] * 24000.0);
               float var28 = (float)(BurnInjury.wound(var25, var26) * unburned(var2));
               if (var28 >= 0.5F && !(var2 instanceof Player var21 && var21.getAbilities().invulnerable)) {
                  var2.hurt(ModDamageTypes.source(var0, ModDamageTypes.NUCLEAR_THERMAL, (Entity)null, var5), var28);
               }

               if (var2.isAlive()) {
                  var2.addEffect(new MobEffectInstance((MobEffect)ModEffects.BURNS.get(), var27, var26, false, false, true));
               }
            }
         }
      }
   }

   private static double unburned(LivingEntity var0) {
      AttributeInstance var1 = var0.getAttribute(Attributes.MAX_HEALTH);
      if (var1 == null) {
         return var0.getMaxHealth();
      } else {
         AttributeInstance var2 = new AttributeInstance(var1.getAttribute(), var0x -> {});
         var2.replaceFrom(var1);
         var2.removeModifier(BurnsEffect.UUID_ID);
         return var2.getValue();
      }
   }

   private static boolean underWater(ServerLevel var0, LivingEntity var1) {
      double var2 = var1.getEyeY();
      BlockPos var4 = BlockPos.containing(var1.getX(), var2, var1.getZ());
      if (var0.getChunkSource().getChunkNow(var4.getX() >> 4, var4.getZ() >> 4) == null) {
         return false;
      } else {
         FluidState var5 = var0.getFluidState(var4);
         return var5.is(FluidTags.WATER) && var4.getY() + var5.getHeight(var0, var4) > var2;
      }
   }

   private static boolean dressed(LivingEntity var0) {
      return var0 instanceof Player || var0 instanceof Npc || var0 instanceof AbstractIllager || var0 instanceof Witch;
   }

   static BurnInjury.Cover cover(ItemStack var0, EquipmentSlot var1, boolean var2) {
      if (var0.isEmpty()) {
         if (!var2) {
            return BurnInjury.Cover.SKIN;
         } else {
            return switch (var1) {
               case HEAD -> BurnInjury.Cover.SKIN;
               case FEET -> BurnInjury.Cover.HEAVY;
               default -> BurnInjury.Cover.THIN;
            };
         }
      } else if (var0.getItem() instanceof ArmorItem var4 && var4.getMaterial() == ArmorMaterials.LEATHER) {
         return BurnInjury.Cover.HEAVY;
      } else {
         return var0.getItem() instanceof ElytraItem ? BurnInjury.Cover.THIN : BurnInjury.Cover.SOLID;
      }
   }

   private static double area(EquipmentSlot var0) {
      return switch (var0) {
         case HEAD -> 4.5;
         default -> 1.5;
         case CHEST -> 27.0;
         case LEGS -> 16.5;
      };
   }

   private static double unit(long var0) {
      return ((var0 >>> 11) + 0.5) * 1.110223E-16F;
   }
}
