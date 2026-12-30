package com.flpv.explosives.item;

import com.flpv.FLPV;
import com.flpv.explosives.Explosives;
import com.flpv.explosives.client.render.GrenadeItemRenderer;
import com.flpv.explosives.entity.GrenadeEntity;
import java.util.function.Consumer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class GrenadeItem extends Item implements GeoItem {
   private final int fuseTime;
   private final boolean isImpact;
   private final int shrapnelCount;
   private final float shrapnelDamage;
   private final double shrapnelRange;
   private final float blastLethalRadius;
   private final float blastMaxRadius;
   private final float shrapnelSpeedCap;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

   public GrenadeItem(Properties var1, int var2, boolean var3, int var4, float var5, double var6, float var8, float var9, float var10) {
      super(var1);
      this.fuseTime = var2;
      this.isImpact = var3;
      this.shrapnelCount = var4;
      this.shrapnelDamage = var5;
      this.shrapnelRange = var6;
      this.blastLethalRadius = var8;
      this.blastMaxRadius = var9;
      this.shrapnelSpeedCap = var10;
   }

   public int getMaxStackSize(ItemStack var1) {
      return 1;
   }

   public int getFuseTime() {
      return this.fuseTime;
   }

   public boolean isImpact() {
      return this.isImpact;
   }

   public int getShrapnelCount() {
      return this.shrapnelCount;
   }

   public float getShrapnelDamage() {
      return this.shrapnelDamage;
   }

   public double getShrapnelRange() {
      return this.shrapnelRange;
   }

   public float getBlastLethalRadius() {
      return this.blastLethalRadius;
   }

   public float getBlastMaxRadius() {
      return this.blastMaxRadius;
   }

   public float getShrapnelSpeedCap() {
      return this.shrapnelSpeedCap;
   }

   public InteractionResultHolder<ItemStack> use(Level var1, Player var2, InteractionHand var3) {
      ItemStack var4 = var2.getItemInHand(var3);
      var2.startUsingItem(var3);
      var1.playSound((Player)null, var2.getX(), var2.getY(), var2.getZ(), (SoundEvent)Explosives.PINPULL.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
      return InteractionResultHolder.consume(var4);
   }

   public void releaseUsing(ItemStack var1, Level var2, LivingEntity var3, int var4) {
      if (!var2.isClientSide && var3 instanceof Player var5) {
         int var6 = this.getUseDuration(var1) - var4;
         if (var6 > 3) {
            float var7 = Math.min(var6 / 10.0F, 1.5F);
            GrenadeEntity var8 = new GrenadeEntity((EntityType<? extends ThrowableItemProjectile>)Explosives.GRENADE_ENTITY.get(), var5, var2);
            var8.setItem(var1.copyWithCount(1));
            var8.setConfiguration(
               Math.max(20, this.fuseTime - var6),
               this.isImpact,
               this.shrapnelCount,
               this.shrapnelDamage,
               this.shrapnelRange,
               this.blastLethalRadius,
               this.blastMaxRadius,
               this.shrapnelSpeedCap
            );
            var8.shootFromRotation(var5, var5.getXRot(), var5.getYRot(), 0.0F, var7, 0.0F);
            var2.addFreshEntity(var8);
            var2.playSound(
               (Player)null, var5.getX(), var5.getY(), var5.getZ(), (SoundEvent)Explosives.THROW_OVERHAND.get(), SoundSource.PLAYERS, 1.0F, 1.0F
            );
            if (!var5.getAbilities().instabuild) {
               var1.shrink(1);
            }

            var5.getCooldowns().addCooldown(this, 20);
         }
      }
   }

   public int getUseDuration(ItemStack var1) {
      return Math.max(80, this.fuseTime);
   }

   public UseAnim getUseAnimation(ItemStack var1) {
      return UseAnim.SPEAR;
   }

   public void registerControllers(ControllerRegistrar var1) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public void initializeClient(Consumer<IClientItemExtensions> var1) {
      var1.accept(new IClientItemExtensions() {
         private GrenadeItemRenderer renderer;
         private boolean failed;

         public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (this.renderer == null && !this.failed) {
               try {
                  this.renderer = new GrenadeItemRenderer();
               } catch (Throwable var2) {
                  this.failed = true;
                  FLPV.LOGGER.error("FrontPole: GrenadeItemRenderer init failed; using default item renderer", var2);
               }
            }

            return this.renderer != null ? this.renderer : IClientItemExtensions.super.getCustomRenderer();
         }
      });
   }
}
