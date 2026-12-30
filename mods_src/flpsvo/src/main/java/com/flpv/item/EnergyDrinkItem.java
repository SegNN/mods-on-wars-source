package com.flpv.item;

import com.flpv.FLPV;
import com.flpv.client.face.DrinkClient;
import com.flpv.client.render.CanItemRenderer;
import com.flpv.face.FLPVDrinks;
import com.flpv.ivf.IvfFleet;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

public class EnergyDrinkItem extends Item {
   public final EnergyDrinkItem.Kind kind;

   public EnergyDrinkItem(Properties var1, EnergyDrinkItem.Kind var2) {
      super(var1);
      this.kind = var2;
   }

   public InteractionResultHolder<ItemStack> use(Level var1, Player var2, InteractionHand var3) {
      ItemStack var4 = var2.getItemInHand(var3);
      if (var3 != InteractionHand.MAIN_HAND) {
         return InteractionResultHolder.pass(var4);
      } else if (handsTaken(var2)) {
         if (!var1.isClientSide) {
            var2.displayClientMessage(Component.translatable("flpv.drink.hands"), true);
         }

         return InteractionResultHolder.fail(var4);
      } else {
         if (var2 instanceof ServerPlayer var5) {
            FLPVDrinks.start(var5, this);
         } else if (var1.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> DrinkClient.begin(var2, this));
         }

         return InteractionResultHolder.consume(var4);
      }
   }

   public static boolean handsTaken(Player var0) {
      if (!var0.isPassenger()) {
         return false;
      } else {
         Entity var1 = IvfFleet.ridden(var0);
         int var2 = IvfFleet.seatOf(var1, var0);
         if (var2 <= 0) {
            return var2 == 0;
         } else {
            List var3 = IvfFleet.seatRoles(IvfFleet.modelId(var1));
            return var3 != null && var2 < var3.size() && !"PASSENGER".equals(var3.get(var2));
         }
      }
   }

   public void appendHoverText(ItemStack var1, @Nullable Level var2, List<Component> var3, TooltipFlag var4) {
      var3.add(Component.translatable("item.flpv.burn_" + this.kind.id + ".taste").withStyle(this.kind.colour));
      var3.add(Component.translatable("item.flpv.burn.tooltip").withStyle(ChatFormatting.GRAY));
      var3.add(Component.translatable("item.flpv.burn.tooltip2").withStyle(ChatFormatting.DARK_GRAY));
      var3.add(Component.translatable("item.flpv.burn.tooltip3").withStyle(ChatFormatting.RED));
   }

   public void initializeClient(Consumer<IClientItemExtensions> var1) {
      var1.accept(new IClientItemExtensions() {
         private BlockEntityWithoutLevelRenderer renderer;
         private boolean failed;

         public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (this.renderer == null && !this.failed) {
               try {
                  this.renderer = new CanItemRenderer();
               } catch (Throwable var2) {
                  this.failed = true;
                  FLPV.LOGGER.error("[Drink] CanItemRenderer init failed; using the default item renderer", var2);
               }
            }

            return this.renderer != null ? this.renderer : IClientItemExtensions.super.getCustomRenderer();
         }

         public ArmPose getArmPose(LivingEntity var1, InteractionHand var2, ItemStack var3) {
            return DrinkClient.armPose(var1, var2);
         }
      });
   }

   public static enum Kind {
      GREEN("green", ChatFormatting.GREEN),
      YELLOW("yellow", ChatFormatting.LIGHT_PURPLE);

      public final String id;
      final ChatFormatting colour;

      private Kind(String var3, ChatFormatting var4) {
         this.id = var3;
         this.colour = var4;
      }
   }
}
