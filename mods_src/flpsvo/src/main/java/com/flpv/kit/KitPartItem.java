package com.flpv.kit;

import com.flpv.kit.client.KitClientItems;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class KitPartItem extends Item implements GeoItem, KitModelItem {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private final KitPiece piece;

   public KitPartItem(Properties var1, KitPiece var2) {
      super(var1);
      this.piece = var2;
   }

   @Override
   public KitPiece piece() {
      return this.piece;
   }

   public boolean forHelmet() {
      return this.piece.nativeAnchor().onHelmet();
   }

   private EquipmentSlot carrier() {
      EquipmentSlot var1 = this.piece.nativeAnchor().carrier();
      return var1 == null ? EquipmentSlot.CHEST : var1;
   }

   private boolean pouch() {
      return this.piece.nativeAnchor().carrier() == null;
   }

   private String carrierName() {
      EquipmentSlot var1 = this.carrier();
      return var1 == EquipmentSlot.HEAD ? "шлем" : (var1 == EquipmentSlot.LEGS ? "штаны" : "жилет");
   }

   public ItemStack create(KitCamo var1) {
      ItemStack var2 = new ItemStack(this);
      KitCamo var3 = this.piece.camoOr(var1);
      if (var3 != null) {
         KitData.setCamo(var2, var3);
      }

      return var2;
   }

   public ItemStack getDefaultInstance() {
      return this.create(this.piece.defaultCamo());
   }

   public Component getName(ItemStack var1) {
      return KitModelItem.withCamo(super.getName(var1), this.piece, var1);
   }

   public InteractionResultHolder<ItemStack> use(Level var1, Player var2, InteractionHand var3) {
      ItemStack var4 = var2.getItemInHand(var3);
      ItemStack var5 = var2.getItemBySlot(this.carrier());
      if (!(var5.getItem() instanceof ArmorItem)) {
         if (!var1.isClientSide) {
            var2.displayClientMessage(Component.literal(this.piece.nativeAnchor().needs()).withStyle(ChatFormatting.RED), true);
         }

         return InteractionResultHolder.fail(var4);
      } else if (this.pouch() && !KitArmorItem.takesPouches(var5)) {
         if (!var1.isClientSide) {
            var2.displayClientMessage(Component.literal("Подсумки вешаются только на базовый жилет").withStyle(ChatFormatting.RED), true);
         }

         return InteractionResultHolder.fail(var4);
      } else if (KitArmorItem.noParts(var5)) {
         if (!var1.isClientSide) {
            var2.displayClientMessage(Component.literal(KitArmorItem.noPartsText(var5)).withStyle(ChatFormatting.RED), true);
         }

         return InteractionResultHolder.fail(var4);
      } else if (this.piece.fits(KitAnchor.NVG) && KitFpSets.vision(var5)) {
         if (!var1.isClientSide) {
            var2.displayClientMessage(Component.literal("У этого шлема уже есть свой ПНВ").withStyle(ChatFormatting.RED), true);
         }

         return InteractionResultHolder.fail(var4);
      } else if (var2 instanceof ServerPlayer var6 && !KitDonate.may(var6, this)) {
         var2.displayClientMessage(Component.literal("Эту вещь надевает только тот, кто её купил").withStyle(ChatFormatting.RED), true);
         return InteractionResultHolder.fail(var4);
      } else {
         KitAnchor var8 = this.freePlace(var5);
         if (var8 == null) {
            if (!var1.isClientSide) {
               var2.displayClientMessage(
                  Component.literal(!this.pouch() ? "Это место уже занято" : "На жилете нет свободного места под этот подсумок")
                     .withStyle(ChatFormatting.RED),
                  true
               );
            }

            return InteractionResultHolder.fail(var4);
         } else {
            if (!var1.isClientSide) {
               KitData.Part var7 = new KitData.Part(this, KitData.camo(var4));
               if (var8.carrier() != null) {
                  KitData.setHelmetPart(var5, var8, var7);
               } else {
                  KitData.setAttachment(var5, var8, var7);
               }

               if (!var2.getAbilities().instabuild) {
                  var4.shrink(1);
               }

               var1.playSound(null, var2.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 0.8F, 1.1F);
               var2.displayClientMessage(Component.literal(var8.title + ": " + this.getName(var4).getString()).withStyle(ChatFormatting.GRAY), true);
            }

            return InteractionResultHolder.sidedSuccess(var4, var1.isClientSide);
         }
      }
   }

   public KitAnchor freePlace(ItemStack var1) {
      if (!this.pouch()) {
         if (KitData.helmetPart(var1, this.piece.nativeAnchor()) == null) {
            return this.piece.nativeAnchor();
         } else {
            for (KitAnchor var6 : this.piece.fits()) {
               if (var6.carrier() == this.carrier() && KitData.helmetPart(var1, var6) == null) {
                  return var6;
               }
            }

            return null;
         }
      } else {
         Map var2 = KitData.attachments(var1);
         if (this.piece.fits(this.piece.nativeAnchor()) && !var2.containsKey(this.piece.nativeAnchor())) {
            return this.piece.nativeAnchor();
         } else {
            for (KitAnchor var4 : this.piece.fits()) {
               if (!var2.containsKey(var4)) {
                  return var4;
               }
            }

            return null;
         }
      }
   }

   public void appendHoverText(ItemStack var1, Level var2, List<Component> var3, TooltipFlag var4) {
      StringBuilder var5 = new StringBuilder();

      for (KitAnchor var7 : this.piece.fits()) {
         var5.append(var5.isEmpty() ? "" : ", ").append(var7.title.toLowerCase(Locale.ROOT));
      }

      var3.add(Component.literal(this.pouch() ? "На бронежилет: " + var5 : this.piece.nativeAnchor().title).withStyle(ChatFormatting.DARK_GRAY));
      var3.add(
         Component.literal("ПКМ — повесить на " + (this.carrier() == EquipmentSlot.LEGS ? "надетые " : "надетый ") + this.carrierName())
            .withStyle(ChatFormatting.DARK_GRAY)
      );
      KitDonate.tooltip(this, var3);
   }

   public void initializeClient(Consumer<IClientItemExtensions> var1) {
      var1.accept(KitClientItems.part(this));
   }

   public void registerControllers(ControllerRegistrar var1) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
