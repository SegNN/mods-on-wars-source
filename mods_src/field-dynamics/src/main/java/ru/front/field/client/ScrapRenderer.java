package ru.front.field.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.world.phys.Vec3;
import ru.front.field.FieldDynamics;
import ru.front.field.ScrapWheel;

@Mod.EventBusSubscriber(modid=FieldDynamics.ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class ScrapRenderer extends EntityRenderer<ScrapWheel> {
    private static final ResourceLocation SURFACE=ResourceLocation.tryParse("minecraft:textures/block/white_concrete.png");
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){
        e.registerEntityRenderer(FieldDynamics.SCRAP.get(),ScrapRenderer::new);
    }
    public ScrapRenderer(EntityRendererProvider.Context c){super(c);shadowRadius=.36f;}
    @Override public ResourceLocation getTextureLocation(ScrapWheel w){return SURFACE;}
    private record Draw(PoseStack.Pose pose,VertexConsumer out,int light){
        void vertex(Vec3 p,Vec3 n,int rgb,float u,float v){
            out.vertex(pose.pose(),(float)p.x,(float)p.y,(float)p.z)
               .color(rgb>>16&255,rgb>>8&255,rgb&255,255).uv(u,v)
               .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
               .normal(pose.normal(),(float)n.x,(float)n.y,(float)n.z).endVertex();
        }
        void quad(Vec3 a,Vec3 b,Vec3 c,Vec3 d,int color){
            var n=b.subtract(a).cross(c.subtract(a)).normalize();
            vertex(a,n,color,0,0);vertex(b,n,color,0,1);vertex(c,n,color,1,1);vertex(d,n,color,1,0);
        }
        void box(double x,double y,double z,double X,double Y,double Z,int c){
            var a=new Vec3(x,y,z);var b=new Vec3(x,Y,z);var d=new Vec3(X,y,z);var e=new Vec3(X,Y,z);
            var f=new Vec3(x,y,Z);var g=new Vec3(x,Y,Z);var h=new Vec3(X,y,Z);var i=new Vec3(X,Y,Z);
            quad(a,b,e,d,c);quad(f,h,i,g,c);quad(a,f,g,b,c);quad(d,e,i,h,c);quad(b,g,i,e,c);quad(a,d,h,f,c);
        }
        static Vec3 ring(double x,double r,double angle){return new Vec3(x,r*Math.cos(angle),r*Math.sin(angle));}
        void band(int count,double width,double r,double inner,int tread,int rim){
            for(int i=0;i<count;i++){
                double a=i*Math.PI*2/count,b=(i+1)*Math.PI*2/count;
                double rad=r>.9&&i%2==0?r*.954:r;
                var left=ring(-width,rad,a);var right=ring(width,rad,a);
                var leftB=ring(-width,rad,b);var rightB=ring(width,rad,b);
                quad(left,leftB,rightB,right,i%2==0?tread:tread+0x090908);
                quad(left,ring(-width,inner,a),ring(-width,inner,b),leftB,rim);
                quad(right,rightB,ring(width,inner,b),ring(width,inner,a),rim);
                if(rad!=r){
                    quad(left,right,ring(width,r,a),ring(-width,r,a),tread);
                    quad(leftB,ring(-width,r,b),ring(width,r,b),rightB,tread);
                }
            }
        }
        void wheel(){
            band(32,.32,1,.54,0x211f20,0x302e2e);
            band(24,.34,.56,.47,0x72695e,0x9b9282);
            band(24,.27,.48,.12,0x635e51,0x676354);
            band(16,.40,.22,0,0x363738,0x4b4339);
            for(double s:new double[]{-.355,.355})for(int i=0;i<6;i++){
                Vec3 p=ring(s,.28,i*Math.PI/3);
                box(s-.055,p.y-.04,p.z-.04,s+.055,p.y+.04,p.z+.04,0xa3957f);
            }
        }
        void track(){
            for(int i=0;i<3;i++){
                double z=-.82+i*.54;
                box(-.8,-.13,z,.8,.04,z+.49,0x585447);
                box(-.87,.04,z+.21,.87,.17,z+.33,0x82755f);
                box(-.69,.06,z+.05,-.23,.113,z+.46,0x282929);
                box(.23,.06,z+.05,.69,.113,z+.46,0x282929);
            }
        }
    }
    @Override public void render(ScrapWheel part,float yaw,float dt,PoseStack poses,MultiBufferSource buffers,int light){
        poses.pushPose();
        poses.translate(0,part.getBbHeight()*.5,0);
        poses.mulPose(Axis.YP.rotationDegrees(-yaw));
        poses.mulPose(Axis.ZP.rotationDegrees(part.tilt()*89));
        if(!part.tracked()||!part.onGround())poses.mulPose(Axis.XP.rotationDegrees(Mth.rotLerp(dt,part.xRotO,part.getXRot())));
        float radius=part.radius();poses.scale(radius,radius,radius);
        Draw d=new Draw(poses.last(),buffers.getBuffer(RenderType.entityCutoutNoCull(SURFACE)),light);
        if(part.tracked())d.track();else d.wheel();
        poses.popPose();
    }
}
