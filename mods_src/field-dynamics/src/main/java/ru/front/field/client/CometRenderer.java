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

import ivf.render.model.ObjParser;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import static ru.front.field.CometMotion.*;

@Mod.EventBusSubscriber(modid=FieldDynamics.ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class CometRenderer extends EntityRenderer<CometRig>{
    private static final ResourceLocation SURFACE=FieldDynamics.key("textures/entity/sever.png");
    private static final ResourceLocation HAZE=FieldDynamics.key("textures/entity/sever_haze.png");
    private static final ResourceLocation GLOW=FieldDynamics.key("textures/entity/sever_glow.png");
    private static final ResourceLocation BODY=FieldDynamics.key("textures/entity/sever_body.png");
    private static final ResourceLocation PANEL=FieldDynamics.key("textures/entity/sever_panel.png");
    private static final ResourceLocation OBJ=FieldDynamics.key("models/entity/sever.obj");
    private static Map<String,float[]> parts=Map.of();

    // IVF projects headlights against scene depth after rendering the vehicle.
    // Leave the road depth intact behind the transparent panes.
    private static final class Glass extends RenderType {
        private Glass(){
            super("sever_glass",com.mojang.blaze3d.vertex.DefaultVertexFormat.NEW_ENTITY,
                com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS,256,false,true,()->{},()->{});
        }
        static final RenderType PANE=create("sever_pane",com.mojang.blaze3d.vertex.DefaultVertexFormat.NEW_ENTITY,
            com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS,256,false,true,
            CompositeState.builder().setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
                .setTextureState(new TextureStateShard(BODY,false,false))
                .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setLightmapState(LIGHTMAP)
                .setOverlayState(OVERLAY).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE)
                .createCompositeState(false));
    }

    // Parse once on resource reload. Pair adjacent triangles sharing an edge and its UVs.
    private static Map<String,float[]> bake(){
        var result=new HashMap<String,float[]>();
        try(var in=net.minecraft.client.Minecraft.getInstance().getResourceManager().openAsReader(OBJ)){
            for(var mesh:new ObjParser().parse(in,OBJ.toString()).meshes()){
                var list=mesh.vertices();
                float[] data=new float[list.size()/3*32];
                int off=0;
                for(int i=0;i<list.size();){
                    boolean quad=i+5<list.size() && list.get(i).equals(list.get(i+3))
                            && list.get(i+2).equals(list.get(i+4));
                    for(int j=0;j<4;j++){
                        var v=list.get(i+(j==3?(quad?5:2):j));
                        data[off++]=(float)v.position().x();
                        data[off++]=(float)v.position().y();
                        data[off++]=(float)v.position().z();
                        data[off++]=(float)v.u();
                        data[off++]=(float)v.v();
                        data[off++]=(float)v.normal().x();
                        data[off++]=(float)v.normal().y();
                        data[off++]=(float)v.normal().z();
                    }
                    i+=quad?6:3;
                }
                result.put(mesh.name(),Arrays.copyOf(data,off));
            }
        }catch(IOException ex){throw new UncheckedIOException(ex);}
        return Map.copyOf(result);
    }
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){
        e.registerEntityRenderer(FieldDynamics.RIG.get(),CometRenderer::new);
        e.registerEntityRenderer(FieldDynamics.FLIGHT.get(),Flying::new);
    }
    public CometRenderer(EntityRendererProvider.Context c){super(c);parts=bake();shadowRadius=2.2f;}
    @Override public ResourceLocation getTextureLocation(CometRig r){return BODY;}
    // Vanilla sees one enclosing box for the entire convoy. Intersect each
    // posed part instead and let a nearer block or another entity win.
    private static double hit(ivf.physics.body.BodyState body,Vec3 start,Vec3 end,
            net.minecraft.world.phys.AABB box){
        var inverse=body.rotation().conjugate();
        var a=inverse.rotate(ivf.forge.ForgeGeometry.physics(start).subtract(body.position()));
        var b=inverse.rotate(ivf.forge.ForgeGeometry.physics(end).subtract(body.position()));
        var local=ivf.forge.ForgeGeometry.minecraft(a);
        return box.clip(local,ivf.forge.ForgeGeometry.minecraft(b)).map(local::distanceTo).orElse(Double.POSITIVE_INFINITY);
    }
    private static final net.minecraft.world.phys.AABB[] SOLID={
        new net.minecraft.world.phys.AABB(-1.54,1.08,2.08,1.54,2.93,3.8),
        new net.minecraft.world.phys.AABB(-1.62,1.68,-11.15,1.62,2.72,2.08),
        new net.minecraft.world.phys.AABB(-1.18,.92,-11.2,1.18,1.68,2.08),
        new net.minecraft.world.phys.AABB(-1.65,1.06,3.8,1.65,1.49,4.14)
    };
    public static void pick(net.minecraft.client.Minecraft mc,Vec3 start,Vec3 end,float partial){
        if(mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult rough && rough.getEntity() instanceof CometRig){
            mc.crosshairPickEntity=null;
            mc.hitResult=mc.getCameraEntity().pick(mc.player.getBlockReach(),partial,false);
        }
        double best=start.distanceTo(end);
        if(mc.hitResult!=null&&mc.hitResult.getType()!=net.minecraft.world.phys.HitResult.Type.MISS)
            best=Math.min(best,mc.hitResult.getLocation().distanceTo(start));
        for(var c:mc.level.getEntitiesOfClass(CometRig.class,new net.minecraft.world.phys.AABB(start,end).inflate(14))){
            if(c.isRemoved()||c.chassis==null||mc.player.getVehicle()==c)continue;
            var chassis=c.chassis;
            var body=chassis.rendered(chassis.car.chassis().id(),partial);
            double distance=Double.POSITIVE_INFINITY;
            for(var box:SOLID)distance=Math.min(distance,hit(body,start,end,box));
            if(c.cycle()==0)distance=Math.min(distance,hit(body,start,end,new net.minecraft.world.phys.AABB(-.87,2.72,-12.1,.87,3.97,.2)));
            for(var door:chassis.doors)distance=Math.min(distance,hit(chassis.rendered(door.bodyB().id(),partial),start,end,
                    new net.minecraft.world.phys.AABB(-.065,-.73,-.47,.065,.73,.47)));
            for(var wheel:chassis.car.wheels()){
                var tire=chassis.rendered(wheel.body().id(),partial);
                var rotation=tire.rotation().conjugate();
                var a=rotation.rotate(ivf.forge.ForgeGeometry.physics(start).subtract(tire.position()));
                var b=rotation.rotate(ivf.forge.ForgeGeometry.physics(end).subtract(tire.position()));
                double fraction=tireHit(a.x(),a.y(),a.z(),b.x()-a.x(),b.y()-a.y(),b.z()-a.z());
                if(fraction<=1)distance=Math.min(distance,start.distanceTo(end)*fraction);
            }
            if(distance<best){
                best=distance;
                mc.hitResult=new net.minecraft.world.phys.EntityHitResult(c,start.add(end.subtract(start).normalize().scale(best)));
                mc.crosshairPickEntity=c;
            }
        }
    }

    private record Model(PoseStack pose,MultiBufferSource buffers,int light,double distanceSq,CometRig rig,float dt){
        ivf.physics.body.BodyState body(String id){
            return rig==null||rig.chassis==null?null:rig.chassis.rendered(id,dt);
        }
        void at(ivf.physics.body.BodyState state){
            var root=body(rig.chassis.car.chassis().id());
            var inv=root.rotation().conjugate();
            var pos=inv.rotate(state.position().subtract(root.position()));
            var q=inv.multiply(state.rotation());
            pose.translate(pos.x(),pos.y(),pos.z());
            pose.mulPose(new org.joml.Quaternionf((float)q.x(),(float)q.y(),(float)q.z(),(float)q.w()));
        }
        void doors(){
            for(int i=0;i<2;i++){
                var h=rig.chassis.doors.get(i).bodyB();
                pose.pushPose();at(body(h.id()));
                int side=i==0?-1:1;
                pose.translate(-side*1.58,-1.94,-2.83);
                draw(i==0?"doorLeft":"doorRight");
                draw(i==0?"doorGlassLeft":"doorGlassRight");
                pose.popPose();
            }
        }

        void draw(String part){draw(part,light);}
        void draw(String part,int illumination){
            // Do not feed a second translucent surface into Oculus in the local cab.
            if((part.equals("windows")||part.startsWith("doorGlass")) && rig!=null){
                var mc=net.minecraft.client.Minecraft.getInstance();
                if(mc.player!=null&&mc.player.getVehicle()==rig&&mc.options.getCameraType().isFirstPerson()
                    && !ivf.forge.client.BoardingClient.climbs(mc.player))return;
            }
            float[] data=parts.get(part);
            var out=buffers.getBuffer((part.equals("windows")||part.startsWith("doorGlass"))?Glass.PANE:RenderType.entityCutoutNoCull(part.startsWith("dash")?PANEL:BODY));
            var frame=pose.last();
            for(int i=0;i<data.length;i+=8){
                out.vertex(frame.pose(),data[i],data[i+1],data[i+2]).color(255,255,255,255)
                        .uv(data[i+3],data[i+4]).overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                        .uv2(illumination).normal(frame.normal(),data[i+5],data[i+6],data[i+7]).endVertex();
            }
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
                double r=(.46+layer*.155)*pulse;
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
                tint(ring(t,r,a),ring(t,s,b),ring(u,s,b),ring(u,r,a),color,255,glow);
            }
        }
        void shell(boolean heavy){draw(heavy?"aurora":"comet");}

        void wheel(double x,double z,float roll,float turn,double bounce){
            pose.pushPose();
            if(rig!=null&&rig.chassis!=null){
                int side=x<0?-1:1;
                var wheel=rig.chassis.car.wheels().stream().filter(w->w.definition().id().equals("wheel"+side+"_"+java.util.stream.IntStream.range(0,AXLES).filter(i->Math.abs(axle(i)-z)<.001).findFirst().orElse(0))).findFirst().orElseThrow();
                at(body(wheel.body().id()));
            }else{
            pose.translate(x,WHEEL+bounce,z);
            pose.mulPose(Axis.YP.rotationDegrees(turn));
            pose.mulPose(Axis.XP.rotation(roll));
            }
            if(x<0)pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.scale(1.13f,1.177f,1.177f);
            draw(distanceSq>900?"farwheel":"tire");
            if(distanceSq<324)draw("tread");
            pose.popPose();
        }

        void instrument(String name,double x,double y,double z,double angle,double scale,int illumination){
            pose.pushPose();
            pose.translate(x,y,z);
            pose.mulPose(Axis.ZP.rotationDegrees((float)angle));
            pose.scale((float)scale,(float)scale,(float)scale);
            draw(name,illumination);
            pose.popPose();
        }
        void needle(double x,double y,double fraction,double scale,int illumination){
            instrument("dashNeedle",x,y,2.788,-126+252*Mth.clamp(fraction,0,1),scale,illumination);
        }
        void toggle(CometCabin.Control c,double state){
            pose.pushPose();pose.translate(c.x,c.y,2.79);
            pose.mulPose(Axis.XP.rotationDegrees((float)(-33+66*state)));
            draw("dashToggle");
            pose.popPose();
        }
        void dashboard(){
            var d=CometCabin.instruments(rig);
            var root=rig.chassis==null?null:body(rig.chassis.car.chassis().id());
            d.sample(rig,root==null?ivf.physics.math.Vec3.ZERO:root.linearVelocity());
            int backlit=rig.engine()||rig.lights()?LightTexture.pack(Math.max(8,LightTexture.block(light)),LightTexture.sky(light)):light;
            draw("dashTrim");
            draw("dashPrint",backlit);
            needle(-.414,2.397,d.speed/120,1,backlit);
            needle(-.726,2.397,d.rpm/4000,1,backlit);
            needle(1.175,2.404,rig.litres()/295,.80,backlit);
            var key=CometCabin.Control.KEY;
            instrument("dashKey",key.x,key.y,2.79,-47+86*d.starter,1,light);
            toggle(CometCabin.Control.REVERSE,d.reverse);
            toggle(CometCabin.Control.RANGE,d.range);
            var selector=CometCabin.Control.SELECTOR;
            instrument("dashSelector",selector.x,selector.y,2.792,-53+53*d.selector,1,light);
            var brake=CometCabin.Control.BRAKE;
            instrument("dashPark",brake.x,brake.y,2.816-.026*d.brake,0,1,light);
            var horn=CometCabin.Control.HORN;
            instrument("dashHorn",horn.x,horn.y,2.791+.009*d.horn,0,1,light);
            if(rig.engine())instrument("dashGreen",horn.x,2.288,2.786,0,1,LightTexture.FULL_BRIGHT);
            if(rig.parking())instrument("dashRed",brake.x,2.288,2.786,0,1,LightTexture.FULL_BRIGHT);
            if(rig.lights())instrument(rig.highBeam()?"dashAmber":"dashGreen",selector.x,2.288,2.786,0,1,LightTexture.FULL_BRIGHT);
        }
        void truck(float roll,float steer,double bounce){
            draw("tractor");
            draw("hull");
            if(distanceSq<676)draw("trim");
            if(distanceSq<900){
                pose.pushPose();
                pose.translate(-.29,-.21,.28);
                draw("cab");
                if(distanceSq<144)dashboard();
                else {draw("dashTrim");draw("dashPrint");}
                pose.pushPose();
                pose.translate(-.57,2.324,2.621);
                pose.mulPose(Axis.XP.rotationDegrees(23));
                pose.mulPose(Axis.ZP.rotation((float)-rig.steeringWheel(dt)));
                draw("steer");
                pose.popPose();
                pose.popPose();
            }
            for(int side=-1;side<=1;side+=2)
                for(int j=0;j<AXLES;j++)wheel(side*1.306,axle(j),roll,j<2?steer*(1-.4f*j):0,bounce*(j%2==0?1:-1));
            if(rig!=null&&rig.lights()){
                for(int side:new int[]{-1,1}){
                    sprite(GLOW,new Vec3(side*1.267,1.269,4.145),.22,0xffefb4,105,0);
                    sprite(GLOW,new Vec3(side*.11,1.414,4.084),.16,0xfff6cf,95,0);
                    tint(new Vec3(side*1.267-.073,1.196,4.14),new Vec3(side*1.267+.073,1.196,4.14),
                         new Vec3(side*1.267+.073,1.342,4.14),new Vec3(side*1.267-.073,1.342,4.14),0xfff2c4,255,true);
                }
            }
            draw("windows");
            if(rig!=null&&rig.chassis!=null)doors();
        }

        void platform(double lift){
            for(int side=-1;side<=1;side+=2){
                for(int i=0;i<2;i++){
                    pose.pushPose();
                    pose.translate(side*1.329,1.305-.404*ease(lift*4),i==0?-3.348:-11.059);
                    draw("leg");
                    pose.popPose();
                }
            }
            pose.pushPose();
            pose.translate(0,height(lift),slide(lift));
            pose.mulPose(Axis.XP.rotationDegrees((float)(-90*lift)));
            draw("platform");
            draw("canister");
            pose.translate(.954,0,11.413);
            pose.mulPose(Axis.YP.rotationDegrees((float)capAngle(lift)));
            pose.translate(-.954,0,0);
            draw("cover");
            pose.popPose();
        }
    }
    @Override public void render(CometRig e,float yaw,float dt,PoseStack ps,MultiBufferSource b,int light){
        if(e.chassis!=null){
            var anchor=e.getPosition(dt);
            var cam=entityRenderDispatcher.camera.getPosition();
            ivf.forge.client.rope.TowRopeRenderer.draw(e,dt,null,null,ps,
                new ivf.physics.math.Vec3(anchor.x,anchor.y,anchor.z),new ivf.physics.math.Vec3(cam.x,cam.y,cam.z),b,light);
        }
        Model m=new Model(ps,b,light,entityRenderDispatcher.distanceToSqr(e),e,dt);
        float wheel=Mth.lerp(dt,e.oldRoll,e.roll);
        double bounce=.022*Math.sin(wheel*3)*Math.min(1,Math.abs(e.roll-e.oldRoll)*2);
        ps.pushPose();
        if(e.chassis!=null){
            var state=m.body(e.chassis.car.chassis().id());
            var q=state.rotation();
            var base=e.getPosition(dt);
            ps.translate(state.position().x()-base.x,state.position().y()-base.y,state.position().z()-base.z);
            ps.mulPose(new org.joml.Quaternionf((float)q.x(),(float)q.y(),(float)q.z(),(float)q.w()));
        }else ps.mulPose(Axis.YP.rotationDegrees(-yaw));
        m.truck(wheel,e.turn()*21,bounce);
        double n=e.animatedCycle(dt);
        double lift=n<0?ease(-n/RAISE):n<RAISE+FLASH?ease(n/RAISE):ease(1-Math.max(0,n-RAISE-FLASH-19)/(RESET-19));
        m.platform(lift);
        ps.popPose();
    }
    private static final class Flying extends EntityRenderer<CometFlight>{
        Flying(EntityRendererProvider.Context c){super(c);}
        @Override public ResourceLocation getTextureLocation(CometFlight f){return BODY;}
        @Override public void render(CometFlight e,float yaw,float dt,PoseStack ps,MultiBufferSource b,int light){
            if(e.mouth()==null)return;
            double time=e.age()-1+dt;
            Vec3 from=e.visual(e.getPosition(dt),time);
            Vec3 offset=from.subtract(e.getPosition(dt));
            double effect=ease((time-CometFlight.EXIT)/4);
            ps.pushPose();
            ps.translate(offset.x,offset.y,offset.z);
            ps.pushPose();ps.mulPose(Axis.YP.rotationDegrees(-yaw));
            ps.mulPose(Axis.XP.rotationDegrees((float)Mth.lerp(ease((time-CometFlight.EXIT)/16),-90,Mth.rotLerp(dt,e.xRotO,e.getXRot()))));
            Model m=new Model(ps,b,light,0,null,dt);m.shell(e.heavy());
            if(effect<=0){ps.popPose();ps.popPose();return;}
            double pulse=(1+.09*Math.sin((e.tickCount+dt)*3.11))*effect;
            m.tube(-2.2*pulse,-.82*pulse,.012,.345*pulse,0xff7123,true);
            m.tube(-.82*pulse,0,.345*pulse,.25*pulse,0xffdb73,true);
            m.tube(-.53*pulse,0,.37*pulse,.28*pulse,0xfffce4,true);
            m.halo(pulse);
            ps.popPose();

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
            if(time<CometFlight.EXIT+33){
                double age=(time-CometFlight.EXIT)/33;
                Vec3 start=e.mouth();
                if(start!=null)for(int i=0;i<9;i++){
                    double a=i*Math.PI*2/9;
                    Vec3 drift=new Vec3(Math.cos(a)*age*4.3,age*2.7+.13,Math.sin(a)*age*4.3);
                    m.sprite(HAZE,start.subtract(from).add(drift),(.55+age*1.95)*effect,0xf5ebd6,(int)(128*effect*(1-age)),i*1.72f);
                }
            }
            m.sprite(GLOW,exhaust.scale(.83),1.18*pulse,0xff9632,95,0);
            m.sprite(GLOW,exhaust.scale(.45),.73*pulse,0xffe6a4,149,0);
            m.sprite(GLOW,exhaust.scale(1.42),.71*pulse,0xff7c23,81,0);
            ps.popPose();
        }
    }
}
