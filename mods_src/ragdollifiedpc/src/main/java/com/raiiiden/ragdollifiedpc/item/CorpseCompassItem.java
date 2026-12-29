package com.raiiiden.ragdollifiedpc.item;

import com.raiiiden.ragdollifiedpc.client.screen.CorpseCompassScreen;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public class CorpseCompassItem extends Item {
    public static final String TAG_CORPSE_ID = "CorpseId";
    public static final String TAG_OWNER_ID = "OwnerId";
    public static final String TAG_RAGDOLL_ENTITY_ID = "RagdollEntityId";
    public static final String TAG_X = "CorpseX";
    public static final String TAG_Y = "CorpseY";
    public static final String TAG_Z = "CorpseZ";
    public static final String TAG_DIM = "CorpseDim";
    public static final String TAG_OWNER_NAME = "OwnerName";
    public static final String TAG_HELMET = "Helmet";
    public static final String TAG_CHEST = "Chest";
    public static final String TAG_LEGS = "Legs";
    public static final String TAG_BOOTS = "Boots";

    public CorpseCompassItem(Properties properties) {
        super(properties);
    }

    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> CorpseCompassScreen.open(stack));
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (hasTarget(stack)) {
            Vec3 p = getTargetPos(stack);
            String owner = getOwnerName(stack);
            if (!owner.isEmpty()) {
                tooltip.add(Component.translatable("item.ragdollifiedpc.corpse_compass.owner", new Object[]{owner}).withStyle(ChatFormatting.GRAY));
            }

            tooltip.add(
                Component.translatable(
                        "item.ragdollifiedpc.corpse_compass.pos",
                        new Object[]{(int)Math.floor(p.x), (int)Math.floor(p.y), (int)Math.floor(p.z)}
                    )
                    .withStyle(ChatFormatting.DARK_GRAY)
            );
        }

        super.appendHoverText(stack, level, tooltip, flag);
    }

    public static ItemStack create(
        @Nullable UUID corpseId,
        Vec3 pos,
        @Nullable ResourceKey<Level> dim,
        String ownerName,
        ItemStack helmet,
        ItemStack chest,
        ItemStack legs,
        ItemStack boots
    ) {
        return create(corpseId, null, -1, pos, dim, ownerName, helmet, chest, legs, boots);
    }

    public static ItemStack create(
        @Nullable UUID corpseId,
        @Nullable UUID ownerId,
        int ragdollEntityId,
        Vec3 pos,
        @Nullable ResourceKey<Level> dim,
        String ownerName,
        ItemStack helmet,
        ItemStack chest,
        ItemStack legs,
        ItemStack boots
    ) {
        ItemStack stack = new ItemStack((ItemLike)ModItems.CORPSE_COMPASS.get());
        CompoundTag tag = stack.getOrCreateTag();
        if (corpseId != null) {
            tag.putUUID("CorpseId", corpseId);
        }

        if (ownerId != null) {
            tag.putUUID("OwnerId", ownerId);
        }

        if (ragdollEntityId >= 0) {
            tag.putInt("RagdollEntityId", ragdollEntityId);
        }

        tag.putDouble("CorpseX", pos.x);
        tag.putDouble("CorpseY", pos.y);
        tag.putDouble("CorpseZ", pos.z);
        if (dim != null) {
            tag.putString("CorpseDim", dim.location().toString());
        }

        if (ownerName != null) {
            tag.putString("OwnerName", ownerName);
        }

        putArmor(tag, "Helmet", helmet);
        putArmor(tag, "Chest", chest);
        putArmor(tag, "Legs", legs);
        putArmor(tag, "Boots", boots);
        return stack;
    }

    private static void putArmor(CompoundTag tag, String key, ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            tag.put(key, stack.save(new CompoundTag()));
        }
    }

    public static ItemStack getArmor(ItemStack stack, String key) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(key) ? ItemStack.of(tag.getCompound(key)) : ItemStack.EMPTY;
    }

    public static boolean hasTarget(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains("CorpseX") && tag.contains("CorpseY") && tag.contains("CorpseZ");
    }

    @Nullable
    public static UUID getCorpseId(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.hasUUID("CorpseId") ? tag.getUUID("CorpseId") : null;
    }

    @Nullable
    public static UUID getOwnerId(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.hasUUID("OwnerId") ? tag.getUUID("OwnerId") : null;
    }

    public static int getRagdollEntityId(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains("RagdollEntityId") ? tag.getInt("RagdollEntityId") : -1;
    }

    public static Vec3 getTargetPos(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        return new Vec3(tag.getDouble("CorpseX"), tag.getDouble("CorpseY"), tag.getDouble("CorpseZ"));
    }

    public static String getOwnerName(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null ? tag.getString("OwnerName") : "";
    }

    @Nullable
    public static ResourceKey<Level> getTargetDimension(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains("CorpseDim")) {
            ResourceLocation loc = ResourceLocation.tryParse(tag.getString("CorpseDim"));
            return loc == null ? null : ResourceKey.create(Registries.DIMENSION, loc);
        } else {
            return null;
        }
    }
}
