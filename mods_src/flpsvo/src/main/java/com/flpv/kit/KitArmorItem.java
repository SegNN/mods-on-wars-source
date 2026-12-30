package com.flpv.kit;

import com.flpv.kit.client.KitClientItems;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class KitArmorItem extends ArmorItem implements GeoItem, KitModelItem {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private final KitPiece piece;
   private final Map<KitAnchor, Supplier<? extends KitPartItem>> defaults;
   private static final Set<String> CLOSED = Set.of("helmet_zsh7", "helmet_hgu55", "helmet_pilot_pmc");
   public static final String CLOSED_TEXT = "На лётный шлем ничего не вешается";

   public KitArmorItem(ArmorMaterial var1, Type var2, Properties var3, KitPiece var4, Map<KitAnchor, Supplier<? extends KitPartItem>> var5) {
      super(var1, var2, var3);
      this.piece = var4;
      this.defaults = var5;
   }

   public static boolean takesPouches(ItemStack var0) {
      return var0.getItem() instanceof KitArmorItem var1 ? var1.getType() == Type.CHESTPLATE : KitFpSets.takesPouches(var0.getItem());
   }

   public static boolean closed(ItemStack var0) {
      return flying(var0) || KitData.coveredFace(var0);
   }

   public static boolean noParts(ItemStack var0) {
      return flying(var0) || hat(var0);
   }

   public static boolean hat(ItemStack var0) {
      return var0.getItem() instanceof KitArmorItem var1 && var1.getType() == Type.HELMET && var1.getDefense() == 0;
   }

   public static String noPartsText(ItemStack var0) {
      return hat(var0) ? "На головной убор ничего не вешается" : "На лётный шлем ничего не вешается";
   }

   private static boolean flying(ItemStack var0) {
      return var0.getItem() instanceof KitArmorItem var1 && var1.getType() == Type.HELMET && CLOSED.contains(var1.piece.geo());
   }

   @Override
   public KitPiece piece() {
      return this.piece;
   }

   public ItemStack create(KitCamo var1) {
      ItemStack var2 = new ItemStack(this);
      KitData.setCamo(var2, this.piece.camoOr(var1));
      this.defaults.forEach((var3, var4) -> KitData.setAttachment(var2, var3, new KitData.Part(var4.get(), this.piece.camoOr(var1))));
      return var2;
   }

   public ItemStack getDefaultInstance() {
      return this.create(this.piece.defaultCamo());
   }

   public Component getName(ItemStack var1) {
      return KitModelItem.withCamo(super.getName(var1), this.piece, var1);
   }

   public void appendHoverText(ItemStack var1, Level var2, List<Component> var3, TooltipFlag var4) {
      if (this.type == Type.CHESTPLATE) {
         Map<KitAnchor, KitData.Part> var5 = KitData.attachments(var1);
         if (!var5.isEmpty()) {
            var3.add(Component.literal("Навеска:").withStyle(ChatFormatting.GRAY));
            var5.forEach(
               (var1x, var2x) -> var3.add(
                  Component.literal(" " + var1x.title + ": ")
                     .withStyle(ChatFormatting.DARK_GRAY)
                     .append(var2x.stack().getHoverName().copy().withStyle(ChatFormatting.GRAY))
               )
            );
         }

         for (KitAnchor var9 : KitAnchor.BODY) {
            if (var9.carrier() == this.type.getSlot()) {
               ghillie(var1, var9, var3);
            }
         }
      } else if (this.type == Type.LEGGINGS) {
         for (KitAnchor var16 : KitAnchor.BODY) {
            if (var16.carrier() == this.type.getSlot()) {
               ghillie(var1, var16, var3);
            }
         }
      } else if (this.type == Type.HELMET) {
         if (flying(var1)) {
            var3.add(Component.literal("Лётный: светофильтр и кислородная маска").withStyle(ChatFormatting.DARK_GRAY));
         }

         for (KitAnchor var17 : KitAnchor.HELMET) {
            KitData.Part var18 = KitData.helmetPart(var1, var17);
            if (var18 != null) {
               var3.add(
                  Component.literal(var17.title + ": ")
                     .withStyle(ChatFormatting.DARK_GRAY)
                     .append(var18.stack().getHoverName().copy().withStyle(ChatFormatting.GRAY))
               );
            }
         }
      }

      KitDonate.tooltip(this, var3);
   }

   private static void ghillie(ItemStack var0, KitAnchor var1, List<Component> var2) {
      KitData.Part var3 = KitData.helmetPart(var0, var1);
      if (var3 != null) {
         var2.add(
            Component.literal(var1.title + ": ")
               .withStyle(ChatFormatting.DARK_GRAY)
               .append(var3.stack().getHoverName().copy().withStyle(ChatFormatting.GRAY))
         );
      }
   }

   public void initializeClient(Consumer<IClientItemExtensions> var1) {
      var1.accept(KitClientItems.armor(this));
   }

   public void registerControllers(ControllerRegistrar var1) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
