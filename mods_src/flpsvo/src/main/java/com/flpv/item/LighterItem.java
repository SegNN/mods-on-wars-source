package com.flpv.item;

import com.flpv.FLPV;
import com.flpv.client.face.LighterClient;
import com.flpv.client.render.LighterItemRenderer;
import com.flpv.face.FLPVFace;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

public class LighterItem extends Item {
   public LighterItem(Properties var1) {
      super(var1);
   }

   public InteractionResultHolder<ItemStack> use(Level var1, Player var2, InteractionHand var3) {
      ItemStack var4 = var2.getItemInHand(var3);
      if (!var1.isClientSide && var2 instanceof ServerPlayer var5) {
         if (FLPVFace.isLit(var5) && !FLPVFace.isVaping(var5)) {
            var5.displayClientMessage(Component.literal("Вы уже курите"), true);
            return InteractionResultHolder.consume(var4);
         } else {
            FLPVFace.startLighting(var5, true);
            return InteractionResultHolder.consume(var4);
         }
      } else {
         return InteractionResultHolder.consume(var4);
      }
   }

   public void appendHoverText(ItemStack var1, @Nullable Level var2, List<Component> var3, TooltipFlag var4) {
      var3.add(Component.translatable("item.flpv.lighter.tooltip").withStyle(ChatFormatting.GRAY));
      var3.add(Component.translatable("item.flpv.lighter.tooltip2").withStyle(ChatFormatting.DARK_GRAY));
   }

   public void initializeClient(Consumer<IClientItemExtensions> var1) {
      var1.accept(new IClientItemExtensions() {
         private BlockEntityWithoutLevelRenderer renderer;
         private boolean failed;

         public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (this.renderer == null && !this.failed) {
               try {
                  this.renderer = new LighterItemRenderer();
               } catch (Throwable var2) {
                  this.failed = true;
                  FLPV.LOGGER.error("FrontPunch: LighterItemRenderer init failed; using the default item renderer", var2);
               }
            }

            return this.renderer != null ? this.renderer : IClientItemExtensions.super.getCustomRenderer();
         }

         public ArmPose getArmPose(LivingEntity var1, InteractionHand var2, ItemStack var3) {
            return LighterClient.armPose(var1, var2);
         }
      });
   }
}
