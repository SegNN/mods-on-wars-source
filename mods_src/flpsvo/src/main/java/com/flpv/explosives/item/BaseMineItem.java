package com.flpv.explosives.item;

import com.flpv.FLPV;
import com.flpv.explosives.MinePlanting;
import com.flpv.explosives.client.render.MineItemRenderer;
import com.flpv.explosives.entity.BaseMineEntity;
import java.util.function.Consumer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public abstract class BaseMineItem extends Item implements GeoItem {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

   public BaseMineItem(Properties var1) {
      super(var1);
   }

   public int plantTicks() {
      return 0;
   }

   public abstract float width();

   public abstract float height();

   public abstract BaseMineEntity createMine(Level var1, Vec3 var2, LivingEntity var3);

   @NotNull
   public InteractionResultHolder<ItemStack> use(Level var1, Player var2, @NotNull InteractionHand var3) {
      ItemStack var4 = var2.getItemInHand(var3);
      if (this.plantTicks() > 0) {
         if (var3 != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.pass(var4);
         } else if (!(
            var2 instanceof ServerPlayer var6
               ? !MinePlanting.begin(var6, this)
               : !var2.onGround() || var2.isPassenger() || MinePlanting.spot(var1, var2, this.width(), this.height()) == null
         )) {
            var2.startUsingItem(var3);
            return InteractionResultHolder.consume(var4);
         } else {
            return InteractionResultHolder.fail(var4);
         }
      } else {
         if (!var1.isClientSide) {
            BaseMineEntity var5 = this.createMine(var1, var2.getEyePosition().add(0.0, -0.35, 0.0), var2);
            var5.setYRot(var1.random.nextFloat() * 360.0F);
            var5.setDeltaMovement(var2.getLookAngle().scale(0.5).add(var2.getDeltaMovement().multiply(1.0, 0.0, 1.0)));
            var1.addFreshEntity(var5);
         }

         var2.getCooldowns().addCooldown(this, 20);
         if (!var2.getAbilities().instabuild) {
            var4.shrink(1);
         }

         return InteractionResultHolder.success(var4);
      }
   }

   public int getUseDuration(ItemStack var1) {
      return this.plantTicks();
   }

   public UseAnim getUseAnimation(ItemStack var1) {
      return UseAnim.NONE;
   }

   public void onUseTick(Level var1, LivingEntity var2, ItemStack var3, int var4) {
      if (var2 instanceof ServerPlayer var5) {
         MinePlanting.tick(var5, this.getUseDuration(var3) - var4);
      }
   }

   public void releaseUsing(ItemStack var1, Level var2, LivingEntity var3, int var4) {
      if (var3 instanceof ServerPlayer var5) {
         MinePlanting.stop(var5);
      }
   }

   public ItemStack finishUsingItem(ItemStack var1, Level var2, LivingEntity var3) {
      if (var3 instanceof ServerPlayer var4 && MinePlanting.finish(var4)) {
         var4.getCooldowns().addCooldown(this, 10);
         if (!var4.getAbilities().instabuild) {
            var1.shrink(1);
         }
      }

      return var1;
   }

   public void registerControllers(ControllerRegistrar var1) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public void initializeClient(Consumer<IClientItemExtensions> var1) {
      var1.accept(new IClientItemExtensions() {
         private MineItemRenderer renderer;
         private boolean failed;

         public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (this.renderer == null && !this.failed) {
               try {
                  this.renderer = new MineItemRenderer();
               } catch (Throwable var2) {
                  this.failed = true;
                  FLPV.LOGGER.error("FrontPole: MineItemRenderer init failed; using default item renderer", var2);
               }
            }

            return this.renderer != null ? this.renderer : IClientItemExtensions.super.getCustomRenderer();
         }
      });
   }
}
