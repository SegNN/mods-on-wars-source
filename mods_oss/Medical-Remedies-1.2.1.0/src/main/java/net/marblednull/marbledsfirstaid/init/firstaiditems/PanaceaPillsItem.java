package net.marblednull.marbledsfirstaid.init.firstaiditems;

import net.marblednull.marbledsfirstaid.MarbledsFirstAid;
import net.marblednull.marbledsfirstaid.init.ModItems;
import net.marblednull.marbledsfirstaid.util.EntityUtils;
import net.marblednull.marbledsfirstaid.util.TooltipUtils;
import net.marblednull.marbledsfirstaid.util.VariableUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

import static net.marblednull.marbledsfirstaid.event.ModSounds.*;

public class PanaceaPillsItem extends Item {

    public PanaceaPillsItem(Properties properties) {
        super(properties);
    }

    double useDistance = 5D;
    int healAmount = 10; //1 is equal to half a heart. 2 is equal to one full heart
    int itemCooldown = 100;
    int useDuration = 20;
    int regenDuration = 300;
    int regenAmp = 0;

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        playPillsUseSound(level, player);
        VariableUtils.setUsingFirstAidItem(player, true);
        String messageToDisplay = Component.translatable("item.marbledsfirstaid.usingon.desc1").getString();
        String targetToDisplay = Component.translatable("item.marbledsfirstaid.yourself.desc1").getString();
        if (player.isShiftKeyDown()) {
            Entity target = EntityUtils.getLookedAtEntity(player, useDistance);
            if (!(target == null)) {
                VariableUtils.setEntityTargetUUID(player, target.getStringUUID());
                targetToDisplay = target.getName().getString();
            }
        }
        player.displayClientMessage(Component.literal(messageToDisplay + targetToDisplay), true);
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public void releaseUsing(ItemStack itemstack, Level world, LivingEntity entity, int time) {
        if (entity instanceof Player player)
            stopPillsUseSound(player);
            stoppedUsingItem(world, (Player) entity);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof Player player) {
            boolean isUsingFirstAidItem = VariableUtils.isUsingFirstAidItem(player);
            String targetEntityUUID = VariableUtils.getEntityTargetUUID(player);
            Entity targetEntity = EntityUtils.getEntityByUUID(level, targetEntityUUID);
            Entity entityCurrentlyLookedAt = EntityUtils.getLookedAtEntity(player, useDistance);
            String entityCurrentlyLookedAtUUID = "";
            if (!(entityCurrentlyLookedAt == null)) {
                entityCurrentlyLookedAtUUID = entityCurrentlyLookedAt.getStringUUID();
            }
            if (isUsingFirstAidItem) {
                if (targetEntityUUID.isEmpty()) {
                    if (!level.isClientSide) {
                        player.heal(healAmount);
                        player.removeAllEffects();
                        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, regenDuration, regenAmp, false, false, false));
                        player.getCooldowns().addCooldown(this, itemCooldown);
                        player.awardStat(Stats.ITEM_USED.get(this));
                        if (!player.getAbilities().instabuild) {
                            stack.hurtAndBreak(2, player, (p_41300_) -> {
                                p_41300_.broadcastBreakEvent(EquipmentSlot.MAINHAND);
                                p_41300_.broadcastBreakEvent(EquipmentSlot.OFFHAND);
                            });
                        }
                        if (stack.isEmpty()) {
                            return new ItemStack(ModItems.PILL_BOTTLE.get());
                        }
                    }
                    if (entity instanceof ServerPlayer serverplayer) {
                        Advancement advancement = serverplayer.server.getAdvancements().getAdvancement(new ResourceLocation(MarbledsFirstAid.MODID,"marbleds_first_aid/tis_but_a_scratch"));
                        if (advancement != null) {
                            AdvancementProgress _ap = serverplayer.getAdvancements().getOrStartProgress(advancement);
                            if (!_ap.isDone()) {
                                for (String criteria : _ap.getRemainingCriteria())
                                    serverplayer.getAdvancements().award(advancement, criteria);
                            }
                        }
                    }
                } else if (targetEntityUUID.equals(entityCurrentlyLookedAtUUID)) {
                    if (targetEntity instanceof LivingEntity livingEntity) {
                        livingEntity.heal(healAmount);
                        livingEntity.removeAllEffects();
                        livingEntity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, regenDuration, regenAmp, false, false, false));
                        if (!level.isClientSide) {
                            player.getCooldowns().addCooldown(this, itemCooldown);
                            player.awardStat(Stats.ITEM_USED.get(this));
                            if (!player.getAbilities().instabuild) {
                                stack.hurtAndBreak(2, player, (p_41300_) -> {
                                    p_41300_.broadcastBreakEvent(EquipmentSlot.MAINHAND);
                                    p_41300_.broadcastBreakEvent(EquipmentSlot.OFFHAND);
                                });
                            }
                            if (stack.isEmpty()) {
                                return new ItemStack(ModItems.PILL_BOTTLE.get());
                            }
                        }
                        if (entity instanceof ServerPlayer serverplayer) {
                            Advancement advancement = serverplayer.server.getAdvancements().getAdvancement(new ResourceLocation(MarbledsFirstAid.MODID,"marbleds_first_aid/medic"));
                            if (advancement != null) {
                                AdvancementProgress _ap = serverplayer.getAdvancements().getOrStartProgress(advancement);
                                if (!_ap.isDone()) {
                                    for (String criteria : _ap.getRemainingCriteria())
                                        serverplayer.getAdvancements().award(advancement, criteria);
                                }
                            }
                        }
                    }
                }
                VariableUtils.setUsingFirstAidItem(player, false);
                VariableUtils.setEntityTargetUUID(player, "");
            }
        }
        return stack;
    }

    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    public int getUseDuration(ItemStack stack) {
        return useDuration;
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return false;
    }

    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return false;
    }

    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        {
            List<MobEffectInstance> listRegen = List.of(new MobEffectInstance(MobEffects.REGENERATION, regenDuration, regenAmp, false, false, false));

            tooltipComponents.add(CommonComponents.EMPTY);
            tooltipComponents.add(Component.translatable("item.marbledsfirstaid.whenused.desc1").withStyle(ChatFormatting.GRAY));
            tooltipComponents.add(CommonComponents.space().append(Component.translatable("item.marbledsfirstaid.panacea_pills.desc1").withStyle(ChatFormatting.BLUE)));
            TooltipUtils.addFirstAidTooltip(listRegen, tooltipComponents,1.0F);
            tooltipComponents.add(CommonComponents.space().append(Component.translatable("item.marbledsfirstaid.panacea_pills.desc2").withStyle(ChatFormatting.BLUE)));
        }
    }
}
