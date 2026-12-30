package example.skins.mixin;

import com.fpsvo.client.menu.SvoHomeScreen;
import example.skins.BuildCheck;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=SvoHomeScreen.class,remap=false)
public abstract class MenuNotice {
    @Shadow private float dw;
    @Shadow protected abstract float high(float size);
    @Shadow protected abstract float width(String s,float size);
    @Shadow protected abstract void text(GuiGraphics g,String s,float x,float y,float size,float max,int color,boolean shadow);
    @Shadow protected abstract void box(GuiGraphics g,float x,float y,float right,float bottom,int color);

    @Inject(method="who",at=@At("TAIL"))
    private void exampleUpdate(GuiGraphics g,float fade,CallbackInfo ci){
        if(!BuildCheck.inMenu() || fade<0.95f)return;
        String first="Нужно перезапустить клиент";
        String second="для обновления!";
        float size=23, line=high(size), right=dw-64;
        float top=52+high(29)+13+high(20)+24;
        float span=Math.max(width(first,size),width(second,size))+6;
        float left=right-span-44, bottom=top+line*2+46;
        box(g,left,top,right,bottom,0xee191711);
        box(g,left,top,left+5,bottom,0xffffae38);
        text(g,first,left+24,top+17,size,span,0xffffc15a,true);
        text(g,second,left+24,top+29+line,size,span,0xfffff1d8,true);
    }
}
