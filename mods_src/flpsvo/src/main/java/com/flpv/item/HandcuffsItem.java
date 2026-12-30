package com.flpv.item;

import com.flpv.FLPV;
import com.flpv.client.render.HandcuffsItemRenderer;
import com.flpv.kpz.FLPVKpz;
import com.flpv.server.admin.FLPVActionLog;
import java.util.function.Consumer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class HandcuffsItem extends Item implements GeoItem {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

   public HandcuffsItem(Properties var1) {
      super(var1);
   }

   public InteractionResult interactLivingEntity(ItemStack var1, Player var2, LivingEntity var3, InteractionHand var4) {
      if (var2.level().isClientSide) {
         return var3 instanceof Player ? InteractionResult.SUCCESS : InteractionResult.PASS;
      } else if (var2 instanceof ServerPlayer var5 && var3 instanceof ServerPlayer var6) {
         String var7 = var6.getGameProfile().getName();
         if (FLPVKpz.isCuffed(var6.getUUID())) {
            var5.sendSystemMessage(
               Component.literal("§c[Взаимодействие] Игрок уже в наручниках. Снять их можно ключом (он у того, кто надел) или через быстрое меню.")
            );
            return InteractionResult.CONSUME;
         } else {
            String var8 = FLPVKpz.cuff(var5, var6);
            if (var8 != null) {
               var5.sendSystemMessage(Component.literal("§c[Взаимодействие] " + var8));
               return InteractionResult.CONSUME;
            } else {
               FLPVActionLog.log(var5.getGameProfile().getName(), var7, "надел наручники");
               var5.sendSystemMessage(Component.literal("§7[Взаимодействие] §fВы надели наручники на игрока §e" + var7 + "§f: в руке ключ от них."));
               return InteractionResult.CONSUME;
            }
         }
      } else {
         return InteractionResult.PASS;
      }
   }

   public void registerControllers(ControllerRegistrar var1) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public void initializeClient(Consumer<IClientItemExtensions> var1) {
      var1.accept(new IClientItemExtensions() {
         private HandcuffsItemRenderer renderer;
         private boolean failed;

         public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (this.renderer == null && !this.failed) {
               try {
                  this.renderer = new HandcuffsItemRenderer();
               } catch (Throwable var2) {
                  this.failed = true;
                  FLPV.LOGGER.error("FrontPunch: HandcuffsItemRenderer init failed; using the default item renderer", var2);
               }
            }

            return this.renderer != null ? this.renderer : IClientItemExtensions.super.getCustomRenderer();
         }
      });
   }
}
