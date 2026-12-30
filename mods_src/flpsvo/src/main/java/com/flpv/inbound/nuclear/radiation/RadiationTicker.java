package com.flpv.inbound.nuclear.radiation;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.NuclearEvents;
import com.flpv.inbound.nuclear.model.SicknessModel;
import com.flpv.inbound.registry.ModAttachments;
import com.flpv.inbound.registry.ModDamageTypes;
import com.flpv.inbound.registry.ModEffects;
import it.unimi.dsi.fastutil.HashCommon;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHealEvent;

public final class RadiationTicker {
   public static final double GY_PER_R = 0.01;
   private static final double HOURS_PER_SECOND = 0.02;
   private static final UUID HEALTH_PENALTY = UUID.nameUUIDFromBytes(Inbound.id("radiation_sickness").toString().getBytes(StandardCharsets.UTF_8));

   private RadiationTicker() {
   }

   public static RadiationDose dose(LivingEntity var0) {
      return ModAttachments.existing(var0, ModAttachments.RADIATION).orElse(RadiationDose.NONE);
   }

   public static boolean affectsMob(LivingEntity var0) {
      return var0 instanceof Mob && var0.getMobType() != MobType.UNDEAD;
   }

   public static void addDose(LivingEntity var0, float var1) {
      addDose(var0, var1, var0.level().getGameTime());
   }

   public static void addDose(LivingEntity var0, float var1, long var2) {
      RadiationDose var4 = dose(var0);
      float var5 = var4.doseGy() + var1;
      set(
         var0,
         new RadiationDose(
            var5, var4.contamination(), !var4.isExposed() && !(var5 < 1.0F) ? Math.min(var2, var0.level().getGameTime()) : var4.exposedAt(), var4.rate()
         )
      );
      if (!(var0 instanceof Player) && var5 >= 1.0F && !var0.hasEffect((MobEffect)ModEffects.RADIATION_SICKNESS.get())) {
         var0.addEffect(new MobEffectInstance((MobEffect)ModEffects.RADIATION_SICKNESS.get(), -1, 0, true, false, false));
      }
   }

   public static void clear(ServerPlayer var0) {
      set(var0, RadiationDose.NONE);
      AttributeInstance var1 = var0.getAttribute(Attributes.MAX_HEALTH);
      if (var1 != null) {
         var1.removeModifier(HEALTH_PENALTY);
      }

      var0.removeEffect((MobEffect)ModEffects.RADIATION_SICKNESS.get());
   }

   public static void sync(ServerPlayer var0) {
      RadiationDose var1 = dose(var0);
      InboundNetwork.sendToPlayer(var0, new S2C.Radiation(var1.doseGy(), var1.rate(), var1.contamination(), stage(var0, var1).ordinal()));
   }

   private static void set(LivingEntity var0, RadiationDose var1) {
      RadiationDose var2 = dose(var0);
      ModAttachments.set(var0, ModAttachments.RADIATION, var1);
      if (var0 instanceof ServerPlayer var3
         && (
            Math.abs(var2.doseGy() - var1.doseGy()) > 0.005
               || Math.abs(var2.rate() - var1.rate()) > Math.max(0.01, var2.rate() * 0.05)
               || Math.abs(var2.contamination() - var1.contamination()) > 0.05
         )) {
         InboundNetwork.sendToPlayer(var3, new S2C.Radiation(var1.doseGy(), var1.rate(), var1.contamination(), stage(var3, var1).ordinal()));
      }
   }

   public static void tick(ServerLevel var0) {
   }

   private static void tick(ServerLevel var0, ServerPlayer var1, NuclearEvents var2) {
      long var3 = var0.getGameTime();
      double var5 = 0.0;
      boolean var7 = false;

      for (Detonation var9 : var2.detonations()) {
         var5 += var9.falloutRate(var1.getX(), var1.getZ(), var3 - var9.gameTime());
         if (var9.blackRain(var1.getX(), var1.getZ(), var3 - var9.gameTime())) {
            var7 = true;
         }
      }

      RadiationDose var19 = dose(var1);
      double var20 = var19.contamination();
      if (var1.isInWater()) {
         var20 *= 0.8;
      }

      if (var20 < 0.01) {
         var20 = 0.0;
      }

      double var11 = (var5 >= 0.01 ? var5 * Shielding.fallout(var0, middle(var1)) : 0.0) + var20;
      double var13 = var19.doseGy() + (var1.isCreative() ? 0.0 : var11 * 0.01 * 0.02);
      long var15 = !var19.isExposed() && !(var13 < 1.0) ? var3 : var19.exposedAt();
      RadiationDose var17 = new RadiationDose((float)var13, (float)var20, var15, (float)var11);
      set(var1, var17);
      sickness(var0, var1, var17);
   }

   public static Vec3 middle(LivingEntity var0) {
      return var0.position().add(0.0, var0.getBbHeight() * 0.5, 0.0);
   }

