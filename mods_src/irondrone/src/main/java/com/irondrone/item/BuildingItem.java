package com.irondrone.item;

import com.irondrone.entity.Building;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class BuildingItem<T extends Entity & Building> extends Item {
    private static final Map<UUID, Integer> TURNS = new ConcurrentHashMap<>();
    private final Supplier<EntityType<T>> type;
    private final double doorway;
    private final String name;

    public BuildingItem(Properties properties, Supplier<EntityType<T>> type, double doorway, String name) {
        super(properties);
        this.type = type;
        this.doorway = doorway;
        this.name = name;
    }

    public static int turn(Player player) {
        return TURNS.getOrDefault(player.getUUID(), 0);
    }

    public static void setTurn(Player player, int turn) {
        TURNS.put(player.getUUID(), Math.floorMod(turn, 360));
    }

    @Nullable
    public T create(Level level) {
        return (T)this.type.get().create(level);
    }

    public void place(Entity e, BlockPos pos, float look, int turn) {
        float facing = Math.round(look / 90.0F) * 90.0F;
        Vec3 ahead = Vec3.directionFromRotation(0.0F, facing).scale(this.doorway);
        e.moveTo(pos.getX() + 0.5 + ahead.x, pos.getY(), pos.getZ() + 0.5 + ahead.z, Mth.wrapDegrees(facing + turn), 0.0F);
    }

    public Component refusalMessage(String refusal) {
        return Component.translatable("message.irondrone." + this.name + "." + refusal);
    }

    public InteractionResult useOn(UseOnContext context) {
        if (context.getLevel() instanceof ServerLevel level) {
            BlockPos var7 = context.getClickedPos().relative(context.getClickedFace());
            Player player = context.getPlayer();
            T building = this.create(level);
            if (building == null) {
                return InteractionResult.FAIL;
            } else {
                this.place(building, var7, player != null ? player.getYRot() : 0.0F, player != null ? turn(player) : 0);
                if (player != null) {
                    building.setOwner(player.getUUID());
                }

                String refusal = building.refusal();
                if (refusal != null) {
                    if (player != null) {
                        player.displayClientMessage(this.refusalMessage(refusal).copy().withStyle(ChatFormatting.RED), true);
                    }

                    return InteractionResult.FAIL;
                } else {
                    level.addFreshEntity(building);
                    level.gameEvent(player, GameEvent.ENTITY_PLACE, var7);
                    context.getItemInHand().consume(1, player);
                    return InteractionResult.CONSUME;
                }
            }
        } else {
            return InteractionResult.SUCCESS;
        }
    }

    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Tooltips.add(tooltip, "tooltip.irondrone." + this.name);
        Tooltips.add(tooltip, "tooltip.irondrone.building");
    }
}
