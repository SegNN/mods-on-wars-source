package com.flpv.item;

import com.flpv.FLPV;
import com.flpv.client.face.MedClient;
import com.flpv.client.render.MedItemRenderer;
import com.flpv.medical.FLPVMedicine;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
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

public class MedicalItem extends Item {
   public static final int KIT_USES = 3;
   public final boolean kit;

   public MedicalItem(Properties var1, boolean var2) {
      super(var1);
      this.kit = var2;
   }

   public static boolean isKit(ItemStack var0) {
      return var0.getItem() instanceof MedicalItem var1 && var1.kit;
   }

   public int self() {
      return this.kit ? 2 : 1;
   }

   public InteractionResultHolder<ItemStack> use(Level var1, Player var2, InteractionHand var3) {
      ItemStack var4 = var2.getItemInHand(var3);
      if (var3 != InteractionHand.MAIN_HAND) {
         return InteractionResultHolder.pass(var4);
      } else if (EnergyDrinkItem.handsTaken(var2)) {
         if (!var1.isClientSide) {
            var2.displayClientMessage(Component.translatable("flpv.drink.hands"), true);
         }

         return InteractionResultHolder.fail(var4);
      } else {
         if (var2 instanceof ServerPlayer var5) {
            FLPVMedicine.start(var5, this);
         } else if (var1.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MedClient.begin(var2, this));
         }

         return InteractionResultHolder.consume(var4);
      }
   }

   public boolean isEnchantable(ItemStack var1) {
      return false;
   }

   public boolean isValidRepairItem(ItemStack var1, ItemStack var2) {
      return false;
   }

   public void appendHoverText(ItemStack var1, @Nullable Level var2, List<Component> var3, TooltipFlag var4) {
      String var5 = this.kit ? "item.flpv.medkit" : "item.flpv.bandage";
      if (this.kit) {
         var3.add(Component.translatable(var5 + ".left", new Object[]{var1.getMaxDamage() - var1.getDamageValue(), var1.getMaxDamage()}).withStyle(ChatFormatting.YELLOW));
      }

      var3.add(Component.translatable(var5 + ".tooltip").withStyle(ChatFormatting.GRAY));
      var3.add(Component.translatable(var5 + ".tooltip2").withStyle(ChatFormatting.GRAY));
   }

   public void initializeClient(Consumer<IClientItemExtensions> var1) {
      var1.accept(new IClientItemExtensions() {
         private BlockEntityWithoutLevelRenderer renderer;
         private boolean failed;

         public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (this.renderer == null && !this.failed) {
               try {
                  this.renderer = new MedItemRenderer();
               } catch (Throwable var2) {
                  this.failed = true;
                  FLPV.LOGGER.error("[Medicine] MedItemRenderer init failed; using the default item renderer", var2);
               }
            }

            return this.renderer != null ? this.renderer : IClientItemExtensions.super.getCustomRenderer();
         }
      });
   }
}
