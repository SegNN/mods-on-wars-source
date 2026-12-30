package example.skins.mixin;

import com.flpv.client.gui.rp.FLPVRPClientHandler;
import com.flpv.network.interaction.FLPVPassportSyncPacket;
import example.skins.Textures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=FLPVRPClientHandler.class,remap=false)
public abstract class Passport {
    @Inject(method="handlePassportSync",at=@At("HEAD"))
    private static void examplePassport(FLPVPassportSyncPacket packet,CallbackInfo ci){
        Textures.remember(packet.getOwnerUuid(),packet.getGender());
    }
}
