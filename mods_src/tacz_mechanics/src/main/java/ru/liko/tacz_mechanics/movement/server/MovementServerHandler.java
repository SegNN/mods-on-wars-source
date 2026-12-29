package ru.liko.tacz_mechanics.movement.server;

import com.mojang.logging.LogUtils;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.EntityEvent.Size;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.slf4j.Logger;
import ru.liko.tacz_mechanics.Config;
import ru.liko.tacz_mechanics.mixin.movement.EntityDimensionsAccessor;
import ru.liko.tacz_mechanics.movement.MovementStateManager;
import ru.liko.tacz_mechanics.movement.PlayerState;

@EventBusSubscriber(
    modid = "tacz_mechanics"
)
public class MovementServerHandler {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static boolean loggedOnce = false;

    @SubscribeEvent
    public static void onPlayerLogout(PlayerLoggedOutEvent event) {
        MovementStateManager.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent event) {
        if (event.phase == Phase.END) {
            if (Config.Movement.enabled) {
                Player player = event.player;
                if (!player.level().isClientSide()) {
                    PlayerState state = MovementStateManager.get(player.getUUID());
                    if (state != null) {
                        state.updateOffset();
                        updatePlayerDimensions(player, state);
                    }
                }
            }
        }
    }

    private static void updatePlayerDimensions(Player player, PlayerState state) {
        EntityDimensions newDims = state.getCustomDimensions();
        if (newDims == null) {
            loggedOnce = false;
        } else {
            if (!loggedOnce) {
                LOGGER.debug("[TaCZ] Applying custom dimensions for player {}", player.getName().getString());
                loggedOnce = true;
            }

            float newEyeHeight = state.getCustomEyeHeight();
            ((EntityDimensionsAccessor)player).tacz$setDimensions(newDims);
            ((EntityDimensionsAccessor)player).tacz$setEyeHeight(newEyeHeight);
            player.setPos(player.getX(), player.getY(), player.getZ());
        }
    }

    @SubscribeEvent
    public static void onEntitySize(Size event) {
        if (Config.Movement.enabled) {
            if (event.getEntity() instanceof Player player) {
                PlayerState state = MovementStateManager.get(player.getUUID());
                if (state != null) {
                    EntityDimensions dims = state.getCustomDimensions();
                    if (dims != null) {
                        event.setNewSize(dims);
                    }
                }
            }
        }
    }
}
