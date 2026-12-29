package net.marblednull.marbledsfirstaid.init.firstaiditems;

import net.marblednull.marbledsfirstaid.init.ModItems;
import net.marblednull.marbledsfirstaid.util.EntityUtils;
import net.marblednull.marbledsfirstaid.util.VariableUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

import static net.marblednull.marbledsfirstaid.event.ModSounds.*;

public class EyeDropsItem extends Item {

    public EyeDropsItem(Properties properties) {
        super(properties);
    }

    double useDistance = 5D;
    int itemCooldown = 40;
    int useDuration = 20;

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        playEyeDropsUseSound(level, player);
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
            stopEyeDropsUseSound(player);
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
                        player.removeEffect(MobEffects.BLINDNESS);
                        player.removeEffect(MobEffects.DARKNESS);
                        player.getCooldowns().addCooldown(this, itemCooldown);
                        player.awardStat(Stats.ITEM_USED.get(this));
                        if (stack.isEmpty()) {
                            return new ItemStack(ModItems.MEDICINE_BOTTLE.get());
                        } else {
                            if (entity instanceof Player && !((Player)entity).getAbilities().instabuild) {
                                stack.shrink(1);
                                ItemStack $$4 = new ItemStack(ModItems.MEDICINE_BOTTLE.get());
                                Player $$5 = (Player)entity;
                                if (!$$5.getInventory().add($$4)) {
                                    $$5.drop($$4, false);
                                }
                            }
                            return stack;
                        }
                    }
                } else if (targetEntityUUID.equals(entityCurrentlyLookedAtUUID)) {
                    if (targetEntity instanceof LivingEntity livingEntity) {
                        livingEntity.removeEffect(MobEffects.BLINDNESS);
                        livingEntity.removeEffect(MobEffects.DARKNESS);
                        if (!level.isClientSide) {
                            player.getCooldowns().addCooldown(this, itemCooldown);
                            player.awardStat(Stats.ITEM_USED.get(this));
                            if (stack.isEmpty()) {
                                return new ItemStack(ModItems.MEDICINE_BOTTLE.get());
                            } else {
                                if (entity instanceof Player && !((Player)entity).getAbilities().instabuild) {
                                    stack.shrink(1);
                                    ItemStack $$4 = new ItemStack(ModItems.MEDICINE_BOTTLE.get());
                                    Player $$5 = (Player)entity;
                                    if (!$$5.getInventory().add($$4)) {
                                        $$5.drop($$4, false);
                                    }
                                }
                                return stack;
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

    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        {
            tooltipComponents.add(CommonComponents.EMPTY);
            tooltipComponents.add(Component.translatable("item.marbledsfirstaid.whenused.desc1").withStyle(ChatFormatting.GRAY));
            tooltipComponents.add(CommonComponents.space().append(Component.translatable("item.marbledsfirstaid.eye_drops.desc1")).withStyle(ChatFormatting.BLUE));
            tooltipComponents.add(CommonComponents.space().append(Component.translatable("item.marbledsfirstaid.eye_drops.desc2")).withStyle(ChatFormatting.BLUE));
        }
    }
}
