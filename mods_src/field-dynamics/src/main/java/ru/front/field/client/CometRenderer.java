package ru.front.field.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ru.front.field.*;

import static ru.front.field.CometMotion.*;

@Mod.EventBusSubscriber(modid=FieldDynamics.ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class CometRenderer extends EntityRenderer<CometRig>{
    private static final ResourceLocation SURFACE=FieldDynamics.key("textures/entity/sever.png");
    private static final ResourceLocation HAZE=FieldDynamics.key("textures/entity/sever_haze.png");
    private static final ResourceLocation GLOW=FieldDynamics.key("textures/entity/sever_glow.png");
    private static final int PLATE=0x5e6951,TRIM=0x333e35,EDGE=0x899072,STEEL=0x535b59,DARK=0x202426,AMBER=0xff9936;
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){
        e.registerEntityRenderer(FieldDynamics.RIG.get(),CometRenderer::new);
        e.registerEntityRenderer(FieldDynamics.FLIGHT.get(),Flying::new);
    }
    public CometRenderer(EntityRendererProvider.Context c){super(c);shadowRadius=2.2f;}
    @Override public ResourceLocation getTextureLocation(CometRig r){return SURFACE;}
    private record Model(PoseStack pose,MultiBufferSource buffers,int light,boolean far){
        // Coordinates begin at the top left of each decal as seen from outside.
        void atlas(int tile,Vec3 a,Vec3 b,Vec3 c,Vec3 d,int color,boolean lit){
            var v=buffers.getBuffer(RenderType.entityCutoutNoCull(SURFACE));
            var normal=d.subtract(a).cross(b.subtract(a)).normalize();
            float u=(tile%4)*.25f+.001f,v0=(tile/4)*.25f+.001f;
            for(int i=0;i<4;i++){
                Vec3 p=switch(i){case 0->a;case 1->d;case 2->c;default->b;};
                v.vertex(pose.last().pose(),(float)p.x,(float)p.y,(float)p.z)
                    .color(color>>16&255,color>>8&255,color&255,255)
                    .uv(u+(i>=2?.248f:0),v0+((i==1||i==2)?.248f:0))
                    .overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                    .uv2(lit?LightTexture.FULL_BRIGHT:light)
                    .normal(pose.last().normal(),(float)normal.x,(float)normal.y,(float)normal.z).endVertex();
            }
        }
        void side(double x,double y,double z,double h,double l,int tile){
            double f=l*.5*Math.signum(x);
            atlas(tile,new Vec3(x,y+h/2,z+f),new Vec3(x,y+h/2,z-f),new Vec3(x,y-h/2,z-f),new Vec3(x,y-h/2,z+f),0xffffff,false);
        }
        void face(double x,double y,double z,double w,double h,int tile,boolean front,boolean lit){
            double f=w*.5*(front?1:-1);
            atlas(tile,new Vec3(x-f,y+h/2,z),new Vec3(x+f,y+h/2,z),new Vec3(x+f,y-h/2,z),new Vec3(x-f,y-h/2,z),0xffffff,lit);
        }
        void slab(double x,double y,double z,double w,double h,double l,int col,int tile,boolean shine){
            Vec3 a=new Vec3(x-w/2,y-h/2,z-l/2),b=a.add(0,h,0),c=a.add(w,h,0),d=a.add(w,0,0);
            Vec3 e=a.add(0,0,l),f=b.add(0,0,l),g=c.add(0,0,l),k=d.add(0,0,l);
            atlas(tile,c,b,a,d,col,shine);atlas(tile,f,g,k,e,col,shine);
            atlas(tile,b,f,e,a,col,shine);atlas(tile,g,c,d,k,col,shine);
            atlas(tile,b,c,g,f,col,shine);atlas(tile,e,k,d,a,col,shine);
        }
        void box(double x,double y,double z,double w,double h,double l,int color){
            int tile=(color==PLATE||color==EDGE)&&Math.max(w,l)>.8?12+Math.floorMod((int)(z*12+x*7),4):0;
            slab(x,y,z,w,h,l,color,tile,false);
        }
        void lamp(double x,double y,double z,double w,double h,double l,int color){
            slab(x,y,z,w,h,l,color,9,true);
        }
        void details(float steer){
            face(0,1.9,3.682,1.31,.8,3,true,false);
            face(0,1.26,3.83,.77,.226,10,true,false);
            for(int sign:new int[]{-1,1}){
                double k=sign;
                side(1.476*k,2.025,2.57,.82,1.69,2);
                side(1.352*k,2.15,.36,.95,1.83,8);
                for(double z:new double[]{-2.84,-1.31})side(1.438*k,1.97,z,.798,1.33,1);
                for(double y:new double[]{1.85,2.22})box(1.49*k,y,3.41,.06,.22,.07,STEEL);
                box(k*1.478,2.43,2.57,.064,.043,1.91,DARK);
                box(k*1.465,2.77,2.98,.058,.64,.053,TRIM);
                box(1.55*k,2.29,1.48,.052,1.09,.062,STEEL);
                for(double y:new double[]{1.78,2.8})box(k*1.43,y,1.48,.32,.052,.061,STEEL);
                for(double y:new double[]{.67,.96,1.25}){
                    slab(k*1.56,y,2.19,.41,.068,.59,STEEL,5,false);
                    for(double z:new double[]{1.92,2.46})box(k*1.48,y+.11,z,.06,.27,.055,DARK);
                }
                for(int i=0;i<3;i++)box(k*(.87+.139*i),1.88,3.763,.024,.319,.035,STEEL);
                for(double y:new double[]{1.74,2.01})box(k*1.035,y,3.76,.62,.034,.04,STEEL);
                box(k*.91,1.18,3.842,.23,.18,.18,0xa15034);
                box(k*.91,1.165,3.94,.104,.082,.022,DARK);
                // Folded sun visors, rain gutters, linked wiper arms and marker lamps.
                box(k*.718,2.99,3.42,1.16,.101,.164,0x444638);
                box(k*1.495,3.09,2.54,.07,.07,2.32,TRIM);
                pose.pushPose();pose.translate(k*.66,2.46,3.617);
                pose.mulPose(Axis.ZP.rotationDegrees(sign*14));
                box(.12*k,.006,0,.61,.038,.037,STEEL);pose.popPose();
                for(int j=0;j<3;j++)lamp(k*(.24+j*.19),3.22,3.5,.099,.063,.078,AMBER);
                // Strapped tank and stepped rear mudguard.
                box(k*1.36,.74,-3.77,.62,.88,.064,DARK);
                box(k*1.36,.42,-3.81,.59,.041,.016,EDGE);
                box(k*1.21,3.23,-.81,.24,.14,.24,TRIM);
                for(int j=0;j<6;j++)box(k*1.21,2.82+j*.066,-.81,.2,.03,.2,DARK);
            }
            box(0,3.35,1.72,2.72,.083,.11,TRIM);
            for(int i=-2;i<=2;i++){
                box(i*.42,3.39,1.72,.32,.21,.21,DARK);
                lamp(i*.42,3.4,1.837,.267,.156,.033,0xeee7c2);
            }
            box(-1.04,3.51,1.89,.081,.53,.081,DARK);
            box(-1.04,4.23,1.89,.028,1.15,.028,STEEL);
            // Driver instruments: inset glass face, steering hub, column, illuminated switches.
            box(-.57,2.387,2.96,.97,.385,.24,0x1e2523);
            face(-.57,2.399,2.832,.442,.34,4,false,true);
            for(int i=0;i<2;i++){
                double x=i==0?-.92:-.22;
                face(x,2.457,2.831,.154,.164,8,false,false);
                for(int j=0;j<3;j++){
                    box(x-.056+.056*j,2.312,2.811,.043,.083,.05,STEEL);
                    lamp(x-.056+.056*j,2.33,2.781,.032,.024,.011,j==0?AMBER:0x78cab6);
                }
            }
            box(.12,2.39,2.95,.416,.38,.21,DARK);
            face(.12,2.393,2.835,.34,.292,11,false,true);
            box(-.57,2.352,2.763,.08,.08,.247,STEEL);
            pose.pushPose();pose.translate(-.57,2.354,2.638);
            pose.mulPose(Axis.XP.rotationDegrees(-18));pose.mulPose(Axis.ZP.rotationDegrees(steer*3.5f));
            for(int i=0;i<24;i++){
                pose.mulPose(Axis.ZP.rotationDegrees(15));box(0,.204,0,.061,.031,.034,0x262724);
                if(i==5||i==11||i==17)box(0,.099,0,.034,.17,.028,STEEL);
            }
            box(0,0,0,.147,.089,.061,DARK);box(0,0,-.035,.069,.021,.015,AMBER);
            pose.popPose();
            for(int i=0;i<5;i++){
                box(.51+i*.12,2.408,2.845,.084,.093,.069,STEEL);
                lamp(.51+i*.12,2.435,2.803,.049,.026,.018,i==1?AMBER:0x79c6ab);
            }
            box(0,1.86,2.4,.32,.49,.93,TRIM);
            box(.02,2.16,2.43,.04,.32,.04,STEEL);box(.02,2.34,2.43,.09,.102,.09,DARK);
        }
        void sprite(ResourceLocation texture,Vec3 center,double radius,int rgb,int alpha,float spin){
            pose.pushPose();pose.translate(center.x,center.y,center.z);
            pose.mulPose(net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
            pose.mulPose(Axis.ZP.rotation(spin));
            var out=buffers.getBuffer(RenderType.entityTranslucent(texture));
            for(int i=0;i<4;i++){
                float u=i==0||i==3?0:1, v=i<2?1:0;
                out.vertex(pose.last().pose(),(float)((2*u-1)*radius),(float)((1-2*v)*radius),0)
                    .color(rgb>>16&255,rgb>>8&255,rgb&255,alpha).uv(u,v)
                    .overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                    .uv2(texture==GLOW?LightTexture.FULL_BRIGHT:light)
                    .normal(pose.last().normal(),0,0,1).endVertex();
            }
            pose.popPose();
        }
        void tint(Vec3 a,Vec3 b,Vec3 c,Vec3 d,int rgb,int alpha,boolean glow){
            var v=buffers.getBuffer(RenderType.entityTranslucent(SURFACE));
            var normal=b.subtract(a).cross(c.subtract(a)).normalize();
            for(Vec3 p:new Vec3[]{a,b,c,d}){
                v.vertex(pose.last().pose(),(float)p.x,(float)p.y,(float)p.z)
                    .color(rgb>>16&255,rgb>>8&255,rgb&255,alpha).uv(.5f,.5f)
                    .overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                    .uv2(glow?LightTexture.FULL_BRIGHT:light)
                    .normal(pose.last().normal(),(float)normal.x,(float)normal.y,(float)normal.z).endVertex();
            }
        }
        void halo(double pulse){
            for(int layer=0;layer<3;layer++){
                double r=.46+layer*.155;
                for(int i=0;i<12;i++){
                    double a=i*Math.PI/6,b=(i+1)*Math.PI/6;
                    tint(ring(a,.22,0),ring(b,.22,0),ring(b,r,-.72),ring(a,r,-.72),0xffb25d,35-layer*12,true);
                    tint(ring(a,r,-.72),ring(b,r,-.72),ring(b,.04,-2.58*pulse),ring(a,.04,-2.58*pulse),0xff8030,30-layer*10,true);
                }
            }
        }
        Vec3 ring(double theta,double radius,double z){
            return new Vec3(radius*Math.cos(theta),radius*Math.sin(theta),z);
        }
        void tube(double a,double b,double r,double s,int color,boolean glow){

            for(int i=0;i<20;i++){
                double t=i*Math.PI/10,u=(i+1)*Math.PI/10;
                atlas(0,ring(t,r,a),ring(t,s,b),ring(u,s,b),ring(u,r,a),color,glow);
            }
        }
        void shell(boolean heavy){
            double r=heavy?.51:.406;
            double f=heavy?1.12:1;
            int base=heavy?0x435866:0xb8beb1, stripe=heavy?0x44ccc6:0xf18437;
            tube(0,.01,0,r*.67,DARK,false);
            tube(0,.3,r*.67,r*.5,STEEL,false);
            tube(.29,.44,r*.5,r,TRIM,false);
            tube(.44,3.54*f,r,r,base,false);
            tube(3.54*f,3.76*f,r,r*.94,stripe,false);
            tube(3.76*f,4.32*f,r*.94,r*.72,base,false);
            tube(4.32*f,4.82*f,r*.72,r*.26,base,false);
            tube(4.82*f,5*f,r*.26,.002,DARK,false);
            for(double z:new double[]{.48,.61,1.55,3.25*f}){
                tube(z,z+.05,r+.013,r+.013,z==.61?stripe:STEEL,false);
            }
            for(int i=0;i<4;i++){
                pose.pushPose();pose.mulPose(Axis.ZP.rotationDegrees(i*90+45));
                box(0,r,.96,.08,.23,.87,TRIM);
                box(0,r+.18,.785,.058,.17,.55,base);
                box(0,r+.28,.67,.06,.055,.34,stripe);
                box(0,r,2.25,.085,.044,1.65,STEEL);
                for(int j=0;j<3;j++)box(0,r+.01,2.95+j*.072,.19,.04,.027,stripe);
                pose.popPose();
            }
        }
        void wheel(double x,double z,float roll,float turn,double bounce){
            double side=Math.signum(x);
            box(x*.72,.87,z,.35,.59,.22,STEEL);
            box(x*.88,1.42,z,.88,.12,1.38,TRIM);
            pose.pushPose();pose.translate(x,.65+bounce,z);
            pose.mulPose(Axis.YP.rotationDegrees(turn));pose.mulPose(Axis.XP.rotation(roll));
            pose.scale(.645f,.645f,.645f);
            if(far){
                pose.mulPose(Axis.YP.rotationDegrees(90));
                tube(-.33,.33,.98,.98,DARK,false);
                tube(side*.33,side*.33,.98,.55,DARK,false);
                tube(side*.33,side*.34,.55,.001,PLATE,false);
                pose.popPose();
                return;
            }
            for(int j=0;j<24;j++){
                pose.mulPose(Axis.XP.rotationDegrees(15));
                slab(0,.813,0,.68,.277,.241,0x353639,6,false);
                box(0,.959,0,.67,.086,.129,0x252629);
                for(double s:new double[]{-.30,.30})box(s,.713,0,.095,.379,.201,0x202221);
            }
            pose.pushPose();pose.mulPose(Axis.YP.rotationDegrees(90));
            tube(-.325,.325,.644,.644,DARK,false);
            for(double s:new double[]{-1,1}){
                tube(s*.34,s*.389,.603,.553,STEEL,false);
                tube(s*.389,s*.326,.553,.407,PLATE,false);
                tube(s*.326,s*.327,.417,0,TRIM,false);
                tube(s*.328,s*.44,.214,.178,STEEL,false);
                tube(s*.44,s*.441,.178,0,PLATE,false);
            }
            pose.popPose();
            for(int i=0;i<10;i++){
                pose.mulPose(Axis.XP.rotationDegrees(36));
                box(side*.36,.31,0,.094,.069,.061,0x939380);
            }

            pose.popPose();
        }
        void truck(float roll,float steer,double bounce){
            box(0,1.08,-.28,2.1,.49,7.23,DARK);
            box(0,1.42,-.22,2.88,.18,7.32,PLATE);
            for(int side:new int[]{-1,1}){
                for(int j=0;j<5;j++){
                    double z=3.0-1.55*j;
                    wheel(side*1.36,z,roll,j<2?steer*(1-j*.4f):0,bounce*Math.cos(j*2.7));
                }
                box(side*1.43,1.58,-.15,.095,.125,7.6,EDGE);
                box(side*1.49,1.18,3.73,.46,.18,.36,STEEL);
                box(side*1.46,1.51,3.68,.37,.11,.44,STEEL);
                box(side*1.58,2.55,3.3,.51,.056,.055,TRIM);
                box(side*1.82,2.47,3.28,.157,.41,.13,DARK);
                box(side*1.82,2.47,3.20,.12,.34,.04,0x82959a);
                box(side*1.42,2.03,2.57,.097,.87,1.91,PLATE);
                box(side*1.49,2.2,2.02,.04,.06,.28,DARK);
                for(double z:new double[]{1.64,3.49})box(side*1.41,2.68,z,.14,.95,.12,TRIM);
                for(int j=0;j<2;j++){
                    double z=-2.84+j*1.53;
                    box(side*.92,1.97,z,.93,.84,1.44,PLATE);
                    box(side*.92,2.44,z,.97,.11,1.47,EDGE);
                    for(double l:new double[]{-.44,.44})box(side*1.4,1.99,z+l,.046,.83,.09,TRIM);
                    box(side*1.427,2.18,z,.035,.16,.29,STEEL);
                }
                for(int i=0;i<6;i++)lamp(side*1.51,1.605,-3.3+i*1.23,.035,.063,.17,AMBER);
                box(side*.71,1.81,2.325,.78,.28,.74,DARK);
                box(side*.71,2.12,1.827,.78,.78,.15,DARK);
                box(side*1.03,1.86,3.61,.64,.34,.18,TRIM);
                for(double x:new double[]{.9,1.16})lamp(side*x,1.89,3.718,.19,.18,.05,0xffedb5);
                lamp(side*1.23,3.2,3.37,.22,.07,.14,AMBER);
                box(side*.75,2.475,3.607,.85,.042,.032,DARK);
            }
            tint(new Vec3(-1.4,2.36,3.54),new Vec3(1.4,2.36,3.54),new Vec3(1.4,3.03,3.54),new Vec3(-1.4,3.03,3.54),0x6da4b2,39,false);
            for(double s:new double[]{-1.42,1.42})
                tint(new Vec3(s,2.46,1.65),new Vec3(s,2.46,3.47),new Vec3(s,3.02,3.47),new Vec3(s,3.02,1.65),0x60869b,50,false);
            box(0,1.91,3.29,2.77,.91,.56,PLATE);
            box(0,2.34,3.12,2.56,.19,.55,TRIM);
            box(0,2.68,3.53,.1,.84,.105,TRIM);
            box(0,2.29,1.65,2.83,1.55,.16,PLATE);
            box(0,3.1,2.56,2.98,.16,2.21,PLATE);
            box(0,3.22,2.48,1.12,.1,.96,TRIM);
            box(0,1.27,3.66,3.16,.33,.32,TRIM);
            box(0,1.876,3.59,1.34,.83,.08,DARK);
            for(int i=0;i<6;i++)box(0,1.56+i*.117,3.65,1.33,.038,.06,STEEL);
            box(-.56,2.41,2.99,.74,.27,.15,DARK);
            for(int i=0;i<4;i++)lamp(-.81+i*.16,2.44,2.91,.094,.054,.03,i==3?AMBER:0x6adbc9);
            box(0,2.11,.36,2.62,1.15,2.17,PLATE);
            box(0,2.71,.36,2.71,.12,2.26,EDGE);
            for(int s:new int[]{-1,1}){
                for(int i=0;i<9;i++)box(s*1.322,2.15,-.48+i*.199,.046,.65,.1,TRIM);
                box(s*1.21,2.8,-.81,.17,1.8,.17,STEEL);
                box(s*1.21,3.72,-.81,.21,.11,.21,DARK);
            }
            if(!far)details(steer);
            box(0,1.06,-3.83,.43,.27,.83,STEEL);
        }
        void platform(float roll,double lift,int load,double bounce){
            box(0,1.06,3.97,.34,.29,1.58,STEEL);
            box(0,1.11,0,2.64,.34,6.56,TRIM);
            box(0,1.18,-3.32,2.52,.32,.073,STEEL);
            box(0,1.33,0,2.82,.13,6.67,PLATE);
            for(int side:new int[]{-1,1}){
                box(side*1.22,.91,2.52,.62,.636,1.35,TRIM);
                side(side*1.539,.91,2.52,.625,1.27,1);
                face(side*.633,1.18,-3.371,1.014,.251,7,false,false);
                for(int i=0;i<3;i++)wheel(side*1.26,-1.92+i*1.49,roll,0,bounce*(i-1));
                box(side*1.28,1.55,0,.21,.19,6.6,EDGE);
                box(side*1.20,1,-3.29,.43,.31,.16,DARK);
                lamp(side*1.20,1,-3.39,.32,.16,.052,0xf04534);
                for(int j=0;j<7;j++)box(side*1.39,1.55,-2.88+j*.94,.037,.106,.47,j%2==0?AMBER:0xe6e1d1);
                for(double z:new double[]{-2.85,2.85}){
                    double x=side*(1.17+.59*lift);
                    box(side*1.28,1.14,z,.31+lift,.19,.3,STEEL);
                    box(x,.96-.38*lift,z,.21,.57+.56*lift,.21,DARK);
                    box(x,.67-.60*lift,z,.6,.135,.58,STEEL);
                }
                box(side*.61,1.62,-2.45,.29,.43,.48,STEEL);
            }
            pose.pushPose();pose.translate(0,1.58,-2.45);
            pose.mulPose(Axis.XP.rotationDegrees((float)(-90*lift)));
            for(int s:new int[]{-1,1})box(s*.47,0,2.51,.19,.22,5.55,TRIM);
            for(int j=0;j<8;j++)box(0,.015,j*.714,1.17,.145,.14,EDGE);
            if(load!=0){pose.translate(0,.82,0);shell(load==2);}
            pose.popPose();
        }
    }
    @Override public void render(CometRig e,float yaw,float dt,PoseStack ps,MultiBufferSource b,int light){
        Model m=new Model(ps,b,light,entityRenderDispatcher.distanceToSqr(e)>900);
        float wheel=Mth.lerp(dt,e.oldRoll,e.roll);
        double bounce=.036*Math.sin(wheel*3)*Math.min(1,Math.abs(e.roll-e.oldRoll)*2);
        ps.pushPose();ps.mulPose(Axis.YP.rotationDegrees(-yaw));
        m.truck(wheel,e.turn()*21,bounce);
        ps.translate(0,0,-HITCH);
        ps.mulPose(Axis.YP.rotationDegrees(yaw-Mth.rotLerp(dt,e.lastRear,e.rear())));
        ps.translate(0,0,-LINK);
        double n=Mth.lerp(dt,e.oldCycle,e.cycle());
        double lift=n<0?ease(-n/RAISE):n<RAISE+FLASH?ease(n/RAISE):ease(1-(n-RAISE-FLASH)/RESET);
        m.platform(wheel,lift,e.load(),bounce);
        ps.popPose();
    }
    private static final class Flying extends EntityRenderer<CometFlight>{
        Flying(EntityRendererProvider.Context c){super(c);}
        @Override public ResourceLocation getTextureLocation(CometFlight f){return SURFACE;}
        @Override public void render(CometFlight e,float yaw,float dt,PoseStack ps,MultiBufferSource b,int light){
            ps.pushPose();ps.mulPose(Axis.YP.rotationDegrees(-yaw));
            ps.mulPose(Axis.XP.rotationDegrees(Mth.rotLerp(dt,e.xRotO,e.getXRot())));
            Model m=new Model(ps,b,light,false);m.shell(e.heavy());
            double pulse=1+.09*Math.sin((e.tickCount+dt)*3.11);
            m.tube(-2.2*pulse,-.82,.012,.345,0xff7123,true);
            m.tube(-.82,0,.345,.25,0xffdb73,true);
            m.tube(-.53,0,.37,.28,0xfffce4,true);
            m.halo(pulse);
            ps.popPose();
            Vec3 from=e.getPosition(dt);
            Vec3 exhaust=Vec3.directionFromRotation(e.getXRot(),yaw).reverse();
            // The trail remains in world space while the projectile moves and the viewer turns.
            for(int i=e.wakeSize()-2;i>=0;i--){
                Vec3 current=e.wake(i),prior=e.wake(i+1);
                if(current==null||prior==null)continue;
                double age=(i+dt)/e.wakeSize();
                Vec3 p=prior.lerp(current,dt).subtract(from).add(age*.71,age*.43,0);
                double size=1.24+age*2.9;
                int opacity=(int)(192*(1-age)*(1-age));
                m.sprite(HAZE,p,size,0xefecdf,opacity,(e.tickCount-i)*1.71f);
                m.sprite(HAZE,p.add(.24*Math.sin(i),.18,.19),size*.88,0xe6e5e2,opacity/2,(float)(i*2.32));
            }
            if(e.tickCount<25){
                double age=(e.tickCount+dt)/25;
                Vec3 start=e.wake(Math.min(e.wakeSize()-1,Math.max(0,e.tickCount-1)));
                if(start!=null)for(int i=0;i<9;i++){
                    double a=i*Math.PI*2/9;
                    Vec3 drift=new Vec3(Math.cos(a)*age*4.3,age*.86-.57,Math.sin(a)*age*4.3);
                    m.sprite(HAZE,start.subtract(from).add(drift),1.25+age*2.7,0xf5ebd6,(int)(148*(1-age)),i*1.72f);
                }
            }
            m.sprite(GLOW,exhaust.scale(.83),2.42*pulse,0xff9632,177,0);
            m.sprite(GLOW,exhaust.scale(.45),1.31*pulse,0xffe6a4,235,0);
            m.sprite(GLOW,exhaust.scale(1.42),1.33*pulse,0xff7c23,135,0);
        }
    }
}
