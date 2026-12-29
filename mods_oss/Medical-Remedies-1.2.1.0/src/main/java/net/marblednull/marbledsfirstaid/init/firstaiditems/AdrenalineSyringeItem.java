package net.marblednull.marbledsfirstaid.init.firstaiditems;

import net.marblednull.marbledsfirstaid.util.EntityUtils;
import net.marblednull.marbledsfirstaid.util.TooltipUtils;
import net.marblednull.marbledsfirstaid.util.VariableUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

import static net.marblednull.marbledsfirstaid.event.ModSounds.*;

public class AdrenalineSyringeItem extends Item {

    public AdrenalineSyringeItem(Properties properties) {
        super(properties);
    }

    double useDistance = 5D;
    int itemCooldown = 150;
    int useDuration = 20;
    int speedDuration = 1200;
    int resistDuration = 1200;
    int nvDuration = 1200;
    int speedAmp = 0;
    int resistAmp = 0;
    int nvAmp = 0;

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        playSyringeUseSound(level, player);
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
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof Player player) {
            boolean isUsingFirstAidItem = VariableUtils.isUsingFirstAidItem(player);
            String targetEntityUUID = VariableUtils.getEntityTargetUUID(player);
            Entity targetEntity = EntityUtils.getEntityByUUID(level, targetEntityUUID);
            Entity entityCurrentlyLookedAt = EntityUtils.getLookedAtEntity(player, 10D);
            String entityCurrentlyLookedAtUUID = "";
            if (!(entityCurrentlyLookedAt == null)) {
                entityCurrentlyLookedAtUUID = entityCurrentlyLookedAt.getStringUUID();
            }
            if (isUsingFirstAidItem) {
                if (targetEntityUUID.isEmpty()) {
                    if (!level.isClientSide) {
                        player.getCooldowns().addCooldown(this, itemCooldown);
                        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, speedDuration, speedAmp, false, false, false));
                        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, resistDuration, resistAmp, false, false, false));
                        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, nvDuration, nvAmp, false, false, false));
                        player.awardStat(Stats.ITEM_USED.get(this));
                        if (!player.getAbilities().instabuild) {
                            stack.shrink(1);
                        }
                    }
                } else if (targetEntityUUID.equals(entityCurrentlyLookedAtUUID)) {
                    if (targetEntity instanceof LivingEntity livingEntity) {
                        livingEntity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, speedDuration, speedAmp, false, false, false));
                        livingEntity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, resistDuration, resistAmp, false, false, false));
                        livingEntity.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, nvDuration, nvAmp, false, false, false));
                        if (!level.isClientSide) {
                            player.getCooldowns().addCooldown(this, itemCooldown);
                            player.awardStat(Stats.ITEM_USED.get(this));
                            if (!player.getAbilities().instabuild) {
                                stack.shrink(1);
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

    @Override
    public void releaseUsing(ItemStack itemstack, Level world, LivingEntity entity, int time) {
        if (entity instanceof Player player)
            stopSyringeUseSound(player);
            stoppedUsingItem(world, (Player) entity);
    }

    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    public int getUseDuration(ItemStack stack) {
        return useDuration;
    }

    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        {
            List<MobEffectInstance> listSpeed = List.of(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, speedDuration, speedAmp, false, false, false));
            List<MobEffectInstance> listResist = List.of(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, resistDuration, resistAmp, false, false, false));
            List<MobEffectInstance> listNv = List.of(new MobEffectInstance(MobEffects.NIGHT_VISION, nvDuration, nvAmp, false, false, false));

            tooltipComponents.add(Component.empty());
            tooltipComponents.add(Component.translatable("item.marbledsfirstaid.whenused.desc1").withStyle(ChatFormatting.GRAY));
            TooltipUtils.addFirstAidTooltip(listSpeed, tooltipComponents, 1.0F);
            TooltipUtils.addFirstAidTooltip(listResist, tooltipComponents, 1.0F);
            TooltipUtils.addFirstAidTooltip(listNv, tooltipComponents, 1.0F);
        }
    }
}
