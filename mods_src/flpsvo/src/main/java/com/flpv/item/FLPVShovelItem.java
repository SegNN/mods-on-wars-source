package com.flpv.item;

import com.flpv.client.FLPVClientData;
import com.flpv.client.org.OrgTags;
import com.flpv.data.FLPVRanks;
import com.flpv.economy.FLPVFractureArmor;
import com.flpv.pvd.FLPVPvdPosts;
import com.flpv.pvd.FLPVTrench;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class FLPVShovelItem extends ShovelItem implements GeoItem {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

   public FLPVShovelItem(Properties var1) {
      super(Tiers.IRON, 1.5F, -3.0F, var1);
   }

   public InteractionResult useOn(UseOnContext var1) {
      Player var2 = var1.getPlayer();
      if (var2 == null) {
         return InteractionResult.PASS;
      } else if (!mayUse(var2)) {
         return InteractionResult.FAIL;
      } else if (var2.isShiftKeyDown()) {
         if (var2 instanceof ServerPlayer var3) {
            FLPVPvdPosts.menu(var3);
         }

         return InteractionResult.sidedSuccess(var1.getLevel().isClientSide);
      } else {
         var2.startUsingItem(var1.getHand());
         return InteractionResult.CONSUME;
      }
   }

   public InteractionResultHolder<ItemStack> use(Level var1, Player var2, InteractionHand var3) {
      ItemStack var4 = var2.getItemInHand(var3);
      if (!mayUse(var2)) {
         return InteractionResultHolder.fail(var4);
      } else if (var2.isShiftKeyDown()) {
         if (var2 instanceof ServerPlayer var5) {
            FLPVPvdPosts.menu(var5);
         }

         return InteractionResultHolder.sidedSuccess(var4, var1.isClientSide);
      } else {
         var2.startUsingItem(var3);
         return InteractionResultHolder.consume(var4);
      }
   }

   public int getUseDuration(ItemStack var1) {
      return 72000;
   }

   public UseAnim getUseAnimation(ItemStack var1) {
      return UseAnim.NONE;
   }

   public void onUseTick(Level var1, LivingEntity var2, ItemStack var3, int var4) {
      if (var2 instanceof ServerPlayer var5) {
         FLPVTrench.tick(var5, this.getUseDuration(var3) - var4);
      }
   }

   private static boolean mayUse(Player var0) {
      if (var0 instanceof ServerPlayer var1) {
         if (!FLPVFractureArmor.trenchAllowed(var1) && !snow(var0)) {
            var1.displayClientMessage(Component.literal("§cКопать и строить могут ШБ, РБ, ВП, ЛБ, командиры, генерал и ЧВК. Снег чистят все."), true);
            return false;
         } else {
            return true;
         }
      } else {
         return mayDig(var0) || snow(var0);
      }
   }

   private static boolean snow(Player var0) {
      return !var0.isShiftKeyDown() && FLPVTrench.snowTarget(var0.level(), var0) != null;
   }

   public static boolean mayDig(Player var0) {
      return !var0.level().isClientSide || FLPVShovelItem.Client.mayUse(var0);
   }

   public void releaseUsing(ItemStack var1, Level var2, LivingEntity var3, int var4) {
      if (var3 instanceof ServerPlayer var5) {
         FLPVTrench.stop(var5);
      }
   }

   public void registerControllers(ControllerRegistrar var1) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public void initializeClient(Consumer<IClientItemExtensions> var1) {
      var1.accept(new IClientItemExtensions() {
         private FLPVShovelItemRenderer renderer;

         public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (this.renderer == null) {
               this.renderer = new FLPVShovelItemRenderer();
            }

            return this.renderer;
         }
      });
   }

   private static final class Client {
      static boolean mayUse(Player var0) {
         UUID var1 = var0.getUUID();
         if (!var0.hasPermissions(2) && !FLPVClientData.isGeneral(var1) && !FLPVClientData.isUnitCommander(var1) && OrgTags.ownPmc() == null) {
            FLPVRanks.Subdivision var2 = FLPVClientData.getPlayerUnit(var1);
            return var2 == FLPVRanks.Subdivision.SB
               || var2 == FLPVRanks.Subdivision.RB
               || var2 == FLPVRanks.Subdivision.VP
               || var2 == FLPVRanks.Subdivision.LB
               || var2 == FLPVRanks.Subdivision.NONE && !FLPVClientData.knowsUnits();
         } else {
            return true;
         }
      }
   }
}
