package com.raiiiden.warborn.common.item;

import com.raiiiden.warborn.client.renderer.item.WarbornPlateRenderer;
import com.raiiiden.warborn.client.sound.WarbornClientSounds;
import com.raiiiden.warborn.common.init.ModItemRegistry;
import com.raiiiden.warborn.common.init.ModSoundEvents;
import com.raiiiden.warborn.common.object.capability.PlateHolderProvider;
import com.raiiiden.warborn.common.object.plate.MaterialType;
import com.raiiiden.warborn.common.object.plate.Plate;
import com.raiiiden.warborn.common.object.plate.ProtectionTier;
import com.raiiiden.warborn.common.util.PlateTooltip;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class ArmorPlateItem extends Item implements GeoItem {
   public static final RawAnimation INSERT_ANIMATION = RawAnimation.begin().thenPlay("animation.use");
   public static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("animation.idle");
   public static final RawAnimation REMOVE_ANIMATION = RawAnimation.begin().thenPlay("animation.remove");
   public static final RawAnimation SWAP_ANIMATION = RawAnimation.begin().thenPlay("animation.swap");
   public static final TagKey<Item> PLATE_COMPATIBLE = ItemTags.create(new ResourceLocation("fracturepoint", "plate_compatible"));
   private static final Logger LOGGER = LogManager.getLogger("fracturepoint/ArmorPlateItem");
   public static final String CONTROLLER = "controller";
   public static final String PENDING_INSERT_TAG = "warborn_pending_insert";
   public static final String PENDING_REMOVE_TAG = "warborn_pending_remove";
   private static final String MSG_PREFIX = "message.fracturepoint.plate.";
   private static final String KEY_MSG_MISSING_CHEST = "message.fracturepoint.plate.missing_chestplate";
   private static final String KEY_MSG_INCOMPATIBLE_CHEST = "message.fracturepoint.plate.incompatible_chestplate";
   private static final String KEY_MSG_PLATE_BROKEN = "message.fracturepoint.plate.is_broken";
   private static final String KEY_MSG_FRONT_INSTALLED = "message.fracturepoint.plate.front_installed";
   private static final String KEY_MSG_BACK_INSTALLED = "message.fracturepoint.plate.back_installed";
   private static final String KEY_MSG_SLOTS_FULL = "message.fracturepoint.plate.slots_full";
   private static final Map<UUID, ArmorPlateItem.ArmorPlateSound> activeSounds = new HashMap<>();
   private final ProtectionTier tier;
   private final MaterialType material;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

   public ArmorPlateItem(ProtectionTier tier, MaterialType material, Properties props) {
      super(props.durability(material.getBaseDurability()));
      this.tier = tier;
      this.material = material;
      SingletonGeoAnimatable.registerSyncedAnimatable(this);
   }

   public static boolean isPlateCompatible(ItemStack chest) {
      return !chest.isEmpty() && chest.is(PLATE_COMPATIBLE);
   }

   public static ItemStack createPlateWithHitsRemaining(ProtectionTier t, MaterialType m, int currentDur) {
      ItemStack stack = new ItemStack(ModItemRegistry.getPlateItem(t, m));
      int damage = Math.max(0, m.getBaseDurability() - currentDur);
      stack.setDamageValue(damage);
      return stack;
   }

   public int getMaxStackSize(@NotNull ItemStack stack) {
      return 2;
   }

   @NotNull
   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
      ItemStack held = player.getItemInHand(hand);
      CompoundTag tag = held.getOrCreateTag();
      if (tag.getBoolean("warborn_pending_insert")) {
         return InteractionResultHolder.pass(held);
      } else if (tag.getBoolean("warborn_pending_remove")) {
         player.displayClientMessage(Component.literal("Please wait for removal to complete").withStyle(ChatFormatting.YELLOW), true);
         return InteractionResultHolder.fail(held);
      } else if (!level.isClientSide && hasAnyPendingOperations(player)) {
         player.displayClientMessage(Component.literal("Please wait for current operation to complete").withStyle(ChatFormatting.YELLOW), true);
         return InteractionResultHolder.fail(held);
      } else if (chest.isEmpty()) {
         player.displayClientMessage(Component.translatable("message.fracturepoint.plate.missing_chestplate").withStyle(ChatFormatting.RED), true);
         return InteractionResultHolder.fail(held);
      } else if (!isPlateCompatible(chest)) {
         player.displayClientMessage(Component.translatable("message.fracturepoint.plate.incompatible_chestplate").withStyle(ChatFormatting.RED), true);
         return InteractionResultHolder.fail(held);
      } else {
         AtomicBoolean canInsert = new AtomicBoolean(false);
         chest.getCapability(PlateHolderProvider.CAP).ifPresent(cap -> {
            if (!cap.hasFrontPlate() || !cap.hasBackPlate()) {
               canInsert.set(true);
            }
         });
         if (!canInsert.get()) {
            player.displayClientMessage(Component.translatable("message.fracturepoint.plate.slots_full").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(held);
         } else {
            int maxDur = this.material.getBaseDurability();
            int currentDur = maxDur > 0 ? maxDur - held.getDamageValue() : 0;
            if (currentDur <= 0) {
               player.displayClientMessage(Component.translatable("message.fracturepoint.plate.is_broken").withStyle(ChatFormatting.RED), true);
               return InteractionResultHolder.fail(held);
            } else {
               if (level instanceof ServerLevel serverLevel) {
                  player.getPersistentData().putBoolean("warborn_processing_insert", true);
                  tag.putBoolean("warborn_pending_insert", true);
                  tag.putInt("warborn_insert_delay", 66);
                  tag.putFloat("InsertDurability", currentDur);
                  tag.putString("InsertTier", this.tier.name());
                  tag.putString("InsertMaterial", this.material.getInternalName());
                  this.triggerAnim(player, GeoItem.getOrAssignId(held, serverLevel), "controller", "use");
               }

               if (level.isClientSide) {
                  WarbornClientSounds.playArmorInsertSound(player, this);
               }

               return level.isClientSide ? InteractionResultHolder.pass(held) : InteractionResultHolder.consume(held);
            }
         }
      }
   }

   public void startRemoveAnimation(Player player, ItemStack held, boolean removeFront, ServerLevel serverLevel) {
      CompoundTag tag = held.getOrCreateTag();
      tag.putBoolean("warborn_pending_remove", true);
      tag.putInt("warborn_remove_delay", 55);
      tag.putBoolean("warborn_remove_front", removeFront);
      this.triggerAnim(player, GeoItem.getOrAssignId(held, serverLevel), "controller", "remove");
      if (player.level().isClientSide) {
         WarbornClientSounds.playArmorRemoveSound(player, this);
      }
   }

   public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
      if (entity instanceof Player player) {
         if (!level.isClientSide) {
            CompoundTag tag = stack.getTag();
            if (tag != null) {
               if (tag.getBoolean("warborn_pending_insert")) {
                  if (!selected) {
                     this.cancelPendingInsert(tag);
                     player.getPersistentData().remove("warborn_processing_insert");
                  } else {
                     int delay = tag.getInt("warborn_insert_delay") - 1;
                     tag.putInt("warborn_insert_delay", delay);
                     if (delay <= 0) {
                        tag.remove("warborn_pending_insert");
                        tag.remove("warborn_insert_delay");

                        float durability;
                        ProtectionTier tier;
                        MaterialType material;
                        try {
                           tier = ProtectionTier.valueOf(tag.getString("InsertTier"));
                           material = MaterialType.valueOf(tag.getString("InsertMaterial"));
                           durability = tag.getFloat("InsertDurability");
                        } catch (Exception var14) {
                           LOGGER.warn("Failed to parse plate insert data: {}", tag);
                           this.cancelPendingInsert(tag);
                           player.getPersistentData().remove("warborn_processing_insert");
                           return;
                        }

                        tag.remove("InsertTier");
                        tag.remove("InsertMaterial");
                        tag.remove("InsertDurability");
                        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
                        if (!chest.isEmpty() && isPlateCompatible(chest)) {
                           Plate plate = new Plate(tier, material);
                           plate.setCurrentDurability(durability);
                           chest.getCapability(PlateHolderProvider.CAP).ifPresent(cap -> {
                              boolean inserted = false;
                              if (!cap.hasFrontPlate()) {
                                 cap.insertFrontPlate(plate);
                                 player.displayClientMessage(Component.translatable("message.fracturepoint.plate.front_installed").withStyle(ChatFormatting.GREEN), true);
                                 inserted = true;
                              } else if (!cap.hasBackPlate()) {
                                 cap.insertBackPlate(plate);
                                 player.displayClientMessage(Component.translatable("message.fracturepoint.plate.back_installed").withStyle(ChatFormatting.GREEN), true);
                                 inserted = true;
                              }

                              if (inserted && !player.isCreative()) {
                                 stack.shrink(1);
                              }
                           });
                           player.getPersistentData().remove("warborn_processing_insert");
                        } else {
                           player.getPersistentData().remove("warborn_processing_insert");
                        }
                     }
                  }
               } else if (tag.getBoolean("warborn_pending_remove")) {
                  int delay = tag.getInt("warborn_remove_delay") - 1;
                  tag.putInt("warborn_remove_delay", delay);
                  if (delay <= 0) {
                     tag.remove("warborn_pending_remove");
                     tag.remove("warborn_remove_delay");
                     boolean removeFront = tag.getBoolean("warborn_remove_front");
                     tag.remove("warborn_remove_front");
                     ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
                     if (!chest.isEmpty() && isPlateCompatible(chest)) {
                        chest.getCapability(PlateHolderProvider.CAP)
                           .ifPresent(
                              cap -> {
                                 if (removeFront && cap.hasFrontPlate()) {
                                    Plate platex = cap.getFrontPlate();
                                    if (platex != null) {
                                       ItemStack plateStack = createPlateWithHitsRemaining(
                                          platex.getTier(), platex.getMaterial(), (int)platex.getCurrentDurability()
                                       );
                                       player.addItem(plateStack);
                                       cap.removeFrontPlate();
                                       player.displayClientMessage(Component.literal("Front plate removed").withStyle(ChatFormatting.GREEN), true);
                                    }
                                 } else if (!removeFront && cap.hasBackPlate()) {
                                    Plate platexx = cap.getBackPlate();
                                    if (platexx != null) {
                                       ItemStack plateStack = createPlateWithHitsRemaining(
                                          platexx.getTier(), platexx.getMaterial(), (int)platexx.getCurrentDurability()
                                       );
                                       player.addItem(plateStack);
                                       cap.removeBackPlate();
                                       player.displayClientMessage(Component.literal("Back plate removed").withStyle(ChatFormatting.GREEN), true);
                                    }
                                 }
                              }
                           );
                        player.getPersistentData().remove("warborn_processing_removal");
                     } else {
                        player.getPersistentData().remove("warborn_processing_removal");
                     }
                  }
               } else {
                  if (tag.contains("inserting")) {
                     tag.remove("inserting");
                  }

                  if (tag.contains("GeckoLibID")) {
                     tag.remove("GeckoLibID");
                  }

                  this.cancelPendingInsert(tag);
               }
            }
         }
      }
   }

   private void cancelPendingInsert(CompoundTag tag) {
      tag.remove("warborn_pending_insert");
      tag.remove("warborn_insert_delay");
      tag.remove("InsertDurability");
      tag.remove("InsertTier");
      tag.remove("InsertMaterial");
   }

   public void initializeClient(Consumer<IClientItemExtensions> cons) {
      cons.accept(new IClientItemExtensions() {
         private WarbornPlateRenderer renderer;

         public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (this.renderer == null) {
               this.renderer = new WarbornPlateRenderer();
            }

            return this.renderer;
         }
      });
   }

   public void registerControllers(ControllerRegistrar reg) {
      reg.add(new AnimationController[]{new AnimationController(this, "controller", 0, state -> {
         ItemDisplayContext context = (ItemDisplayContext)state.getData(DataTickets.ITEM_RENDER_PERSPECTIVE);
         if (context == ItemDisplayContext.GUI || context == ItemDisplayContext.GROUND || context == ItemDisplayContext.FIXED) {
            return PlayState.STOP;
         } else if (!state.isCurrentAnimation(INSERT_ANIMATION) && !state.isCurrentAnimation(REMOVE_ANIMATION) && !state.isCurrentAnimation(SWAP_ANIMATION)) {
            state.setAnimation(IDLE_ANIMATION);
            return PlayState.CONTINUE;
         } else {
            return PlayState.CONTINUE;
         }
      }).triggerableAnim("use", INSERT_ANIMATION).triggerableAnim("remove", REMOVE_ANIMATION).triggerableAnim("swap", SWAP_ANIMATION)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public boolean isPerspectiveAware() {
      return true;
   }

   public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
      CompoundTag tag = oldStack.getTag();
      if (tag != null && tag.getBoolean("warborn_pending_insert")) {
         this.cancelPendingInsert(tag);
      }

      return slotChanged || oldStack.getItem() != newStack.getItem();
   }

   public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
      PlateTooltip.addPlate(tip, this.tier, this.material, stack);
      super.appendHoverText(stack, level, tip, flag);
   }

   public ProtectionTier getTier() {
      return this.tier;
   }

   public MaterialType getMaterial() {
      return this.material;
   }

   public static boolean hasAnyPendingOperations(Player player) {
      if (!player.getPersistentData().getBoolean("warborn_processing_removal") && !player.getPersistentData().getBoolean("warborn_processing_insert")) {
         for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof ArmorPlateItem && stack.hasTag()) {
               CompoundTag tag = stack.getTag();
               if (tag.getBoolean("warborn_pending_insert") || tag.getBoolean("warborn_pending_remove")) {
                  return true;
               }
            }
         }

         ItemStack offhand = player.getOffhandItem();
         if (offhand.getItem() instanceof ArmorPlateItem && offhand.hasTag()) {
            CompoundTag tag = offhand.getTag();
            if (tag.getBoolean("warborn_pending_insert") || tag.getBoolean("warborn_pending_remove")) {
               return true;
            }
         }

         return false;
      } else {
         return true;
      }
   }

   @OnlyIn(Dist.CLIENT)
   private static class ArmorPlateSound extends AbstractTickableSoundInstance {
      private final Player player;
      private final Item trackedItem;

      public ArmorPlateSound(Player player, Item trackedItem) {
         super((SoundEvent)ModSoundEvents.WARBORN_PLATE_INSERT.get(), SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
         this.player = player;
         this.trackedItem = trackedItem;
         this.looping = false;
         this.volume = 1.0F;
         this.pitch = 1.0F;
         this.x = player.getX();
         this.y = player.getY();
         this.z = player.getZ();
      }

      public void tick() {
         if (this.player.isAlive() && this.isHoldingPlate(this.player)) {
            this.x = this.player.getX();
            this.y = this.player.getY();
            this.z = this.player.getZ();
         } else {
            this.stop();
            ArmorPlateItem.activeSounds.remove(this.player.getUUID());
         }
      }

      private boolean isHoldingPlate(Player player) {
         return player.getMainHandItem().is(this.trackedItem) || player.getOffhandItem().is(this.trackedItem);
      }

      public boolean canStartSilent() {
         return false;
      }
   }
}
