package example.skins.mixin;
import example.skins.Textures;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=AbstractClientPlayer.class,priority=500)
public class PlayerSkin {
    @Inject(method="m_108560_",at=@At("RETURN"),cancellable=true,remap=false)
    private void exampleTexture(CallbackInfoReturnable<ResourceLocation> result){
        var skin=Textures.get((AbstractClientPlayer)(Object)this);
        if(skin!=null)result.setReturnValue(skin.location());
    }
    @Inject(method="m_108564_",at=@At("RETURN"),cancellable=true,remap=false)
    private void exampleModel(CallbackInfoReturnable<String> result){
        var skin=Textures.get((AbstractClientPlayer)(Object)this);
        if(skin!=null)result.setReturnValue(skin.model());
    }
}