   private static SicknessModel.Stage stage(LivingEntity var0, RadiationDose var1) {
      return !var1.isExposed()
         ? SicknessModel.Stage.NONE
         : SicknessModel.stage(var1.doseGy(), hoursSinceExposure(var0, var1), SicknessModel.fated(var1.doseGy(), fate(var0, var1)));
   }

   static double fate(LivingEntity var0, RadiationDose var1) {
      long var2 = HashCommon.mix(var0.getUUID().getMostSignificantBits() ^ HashCommon.mix(var0.getUUID().getLeastSignificantBits() ^ var1.exposedAt()));
      return (var2 >>> 11) * 1.110223E-16F;
   }

   private static double hoursSinceExposure(LivingEntity var0, RadiationDose var1) {
      return (var0.level().getGameTime() - var1.exposedAt()) / 1000.0;
   }

   static boolean tickMob(ServerLevel var0, LivingEntity var1) {
      RadiationDose var2 = dose(var1);
      if (!var2.isExposed()) {
         return false;
      } else if (hoursSinceExposure(var1, var2) < SicknessModel.onsetHours(var2.doseGy())) {
         return true;
      } else {
         sickness(var0, var1, var2);
         return stage(var1, var2) != SicknessModel.Stage.NONE;
      }
   }

   private static void sickness(ServerLevel var0, LivingEntity var1, RadiationDose var2) {
      SicknessModel.Stage var3 = stage(var1, var2);
      AttributeInstance var4 = var1.getAttribute(Attributes.MAX_HEALTH);
      double var5 = var3 != SicknessModel.Stage.MANIFEST && var3 != SicknessModel.Stage.FATAL ? 0.0 : SicknessModel.maxHealthPenalty(var2.doseGy());
      if (var4 != null) {
         var4.removeModifier(HEALTH_PENALTY);
         if (var5 > 0.0) {
            var4.addTransientModifier(new AttributeModifier(HEALTH_PENALTY, "radiation_sickness", -var5, Operation.ADDITION));
         }
      }

      if (var1 instanceof ServerPlayer var7) {
         if (var3 == SicknessModel.Stage.NONE) {
            var7.removeEffect((MobEffect)ModEffects.RADIATION_SICKNESS.get());
         } else {
            var7.addEffect(new MobEffectInstance((MobEffect)ModEffects.RADIATION_SICKNESS.get(), 60, var3.ordinal() - 1, true, false, true));
            switch (var3) {
               case PRODROMAL:
                  var7.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, true, false, false));
                  if (var0.random.nextFloat() < 0.04F) {
                     vomit(var0, var7);
                  }
                  break;
               case MANIFEST:
               case FATAL:
                  int var8 = (int)Math.round(SicknessModel.hungerMultiplier(var2.doseGy()) * 2.0) - 2;
                  if (var8 >= 0) {
                     var7.addEffect(new MobEffectInstance(MobEffects.HUNGER, 60, var8, true, false, false));
                  }

                  manifest(var0, var7, var2, var3);
                  if (var3 == SicknessModel.Stage.FATAL && var0.random.nextFloat() < 0.05F) {
                     vomit(var0, var7);
                  }
            }
         }
      } else if (var3 == SicknessModel.Stage.MANIFEST || var3 == SicknessModel.Stage.FATAL) {
         manifest(var0, var1, var2, var3);
      }
   }

   private static void manifest(ServerLevel var0, LivingEntity var1, RadiationDose var2, SicknessModel.Stage var3) {
      int var4 = SicknessModel.weaknessAmplifier(var2.doseGy());
      if (var4 >= 0) {
         var1.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, var4, true, false, false));
      }

      if (var3 == SicknessModel.Stage.FATAL) {
         var1.hurt(ModDamageTypes.source(var0, ModDamageTypes.RADIATION, (Entity)null, (Entity)null), Math.max(1.0F, var2.doseGy() / 5.0F));
      }
   }

   private static void vomit(ServerLevel var0, ServerPlayer var1) {
      var1.getFoodData().setFoodLevel(Math.max(0, var1.getFoodData().getFoodLevel() - 3));
      var1.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0, true, false, false));
      var0.playSound((Player)null, var1.blockPosition(), SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 1.0F, 0.6F);
      var0.sendParticles(
         new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.ROTTEN_FLESH)),
         var1.getX(),
         var1.getEyeY() - 0.2,
         var1.getZ(),
         12,
         0.1,
         0.1,
         0.1,
         0.12
      );
   }

   public static void onHeal(LivingHealEvent var0) {
      LivingEntity var1 = var0.getEntity();
      if (!var1.level().isClientSide()) {
         RadiationDose var2 = dose(var1);
         SicknessModel.Stage var3 = stage(var1, var2);
         if ((var3 == SicknessModel.Stage.MANIFEST || var3 == SicknessModel.Stage.FATAL) && SicknessModel.noRegeneration(var2.doseGy())) {
            var0.setCanceled(true);
         }
      }
   }
}
