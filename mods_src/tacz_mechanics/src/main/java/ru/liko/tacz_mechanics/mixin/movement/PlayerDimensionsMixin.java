package ru.liko.tacz_mechanics.mixin.movement;

import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.liko.tacz_mechanics.Config;
import ru.liko.tacz_mechanics.movement.MovementStateManager;
import ru.liko.tacz_mechanics.movement.PlayerState;

@Mixin({Player.class})
public abstract class PlayerDimensionsMixin {
    private static final Logger LOGGER = LoggerFactory.getLogger("PlayerDimensionsMixin");

    @Inject(
        method = {"getDimensions"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private void modifyDimensions(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        if (Config.Movement.enabled) {
            Player player = (Player)(Object)this;
            PlayerState state = MovementStateManager.get(player.getUUID());
            if (state != null) {
                EntityDimensions original = (EntityDimensions)cir.getReturnValue();
                if (state.isCrawling()) {
                    if (Config.debug) {
                        LOGGER.debug(
                            "[DimensionsMixin] CRAWLING: setting height={} (was h={}, e={})",
                            new Object[]{Config.Movement.crawlHeight, original.height, player.getEyeHeight(pose)}
                        );
                    }

                    cir.setReturnValue(EntityDimensions.scalable(original.width, Config.Movement.crawlHeight));
                } else if (state.isSitting()) {
                    if (Config.debug) {
                        LOGGER.debug(
                            "[DimensionsMixin] SITTING: setting height={} (was h={}, e={})",
                            new Object[]{Config.Movement.sitHeight, original.height, player.getEyeHeight(pose)}
                        );
                    }

                    cir.setReturnValue(EntityDimensions.scalable(original.width, Config.Movement.sitHeight));
                }
            }
        }
    }
}
