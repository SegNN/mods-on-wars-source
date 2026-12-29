package com.irondrone.mixin;

import com.irondrone.entity.Su24mEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin({ServerGamePacketListenerImpl.class})
public abstract class VehicleMoveMixin {
    @Shadow
    public ServerPlayer player;

    @ModifyConstant(
        method = {"handleMoveVehicle"},
        constant = {@Constant(
            doubleValue = 100.0
        )},
        require = 0
    )
    private double irondrone$fastJets(double most) {
        return this.player.getRootVehicle() instanceof Su24mEntity ? 14400.0 : most;
    }
}
