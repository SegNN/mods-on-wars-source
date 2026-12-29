package com.example.remotec4.item;

import com.example.remotec4.AllahMod;
import com.example.remotec4.SuicideVestManager;
import com.example.remotec4.client.renderer.NokiaItemRenderer;
import com.example.remotec4.entity.C4ChargeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class NokiaDetonatorItem extends Item implements GeoItem {
    private static final int DING_DURATION_TICKS = 60;
    private static final RawAnimation TAKE_UP = RawAnimation.begin().thenPlay("animation.nokia.take_up");
    private static final RawAnimation PRESS_BUTTON = RawAnimation.begin().thenPlay("animation.nokia.press_button");
    private static final String DRAWN_TAG = "NokiaDrawn";
    private static final ResourceLocation STATUS_FONT = new ResourceLocation("allah", "disarm");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public NokiaDetonatorItem(Properties properties) {
        super(properties);
        GeoItem.registerSyncedAnimatable(this);
    }

    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        if (Screen.hasShiftDown()) {
            tooltip.add(Component.translatable("tooltip.allah.nokia_usage_1").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.allah.nokia_usage_2").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.allah.nokia_usage_3").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.allah.nokia_usage_4").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.allah.hold_shift").withStyle(ChatFormatting.GRAY));
        }
    }

    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(
            new IClientItemExtensions() {
                private NokiaItemRenderer renderer;

                public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                    if (this.renderer == null) {
                        this.renderer = new NokiaItemRenderer();
                    }

                    return this.renderer;
                }

                public boolean applyForgeHandTransform(
                    PoseStack poseStack, LocalPlayer player, HumanoidArm arm, ItemStack itemInHand, float partialTick, float equipProcess, float swingProcess
                ) {
                    int side = arm == HumanoidArm.RIGHT ? 1 : -1;
                    poseStack.translate(side * 0.32F, -0.57F, -0.72F);
                    return true;
                }
            }
        );
    }

    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        } else {
            if (level instanceof ServerLevel serverLevel) {
                this.triggerAnim(player, GeoItem.getOrAssignId(stack, serverLevel), "controller", "press_button");
                boolean vestArmed = player instanceof ServerPlayer serverPlayer && SuicideVestManager.tryArm(serverPlayer, serverPlayer);
                int armed = this.armOwnedC4(serverLevel, player);
                if (armed <= 0 && !vestArmed) {
                    level.playSound(null, player, (SoundEvent)SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.6F, 0.8F);
                } else {
                    if (!vestArmed && player instanceof ServerPlayer serverPlayerx) {
                        playPrivateRingtone(serverPlayerx);
                    }

                    player.getCooldowns().addCooldown(this, 60);
                    stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(player.getUsedItemHand()));
                }
            }

            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }

    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity target) {
        if (!(!player.isShiftKeyDown() && target instanceof Player wearer) || wearer == player || !SuicideVestManager.isWearingVest(wearer)) {
            return false;
        } else if (player.level().isClientSide) {
            return true;
        } else if (player instanceof ServerPlayer controller && wearer instanceof ServerPlayer serverWearer) {
            long id = GeoItem.getOrAssignId(stack, (ServerLevel)player.level());
            this.triggerAnim(player, id, "controller", "press_button");
            boolean connected = SuicideVestManager.toggleNokiaConnection(controller, serverWearer);
            Component status = Component.translatable(connected ? "message.allah.nokia_connected" : "message.allah.nokia_disconnected")
                .withStyle(style -> style.withFont(STATUS_FONT));
            controller.displayClientMessage(status, true);
            return true;
        } else {
            return true;
        }
    }

    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(!player.isShiftKeyDown() && target instanceof Player wearer) || !SuicideVestManager.isWearingVest(wearer)) {
            return InteractionResult.PASS;
        } else if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        } else if (player.level().isClientSide) {
            return InteractionResult.SUCCESS;
        } else if (!(player instanceof ServerPlayer activator && wearer instanceof ServerPlayer serverWearer)) {
            return InteractionResult.PASS;
        } else if (!SuicideVestManager.isNokiaConnected(serverWearer, activator)) {
            Component status = Component.translatable("message.allah.nokia_not_connected").withStyle(style -> style.withFont(STATUS_FONT));
            activator.displayClientMessage(status, true);
            return InteractionResult.SUCCESS;
        } else {
            long id = GeoItem.getOrAssignId(stack, (ServerLevel)player.level());
            this.triggerAnim(player, id, "controller", "press_button");
            if (SuicideVestManager.tryArm(serverWearer, activator)) {
                player.getCooldowns().addCooldown(this, 60);
                stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            }

            return InteractionResult.SUCCESS;
        }
    }

    public static void playPrivateRingtone(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        player.connection
            .send(
                new ClientboundSoundPacket(
                    (Holder)AllahMod.NOKIA_DING_DING.getHolder().orElseThrow(),
                    SoundSource.PLAYERS,
                    player.getX(),
                    player.getY() + player.getBbHeight() * 0.5,
                    player.getZ(),
                    1.5F,
                    1.0F,
                    level.getRandom().nextLong()
                )
            );
    }

    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (entity instanceof Player && level instanceof ServerLevel serverLevel) {
            CompoundTag tag = stack.getTag();
            if (tag != null) {
                tag.remove("NokiaDrawn");
            }

            GeoItem.getOrAssignId(stack, serverLevel);
        }
    }

    private int armOwnedC4(ServerLevel level, Player player) {
        AABB area = player.getBoundingBox().inflate(96.0);
        List<C4ChargeEntity> charges = level.getEntitiesOfClass(C4ChargeEntity.class, area, c4x -> player.getUUID().equals(c4x.getPlacerUUID()));
        int armed = 0;

        for (C4ChargeEntity c4 : charges) {
            if (c4.armForDetonation(level.getGameTime() + 60L)) {
                armed++;
            }
        }

        return armed;
    }

    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(
            new AnimationController[]{
                new AnimationController(this, "controller", state -> PlayState.STOP)
                    .triggerableAnim("take_up", TAKE_UP)
                    .triggerableAnim("press_button", PRESS_BUTTON)
            }
        );
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
