package ru.front.field.mixin;
import ivf.forge.vehicle.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.Map;
import ru.front.field.TrackPriority;

/** Распределение качества до шага физики. guardChain остаётся в движке целиком. */
@Mixin(value=VehicleWorld.class,remap=false)
abstract class TrackSelectionMixin {
    @Shadow @Final private Level level;
    @Shadow @Final private Map<Entity,VehicleWorld.Auxiliary> auxiliaries;
    @Shadow private double physicsAverage;
    @Shadow private int floorTicks;
    @Inject(method="applyTracks",at=@At("HEAD"),cancellable=true,require=1)
    private void field$pick(CallbackInfo ci){
        if(level instanceof ServerLevel l&&TrackPriority.tick(l,auxiliaries,physicsAverage,floorTicks))ci.cancel();
    }
}