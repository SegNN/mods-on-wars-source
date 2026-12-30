package example.skins.mixin;

import com.flpv.client.gui.rp.FLPVCharacterRegistrationScreen;
import com.flpv.client.ui.FLPVPixelCanvas;
import example.skins.Textures;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=FLPVCharacterRegistrationScreen.class, remap=false)
public abstract class Registration implements Textures.Selection {
    @Shadow private String gender;
    public String exampleSelectedGender(){ return gender; }

    @Inject(method="gender(Lcom/flpv/client/ui/FLPVPixelCanvas;IIZ)V",at=@At("TAIL"))
    private void examplePreview(FLPVPixelCanvas canvas,int x,int y,boolean active,CallbackInfo ci){
        var player=Minecraft.m_91087_().f_91074_;
        if(player==null || !Textures.onServer())return;
        var custom=Textures.custom(player);
        for(int i=0;i<2;i++){
            boolean female=i==1;
            var skin=custom!=null?custom:Textures.outfit(player,female);
            float left=287+153*i;
            boolean selected=(female?"ЖЕНСКИЙ":"МУЖСКОЙ").equals(gender);
            int tint=selected?0xffffffff:0xffcccccc;
            for(int u:new int[]{8,40}){
                canvas.texture(skin.location(),left,139,32,32,u/64f,8/64f,(u+8)/64f,16/64f,tint,false);
            }
        }
    }
}
