package example.bodycam;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

public final class CameraLayer extends RenderLayer<AbstractClientPlayer,PlayerModel<AbstractClientPlayer>>{
    public CameraLayer(PlayerRenderer p){super(p);}
    @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,AbstractClientPlayer p,
            float a,float b,float partial,float d,float e,float f){
        if(p.isInvisible() || !BodyCam.equipped(p))return;
        pose.pushPose();
        try{
            getParentModel().body.translateAndRotate(pose);
            pose.translate(.025,.20,-.205);
            pose.mulPose(Axis.ZP.rotationDegrees(180));
            pose.scale(.24f,.24f,.24f);
            Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(BodyCam.G0.get()),
                ItemDisplayContext.FIXED,light,OverlayTexture.NO_OVERLAY,pose,buffers,p.level(),p.getId());
        }finally{pose.popPose();}
    }
    @Mod.EventBusSubscriber(modid="bodycam",bus=Bus.MOD,value=Dist.CLIENT)
    public static final class Layers{
        @SubscribeEvent public static void add(EntityRenderersEvent.AddLayers e){
            for(String skin:e.getSkins()){
                PlayerRenderer r=e.getSkin(skin);
                if(r!=null)r.addLayer(new CameraLayer(r));
            }
        }
    }
}
