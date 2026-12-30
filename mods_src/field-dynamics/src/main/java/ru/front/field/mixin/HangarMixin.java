package ru.front.field.mixin;
import com.flpv.hangar.FLPVHangarVehicles;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import ru.front.field.Fleet;

@Mixin(value=FLPVHangarVehicles.class,remap=false)
abstract class HangarMixin {
    // MTS compresses hangar saves to a health fraction. Do not lose the missing
    // wheel, the towing requirement or payment by storing an unrepaired chassis.
    @Inject(method="stateOf",at=@At("HEAD"),cancellable=true,require=1)
    private static void field$preserve(FLPVHangarVehicles.Live live,CallbackInfoReturnable<String> ci){
        Entity e=live==null?null:live.entity();
        if(e!=null&&Fleet.locked(e)&&!e.level().isClientSide)ci.setReturnValue(null);
    }
    @Inject(method="remove",at=@At("HEAD"),require=1)
    private static void field$undock(FLPVHangarVehicles.Live live,CallbackInfo ci){
        if(live!=null&&live.entity()!=null)Fleet.dock(live.entity());
    }
}