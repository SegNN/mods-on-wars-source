package com.raiiiden.warborn.common.item;

import com.raiiiden.warborn.client.event.ClientKeyEvents;
import com.raiiiden.warborn.client.renderer.armor.WarbornGenericArmorRenderer;
import com.raiiiden.warborn.common.object.capability.ChestplateBundleCapabilityProvider;
import com.raiiiden.warborn.common.object.capability.ChestplateBundleHandler;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.BundleTooltip;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.core.animation.Animation.LoopType;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

public class WBArmorItem extends ArmorItem implements GeoItem, ICurioItem {
   public static final String TAG_GOGGLE = "goggle";
   public static final String TAG_NVG = "nvg";
   public static final String TAG_SIMPLE_NVG = "simple_nvg";
   public static final String TAG_THERMAL = "thermal";
   public static final String TAG_DIGITAL = "digital";
   public static final TagKey<Item> PLATE_COMPATIBLE = ItemTags.create(new ResourceLocation("fracturepoint", "plate_compatible"));
   private static final int MAX_STACK_SIZE = 100;
   private static final int MAX_SLOTS = 4;
   private static final int BAR_COLOR = Mth.color(0.4F, 0.4F, 1.0F);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private final String armorType;

   public WBArmorItem(ArmorMaterial armorMaterial, Type type, Properties properties, String armorType) {
      super(armorMaterial, type, properties.defaultDurability(armorMaterial.getDurabilityForType(type)));
      this.armorType = armorType;
   }

   public static boolean isChestplateItem(ItemStack stack) {
      return isPlateCompatible(stack);
   }

   public static int getTotalStoredItems(ItemStack chestplate) {
      return chestplate.getCapability(ForgeCapabilities.ITEM_HANDLER).map(handler -> {
         int total = 0;

         for (int i = 0; i < handler.getSlots(); i++) {
            total += handler.getStackInSlot(i).getCount();
         }

         return total;
      }).orElse(0);
   }

   public static boolean isValidInsert(ItemStack stack) {
      return stack.getItem().canFitInsideContainerItems() && !isArmor(stack);
   }

   public static Optional<ItemStack> removeItem(ItemStack chestplate) {
      return !isChestplateItem(chestplate) ? Optional.empty() : chestplate.getCapability(ForgeCapabilities.ITEM_HANDLER).map(handler -> {
         for (int i = handler.getSlots() - 1; i >= 0; i--) {
            ItemStack inSlot = handler.getStackInSlot(i);
            if (!inSlot.isEmpty()) {
               ItemStack removed = handler.extractItem(i, inSlot.getCount(), false);
               if (handler instanceof ChestplateBundleHandler cbh) {
                  cbh.saveToItem(chestplate);
               }

               return removed;
            }
         }

         return ItemStack.EMPTY;
      }).filter(stack -> !stack.isEmpty());
   }

   private static Stream<ItemStack> getContents(ItemStack stack) {
      return stack.getCapability(ForgeCapabilities.ITEM_HANDLER)
         .map(handler -> IntStream.range(0, handler.getSlots()).<ItemStack>mapToObj(handler::getStackInSlot).filter(s -> !s.isEmpty()))
         .orElse(Stream.empty());
   }

   public static boolean isArmor(ItemStack stack) {
      return stack.getItem() instanceof ArmorItem;
   }

   public static boolean hasVisionCapability(ItemStack stack) {
      if (!stack.isEmpty() && stack.getItem() instanceof ArmorItem) {
         if (((ArmorItem)stack.getItem()).getType() != Type.HELMET) {
            return false;
         } else {
            CompoundTag tag = stack.getTag();
            if (tag != null && tag.contains("goggle")) {
               return true;
            } else {
               ResourceLocation goggleTagId = new ResourceLocation("fracturepoint", "has_goggle");
               ResourceLocation nvgTagId = new ResourceLocation("fracturepoint", "has_nvg");
               ResourceLocation simpleNvgTagId = new ResourceLocation("fracturepoint", "has_simple_nvg");
               ResourceLocation thermalTagId = new ResourceLocation("fracturepoint", "has_thermal");
               ResourceLocation digitalTagId = new ResourceLocation("fracturepoint", "has_digital");
               return stack.is(TagKey.create(Registries.ITEM, goggleTagId))
                  || stack.is(TagKey.create(Registries.ITEM, nvgTagId))
                  || stack.is(TagKey.create(Registries.ITEM, simpleNvgTagId))
                  || stack.is(TagKey.create(Registries.ITEM, thermalTagId))
                  || stack.is(TagKey.create(Registries.ITEM, digitalTagId));
            }
         }
      } else {
         return false;
      }
   }

