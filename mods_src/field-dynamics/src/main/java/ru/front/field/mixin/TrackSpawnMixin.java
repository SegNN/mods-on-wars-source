package ru.front.field.mixin;
import ivf.forge.vehicle.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import ru.front.field.TrackPriority;

/** Учитывает индивидуальный выбор при первой сборке и при смене режима через retrack. */
@Mixin(value=Bmp2Entity.class,remap=false)
abstract class TrackSpawnMixin {
    @Redirect(method="assembly",at=@At(value="INVOKE",target="Livf/forge/vehicle/TrackMode;chain()Z"),require=1)
    private boolean field$selected(TrackMode mode){
        return TrackPriority.initial((Bmp2Entity)(Object)this,mode.chain());
    }
}