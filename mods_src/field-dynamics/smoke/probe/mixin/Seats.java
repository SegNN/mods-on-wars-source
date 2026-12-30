package probe.mixin;

import ivf.forge.vehicle.Bmp2Entity;
import ru.front.field.TrackPriority;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Integrated-world fixture. Seat availability for track scheduling only, no real riders or packets. */
@Mixin(value=TrackPriority.class,remap=false)
public abstract class Seats {
    @Inject(method="passenger",at=@At("HEAD"),cancellable=true)
    private static void fixture(Bmp2Entity b, CallbackInfoReturnable<Boolean> ci){
        if(probe.LoadTrial.occupied(b)||probe.TrackClimbTrial.full(b))ci.setReturnValue(true);
    }
}