   public static boolean hasVisionMode(ItemStack stack, String visionTag) {
      if (!hasVisionCapability(stack)) {
         return false;
      } else {
         CompoundTag tag = stack.getTag();
         if (tag != null && tag.contains(visionTag)) {
            return true;
         } else if (!stack.isEmpty() && stack.getItem() instanceof ArmorItem) {
            ResourceLocation tagId = new ResourceLocation("fracturepoint", "has_" + visionTag);
            return stack.is(TagKey.create(Registries.ITEM, tagId));
         } else {
            return false;
         }
      }
   }

   public static void addVisionCapability(ItemStack stack, String visionTag) {
      if (!stack.isEmpty() && stack.getItem() instanceof ArmorItem) {
         if (((ArmorItem)stack.getItem()).getType() == Type.HELMET) {
            CompoundTag tag = stack.getOrCreateTag();
            tag.putBoolean("goggle", true);
            tag.putBoolean(visionTag, true);
         }
      }
   }

   public static boolean isPlateCompatible(ItemStack stack) {
      if (!stack.isEmpty() && stack.getItem() instanceof ArmorItem) {
         return ((ArmorItem)stack.getItem()).getType() != Type.CHESTPLATE ? false : stack.is(PLATE_COMPATIBLE);
      } else {
         return false;
      }
   }

   private static boolean isAnimatedHelmet(WBArmorItem item) {
      Set<String> animatedHelmets = Set.of(
         "insurgency_commander",
         "beta7_nvg",
         "beta7_nvg_ash",
         "beta7_nvg_slate",
         "nato_sqad_leader",
         "nato_sqad_leader_woodland",
         "nato_ukr",
         "nato_ukr_woodland",
         "killa",
         "tagilla"
      );
      return animatedHelmets.contains(item.getArmorType());
   }

   public boolean canFitInsideContainerItems() {
      return true;
   }

   public boolean overrideStackedOnOther(ItemStack chestplate, Slot slot, ClickAction action, Player player) {
      if (!(chestplate.getItem() instanceof WBArmorItem) || !isChestplateItem(chestplate)) {
         return false;
      } else if (action != ClickAction.SECONDARY) {
         return false;
      } else {
         ItemStack slotStack = slot.getItem();
         if (slotStack.isEmpty()) {
            if (player.isShiftKeyDown()) {
               Optional<ItemStack> extracted = removeItem(chestplate);
               if (extracted.isPresent()) {
                  ItemStack result = extracted.get();
                  slot.set(result);
                  this.playRemoveOneSound(player);
                  return true;
               }
            }

            return false;
         } else if (!isValidInsert(slotStack)) {
            return false;
         } else {
            chestplate.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(handler -> {
               ItemStack remaining = slotStack.copy();

               for (int i = 0; i < handler.getSlots() && !remaining.isEmpty(); i++) {
                  ItemStack leftover = handler.insertItem(i, remaining.copy(), false);
                  int inserted = remaining.getCount() - leftover.getCount();
                  remaining.shrink(inserted);
                  if (inserted > 0) {
                     this.playInsertSound(player);
                     if (handler instanceof ChestplateBundleHandler cbh) {
                        cbh.saveToItem(chestplate);
                     }
                  }
               }

               slot.set(remaining.isEmpty() ? ItemStack.EMPTY : remaining);
            });
            return true;
         }
      }
   }

   public boolean overrideOtherStackedOnMe(ItemStack chestplate, ItemStack itemBeingMoved, Slot slot, ClickAction action, Player player, SlotAccess access) {
      if (!(chestplate.getItem() instanceof WBArmorItem) || !isChestplateItem(chestplate)) {
         return false;
      } else if (action != ClickAction.SECONDARY || !slot.allowModification(player)) {
         return false;
      } else if (itemBeingMoved.isEmpty()) {
         removeItem(chestplate).ifPresent(removed -> {
            access.set(removed);
            this.playRemoveOneSound(player);
         });
         return true;
      } else if (!isValidInsert(itemBeingMoved)) {
         return false;
      } else {
         chestplate.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(handler -> {
            ItemStack remaining = itemBeingMoved.copy();

            for (int i = 0; i < handler.getSlots() && !remaining.isEmpty(); i++) {
               ItemStack leftover = handler.insertItem(i, remaining.copy(), false);
               int inserted = remaining.getCount() - leftover.getCount();
               remaining.shrink(inserted);
               if (inserted > 0) {
                  this.playInsertSound(player);
                  if (handler instanceof ChestplateBundleHandler cbh) {
                     cbh.saveToItem(chestplate);
                  }
               }
            }

            access.set(remaining.isEmpty() ? ItemStack.EMPTY : remaining);
         });
         return true;
      }
   }

   public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
      if (!isChestplateItem(stack)) {
         return Optional.empty();
      } else {
         List<ItemStack> contents = getContents(stack).limit(4L).toList();
         NonNullList<ItemStack> result = NonNullList.create();
         result.addAll(contents);
         int totalWeight = contents.stream().mapToInt(ItemStack::getCount).sum();
         return Optional.of(new BundleTooltip(result, totalWeight));
      }
   }

   public boolean isBarVisible(ItemStack stack) {
      return isChestplateItem(stack) ? getContents(stack).findAny().isPresent() : super.isBarVisible(stack);
   }

   public int getBarWidth(ItemStack stack) {
      if (isChestplateItem(stack)) {
         int total = getContents(stack).mapToInt(ItemStack::getCount).sum();
         int max = 400;
         return Math.min(13, 1 + (int)(12.0 * ((double)total / max)));
      } else {
         return super.getBarWidth(stack);
      }
   }

   public int getBarColor(ItemStack stack) {
      return isChestplateItem(stack) ? BAR_COLOR : super.getBarColor(stack);
   }

   private void playRemoveOneSound(Entity entity) {
      entity.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 0.8F + entity.level().getRandom().nextFloat() * 0.4F);
   }

   private void playInsertSound(Entity entity) {
      entity.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + entity.level().getRandom().nextFloat() * 0.4F);
   }

   public String getArmorType() {
      return this.armorType;
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      EquipmentSlot slot = this.getEquipmentSlot();
      ItemStack equipped = player.getItemBySlot(slot);
      if (equipped.isEmpty()) {
         player.setItemSlot(slot, stack.split(1));
         return InteractionResultHolder.success(player.getItemInHand(hand));
      } else {
         return super.use(level, player, hand);
      }
   }

   private void playDropContentsSound(Entity entity) {
      entity.playSound(SoundEvents.BUNDLE_DROP_CONTENTS, 0.8F, 0.8F + entity.level().getRandom().nextFloat() * 0.4F);
   }

   public void initializeClient(Consumer<IClientItemExtensions> consumer) {
      consumer.accept(new IClientItemExtensions() {
         private GeoArmorRenderer<?> renderer;

         @NotNull
         public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
            if (this.renderer == null) {
               this.renderer = new WarbornGenericArmorRenderer(WBArmorItem.this);
            }

            this.renderer.prepForRender(entity, stack, slot, original);
            return this.renderer;
         }
      });
   }

   public void registerControllers(ControllerRegistrar controllers) {
      controllers.add(new AnimationController[]{new AnimationController(this, "helmet_toggle", 0, state -> {
         ItemStack stack = (ItemStack)state.getData(DataTickets.ITEMSTACK);
         Entity rawEntity = (Entity)state.getData(DataTickets.ENTITY);
         if (!(rawEntity instanceof LivingEntity entity && !(entity instanceof ArmorStand))) {
            return PlayState.STOP;
         } else if (stack != null && stack.hasTag() && stack.is(ClientKeyEvents.HAS_TOGGLE_TAG)) {
            boolean open = stack.getOrCreateTag().getBoolean("helmet_top_open");
            String animationName = open ? "helmet_open" : "helmet_closed";
            state.setAnimation(RawAnimation.begin().then(animationName, LoopType.HOLD_ON_LAST_FRAME));
            return PlayState.CONTINUE;
         } else {
            return PlayState.STOP;
         }
      })});
   }

   public void setTopOpen(ItemStack stack, boolean open) {
      stack.getOrCreateTag().putBoolean("helmet_top_open", open);
   }

   public boolean isTopOpen(ItemStack stack) {
      return stack.getOrCreateTag().getBoolean("helmet_top_open");
   }

   public void curioTick(SlotContext slotContext, ItemStack stack) {
      if (this.getArmorType().contains("shoulderpads")) {
         LivingEntity livingEntity = slotContext.entity();
         int index = slotContext.index();
         AttributeInstance armorAttr = livingEntity.getAttributes().getInstance(Attributes.ARMOR);
         if (armorAttr != null) {
            UUID modifierId = UUID.nameUUIDFromBytes(("fracturepoint:shoulderpads_" + livingEntity.getUUID() + index).getBytes());
            if (armorAttr.getModifier(modifierId) == null) {
               int defense = this.getMaterial().getDefenseForType(this.getType());
               armorAttr.addTransientModifier(new AttributeModifier(modifierId, "fracturepoint:shoulderpads", defense, Operation.ADDITION));
            }
         }
      }
   }

   public void onUnequip(SlotContext slotContext, ItemStack stack, ItemStack newStack) {
      if (this.getArmorType().contains("shoulderpads")) {
         LivingEntity livingEntity = slotContext.entity();
         int index = slotContext.index();
         AttributeInstance armorAttr = livingEntity.getAttributes().getInstance(Attributes.ARMOR);
         if (armorAttr != null) {
            UUID modifierId = UUID.nameUUIDFromBytes(("fracturepoint:shoulderpads_" + livingEntity.getUUID() + index).getBytes());
            if (armorAttr.getModifier(modifierId) != null) {
               armorAttr.removeModifier(modifierId);
            }
         }
      }
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   @Nullable
   public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
      return (ICapabilityProvider)(isChestplateItem(stack) ? new ChestplateBundleCapabilityProvider(stack) : super.initCapabilities(stack, nbt));
   }
}
