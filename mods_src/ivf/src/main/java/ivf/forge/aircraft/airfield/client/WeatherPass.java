package ivf.forge.aircraft.airfield.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.client.ForgeModelResources;
import ivf.forge.client.SurfaceClimate;
import ivf.forge.client.Rivulets;
import ivf.humvee.GlassWindows;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.LoggerFactory;
import static org.lwjgl.opengl.GL33C.*;

/** A depth-tested surface pass on the resolved scene. A separate top depth map
 * keeps snow off seats, wheel interiors and other surfaces below the roof. */
final class WeatherPass {
    private static final Map<Object,Buffer> cache=new IdentityHashMap<>();
    private static final Map<String,Integer> uniforms=new HashMap<>();
    private static final int SIZE=384, LIMIT=96*1024*1024;
    private static int program,scene,roof,fbo,width,height,bytes;
    private static long generation=-1;
    private static final float[] matrix=new float[16];
    static int vertices;
    private static Vec3 origin;
    private static Quat inverse;
    private static final Matrix4f model=new Matrix4f();

    private record Buffer(int vao,int vbo,int count) {
        void draw() {
            glBindVertexArray(vao);
            glDrawArrays(GL_TRIANGLES,0,count);
            vertices+=count;
        }
        void close(){glDeleteVertexArrays(vao);glDeleteBuffers(vbo);}
    }
    private record Part(Buffer buffer,Matrix4f transform,int texture) {}

    private record Sheet(Vec3 right,Vec3 up,double w,double h) {}
    private record PaneKey(UUID id,Object surface) {}
    private static final Map<Object,Sheet> sheets=new IdentityHashMap<>();
    private static final Map<PaneKey,Rivulets> trails=new LinkedHashMap<>(128,.75f,true);
    private static int trailTex,trailBytes;
    private static ByteBuffer staging;
    private static VehicleWeather.Snapshot current;
    private static void runoff(Object key,Quat rotation) {
        Sheet sheet=sheets.get(key);
        Vec3 u=rotation.rotate(sheet.right),v=rotation.rotate(sheet.up);
        var c=current.climate();
        double wet=0;
        for(var f:c.faces)wet=Math.max(wet,f.wet());
        glUniform2f(u("Span"),(float)sheet.w,(float)sheet.h);
        glUniform2f(u("Extent"),0,0);
        if(current.distance()>14*14 || wet<.005)return;
        var id=new PaneKey(current.entity().getUUID(),key);
        Rivulets field=trails.get(id);
        if(field==null) {
            field=new Rivulets(sheet.w,sheet.h,id.hashCode());
            trails.put(id,field);
            trailBytes+=field.width*field.height*2;
            while(trailBytes>16*1024*1024 || trails.size()>512) {
                var it=trails.values().iterator();
                var old=it.next();it.remove();
                trailBytes-=old.width*old.height*2;
            }
        }
        double time=(current.entity().level().getGameTime()+Minecraft.getInstance().getFrameTime())*.05;
        // On almost horizontal sloped panes even a light crosswind may reverse
        // drainage. Limit its tangential component while the vehicle is parked.
        Vec3 up=inverse.rotate(Vec3.Y);
        double slope=Math.hypot(u.dot(up),v.dot(up));
        double wind=c.airflowCoupling+(1-c.airflowCoupling)*Math.min(1,3*slope);
        Vec3 flow=c.flow.multiply(wind).subtract(up.multiply(.065*(1-wind)));
        field.advance(time,flow,u,v,wet);
        field.write(staging);
        glActiveTexture(GL_TEXTURE3);
        glTexSubImage2D(GL_TEXTURE_2D,0,0,0,field.width,field.height,GL_RED,GL_UNSIGNED_BYTE,staging);
        glActiveTexture(GL_TEXTURE2);
        glUniform2f(u("Extent"),field.width,field.height);
    }

    static void release() {
        sheets.clear();trails.clear();trailBytes=0;current=null;
        if(trailTex!=0)glDeleteTextures(trailTex);
        trailTex=0;
        if(staging!=null){MemoryUtil.memFree(staging);staging=null;}
        cache.values().forEach(Buffer::close);
        cache.clear(); lenses.clear(); uniforms.clear();bytes=0;
        if(program!=0)glDeleteProgram(program);
        if(scene!=0)glDeleteTextures(scene);
        if(roof!=0)glDeleteTextures(roof);
        if(fbo!=0)glDeleteFramebuffers(fbo);
        scene=roof=fbo=program=width=height=0;
    }
    private static int shader(int type,String ext) {
        String path="/assets/ivf/shaders/weather/surface."+ext;
        try(InputStream in=WeatherPass.class.getResourceAsStream(path)) {
            if(in==null)throw new IllegalStateException(path);
            int id=glCreateShader(type);
            glShaderSource(id,new String(in.readAllBytes(),StandardCharsets.UTF_8));
            glCompileShader(id);
            if(glGetShaderi(id,GL_COMPILE_STATUS)==0) {
                String error=glGetShaderInfoLog(id);glDeleteShader(id);
                throw new IllegalStateException(path+" "+error);
            }
            return id;
        }catch(IOException ex){throw new UncheckedIOException(ex);}
    }
    private static int texture(int filter) {
        int tex=glGenTextures();
        glBindTexture(GL_TEXTURE_2D,tex);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,filter);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,filter);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
        return tex;
    }
    private static void ensure(RenderTarget main) {
        long version=ForgeModelResources.get().generation();
        if(version!=generation) {release();generation=version;}
        if(program==0) {
            program=glCreateProgram();
            int v=shader(GL_VERTEX_SHADER,"vsh");
            glAttachShader(program,v); glDeleteShader(v);
            int f=shader(GL_FRAGMENT_SHADER,"fsh");
            glAttachShader(program,f); glDeleteShader(f);
            glLinkProgram(program);
            if(glGetProgrami(program,GL_LINK_STATUS)==0)throw new IllegalStateException(glGetProgramInfoLog(program));
            roof=texture(GL_NEAREST);
            glTexImage2D(GL_TEXTURE_2D,0,GL_DEPTH_COMPONENT24,SIZE,SIZE,0,GL_DEPTH_COMPONENT,GL_UNSIGNED_INT,0L);
            fbo=glGenFramebuffers();
            glBindFramebuffer(GL_FRAMEBUFFER,fbo);
            glFramebufferTexture2D(GL_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_TEXTURE_2D,roof,0);
            glDrawBuffer(GL_NONE);glReadBuffer(GL_NONE);
            if(glCheckFramebufferStatus(GL_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE)
                throw new IllegalStateException("IVF weather roof target incomplete");
            int side=Rivulets.LIMIT;
            staging=MemoryUtil.memAlloc(side*side);
            trailTex=texture(GL_LINEAR);
            glTexImage2D(GL_TEXTURE_2D,0,GL_R8,side,side,0,GL_RED,GL_UNSIGNED_BYTE,0L);
            scene=texture(GL_LINEAR);
            LoggerFactory.getLogger("ivf").info("IVF surface weather linked with depth, refraction and snow displacement");
        }
        glBindTexture(GL_TEXTURE_2D,scene);
        if(width!=main.width||height!=main.height) {
            width=main.width;height=main.height;
            glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,width,height,0,GL_RGBA,GL_UNSIGNED_BYTE,0L);
        }
    }

    private static int u(String name){return uniforms.computeIfAbsent(name,k->glGetUniformLocation(program,k));}
    private static void v(String name,Vec3 p){glUniform3f(u(name),(float)p.x(),(float)p.y(),(float)p.z());}
    private static void mat(String name,Matrix4f m){glUniformMatrix4fv(u(name),false,m.get(matrix));}
    private static Matrix4f transform(Matrix4f m,Vec3 p,Quat q,double scale) {
        return m.identity().translate((float)p.x(),(float)p.y(),(float)p.z())
            .rotate(new org.joml.Quaternionf((float)q.x(),(float)q.y(),(float)q.z(),(float)q.w())).scale((float)scale);
    }
    private static void vertex(FloatBuffer data,Vec3 p,Vec3 n,double x,double y) {
        data.put((float)p.x()).put((float)p.y()).put((float)p.z())
            .put((float)n.x()).put((float)n.y()).put((float)n.z()).put((float)x).put((float)y);
    }
    private static Buffer buffer(Object key,int count,java.util.function.Consumer<FloatBuffer> writer) {
        Buffer b=cache.get(key);
        if(b!=null)return b;
        if(count<3 || count>(LIMIT-bytes)/32)return null;
        FloatBuffer a=MemoryUtil.memAllocFloat(count*8);
        try {
            writer.accept(a);
            if(a.hasRemaining())throw new IllegalStateException("Incomplete weather geometry");
            int vao=glGenVertexArrays(),vbo=glGenBuffers();
            glBindVertexArray(vao); glBindBuffer(GL_ARRAY_BUFFER,vbo);
            glBufferData(GL_ARRAY_BUFFER,a.flip(),GL_STATIC_DRAW);
            for(int i=0;i<3;i++) {
                glEnableVertexAttribArray(i);
                glVertexAttribPointer(i,i==2?2:3,GL_FLOAT,false,32,i*12L);
            }
            b=new Buffer(vao,vbo,count);
            cache.put(key,b);bytes+=32*count;
            return b;
        } finally {MemoryUtil.memFree(a);}
    }

    // Dimensions in metres, with Y along the blade. Keep the hub and rubber
    // thickness independent of the screen width, including split windshields.
    static float driverSweep;
    private static final Object BLADE=new Object();
    static boolean hasWipers(GlassWindows.Window w) {
        // Narrow wraparound quarter windows (UAZ-452) are classified as front too.
        return w.side()==ivf.humvee.GlassPanes.FRONT && w.halfWidth()>=.2;
    }
    private record Wipers(int count,double lane,double reach,double limit) {
        static Wipers fit(GlassWindows.Window w) {
            double width=w.halfWidth()*2;
            int count=Math.abs(w.centre().x())<.2 && width>1.16?2:1;
            double lane=width/count;
            double reach=Math.min(w.halfHeight()*1.97,lane*.478);
            return new Wipers(count,lane,reach,Math.acos(Math.min(.27,.036/reach)));
        }
        void uniform() {
            glUniform4f(u("Wipers"),count,(float)lane,(float)reach,(float)limit);
        }
    }
    private static void box(FloatBuffer data,double half,double start,double end,double back,double front,double tone) {
        Vec3[] p=new Vec3[8];
        for(int i=0;i<8;i++)p[i]=new Vec3((i&1)==0?-half:half,(i&2)==0?start:end,(i&4)==0?back:front);
        for(int[] face:new int[][]{{0,2,3,1},{4,5,7,6},{0,1,5,4},{2,6,7,3},{0,4,6,2},{1,3,7,5}}){
            Vec3 n=p[face[1]].subtract(p[face[0]]).cross(p[face[2]].subtract(p[face[0]])).normalized();
            for(int i:new int[]{0,1,2,0,2,3})vertex(data,p[face[i]],n,tone,0);
        }
    }
    private static void wipers(VehicleWeather.Snapshot s,float cycle) {
        if(!(s.entity() instanceof ivf.forge.vehicle.HumveeEntity car) || s.distance()>24*24)return;
        if(Minecraft.getInstance().player.getVehicle()==car)driverSweep=cycle;
        Buffer blade=buffer(BLADE,36*10,a->{
            box(a,.0050,.155,1,.006,.014,.050); // wiping edge
            box(a,.0080,.16,.996,.014,.022,.167);
            box(a,.0090,.28,.84,.019,.023,.228);
            box(a,.0090,.15,.187,.008,.024,.072);
            box(a,.0090,.967,1,.008,.024,.072);
            box(a,.0060,.26,.89,.022,.027,.165);
            box(a,.0110,.51,.627,.022,.039,.096); // hinge
            box(a,.0070,0,.59,.039,.049,.205);
            box(a,.0110,.025,.22,.036,.053,.128);
            box(a,.0185,-.05,.088,.004,.060,.164); // spindle
        });
        if(blade==null)return;
        glUniform1i(u("Mode"),6);
        glDisable(GL_BLEND);glDepthMask(true);
        try {
            for(var w:GlassWindows.of(car.variant())) {
                if(!hasWipers(w) || car.damageState().glass().out(w.index()))continue;
                Wipers rig=Wipers.fit(w);
                Vec3 x=w.right(),y=w.up(),z=w.normal();
                double angle=-rig.limit*Math.cos(2*Math.PI*cycle);
                for(int i=0;i<rig.count;i++) {
                    Vec3 p=w.at((i+.5)*rig.lane-w.halfWidth(),-w.halfHeight()-.009);
                    model.set((float)x.x(),(float)x.y(),(float)x.z(),0f,
                              (float)y.x(),(float)y.y(),(float)y.z(),0f,
                              (float)z.x(),(float)z.y(),(float)z.z(),0f,
                              (float)p.x(),(float)p.y(),(float)p.z(),1f)
                        .rotateZ((float)-angle).scale(1f,(float)rig.reach,1f);
                    mat("Model",model);
                    blade.draw();
                }
            }
        } finally {glDepthMask(false);glEnable(GL_BLEND);}
    }

    static void window(GlassWindows.Window w,BodyState body,Vec3 pivot,boolean front) {
        double[] xy=w.corners();
        Buffer b=buffer(w,3*(xy.length/2-2),a->{
            sheets.put(w,new Sheet(w.right(),w.up(),2*w.halfWidth(),2*w.halfHeight()));
            for(int i=1;i<xy.length/2-1;i++) for(int k:new int[]{0,i,i+1}) {
                double x=xy[2*k],y=xy[2*k+1];
                vertex(a,w.at(x,y).add(w.normal().multiply(0.005)),w.normal(),0.5+x/(2*w.halfWidth()),0.5+y/(2*w.halfHeight()));
            }
        });
        if(b==null)return;
        Vec3 p=body.worldPoint(pivot.multiply(-1));
        mat("Model",transform(model,inverse.rotate(p.subtract(origin)),inverse.multiply(body.rotation()),1));
        runoff(w,inverse.multiply(body.rotation()));
        if(front)Wipers.fit(w).uniform();
        glUniform1i(u("Mode"),front?3:2);
        b.draw();
    }

    static void pane(CockpitGlazing.Pane pane,BodyState root,RenderAssembly.LocalPose pose) {
        Buffer b=buffer(pane,pane.runs.size()*6,a->{
            Vec3 n=pane.normal;
            Vec3 right=(Math.abs(n.y())>0.94?Vec3.Z:Vec3.Y).cross(n).normalized();
            Vec3 up=n.cross(right);
            double w=0.01,h=0.01;
            for(var c:pane.runs)for(Vec3 p:new Vec3[]{c.a(),c.b(),c.c(),c.d()}) {
                Vec3 d=p.subtract(pane.middle);
                w=Math.max(w,Math.abs(d.dot(right)));
                h=Math.max(h,Math.abs(d.dot(up)));
            }
            sheets.put(pane,new Sheet(right,up,2*w,2*h));
            for(var c:pane.runs)for(Vec3 p:new Vec3[]{c.a(),c.b(),c.c(),c.a(),c.c(),c.d()}) {
                Vec3 d=p.subtract(pane.middle);
                vertex(a,p,n,0.5+0.5*d.dot(right)/w,0.5+0.5*d.dot(up)/h);
            }
        });
        if(b==null)return;
        mat("Model",pose==null?model.identity():transform(model,pose.offset(),pose.rotation(),1));
        runoff(pane,pose==null?Quat.IDENTITY:pose.rotation());
        glUniform1i(u("Mode"),4);
        b.draw();
    }

    private static List<Part> body(VehicleWeather.Snapshot s) {
        List<Part> parts=new ArrayList<>();
        var manager=Minecraft.getInstance().getTextureManager();
        for(var draw:s.draws()) {
            var binding=draw.binding();
            var material=binding.material();
            if(material.pass()==RenderAssembly.Pass.TRANSLUCENT || material.emissive())continue;
            ObjModel.Mesh mesh=binding.model().meshes().get(binding.mesh());
            if("glass".equals(mesh.material()) || "hud".equals(mesh.material()))continue;
            if(mesh.vertices().size()<3)continue;
            Buffer buf=buffer(mesh,mesh.vertices().size(),a->{
                for(var t:mesh.vertices())vertex(a,t.position(),t.normal(),t.u(),t.v());
            });
            if(buf==null)continue;
            int tex=manager.getTexture(new ResourceLocation(material.texture())).getId();
            Matrix4f m=transform(new Matrix4f(),inverse.rotate(draw.position().subtract(origin)),inverse.multiply(draw.rotation()),binding.scale());
            parts.add(new Part(buf,m,tex));
        }
        return parts;
    }

    private static void draw(List<Part> parts,int mode) {
        glUniform1i(u("Mode"),mode);
        int last=-1;
        for(var part:parts) {
            if(part.texture!=last){glBindTexture(GL_TEXTURE_2D,part.texture);last=part.texture;}
            mat("Model",part.transform);
            part.buffer.draw();
        }
    }
    private static final Object SPRITE=new Object();
    private static final Map<ObjModel.Mesh,List<Vec3>> lenses=new IdentityHashMap<>();
    private static List<Vec3> centers(ObjModel.Mesh mesh) {
        List<Vec3> groups=new ArrayList<>();
        List<Integer> counts=new ArrayList<>();
        for(var vertex:mesh.vertices()) {
            Vec3 p=vertex.position();
            int i=0;
            while(i<groups.size() && groups.get(i).subtract(p).lengthSquared()>.49)i++;
            if(i==groups.size()) {groups.add(p);counts.add(1);}
            else {
                int n=counts.get(i)+1;
                counts.set(i,n);
                groups.set(i,groups.get(i).lerp(p,1.0/n));
            }
        }
        return groups;
    }

    private static void glow(Vec3 eye, Vec3 point,double size,float r,float g,float b,double strength) {
        if(strength<.001 || eye.subtract(point).lengthSquared()<.12)return;
        var sprite=buffer(SPRITE,6,a->{
            for(int i:new int[]{0,1,3,0,3,2}) {
                int u=i&1,v=i>>1;
                vertex(a,new Vec3(2*u-1,2*v-1,0),Vec3.Z,u,v);
            }
        });
        if(sprite==null)return;
        Vec3 toEye=eye.subtract(point).normalized();
        Vec3 at=point.add(toEye.multiply(.042));
        model.identity().translate((float)at.x(),(float)at.y(),(float)at.z())
            .rotateTowards((float)toEye.x(),(float)toEye.y(),(float)toEye.z(),
                0,Math.abs(toEye.y())<.99?1:0,Math.abs(toEye.y())<.99?0:1).scale((float)size);
        mat("Model",model);
        float intensity=(float)Math.min(.28,strength);
        glUniform4f(u("Flare"),r*intensity,g*intensity,b*intensity,1);
        sprite.draw();
    }

    private static void lights(VehicleWeather.Snapshot s,Vec3 eye,float daylight) {
        var c=s.climate();
        double spray=c.faces[1].wet()+c.faces[1].cover()*.6;
        double strength=(.035+.072*spray)*(.28+1.30*(1-daylight));
        glUniform1i(u("Mode"),5);
        // Screen blend against the resolved scene. A white pixel gains no energy.
        glBlendFuncSeparate(GL_ONE_MINUS_DST_COLOR,GL_ONE,GL_ZERO,GL_ONE);
        if(s.entity() instanceof ivf.forge.vehicle.HumveeEntity car && car.lightMode().on()) {
            for(var lamp:ivf.humvee.light.LampLayout.lamps(car.variant())) {
                var kind=lamp.kind();
                double radius=switch(kind) {case HEAD->.92;case TAIL->.45;case MARKER->.32;default->0;};
                if(radius==0)continue;
                Vec3 toward=eye.subtract(lamp.center());
                double facing=lamp.normal().dot(toward)/Math.max(.001,toward.length());
                if(facing>0)glow(eye,lamp.center(),radius,kind.red,kind.green,kind.blue,strength*facing);
            }
        }
        if(s.entity() instanceof AircraftEntity) {
            for(var draw:s.draws()) {
                var binding=draw.binding();
                var mesh=binding.model().meshes().get(binding.mesh());
                boolean f16=mesh.name().equals("lights") && s.entity() instanceof ivf.forge.aircraft.f16.F16Entity;
                if(!f16 && !(binding.material().emissive() && mesh.name().startsWith("light#")))continue;
                for(Vec3 center:lenses.computeIfAbsent(mesh,WeatherPass::centers)) {
                    Vec3 p=inverse.rotate(draw.point(center).subtract(origin));
                    boolean red=mesh.name().equals("light#beacon") || f16 && p.x()>.7;
                    boolean green=f16 && p.x()<-.7;
                    glow(eye,p,.52,green?.15f:1,red?.13f:1,green||red?.12f:.91f,
                        strength*(f16?c.vibration:1)*1.6);
                }
            }
        }
        glBlendFuncSeparate(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA,GL_ZERO,GL_ONE);
    }

    private static void vehicle(VehicleWeather.Snapshot s,Vec3 eye,Matrix4f vp,double sun,float brightness) {
        origin=s.root().position();inverse=s.root().rotation().conjugate();
        var c=s.climate();
        Matrix4f local=transform(new Matrix4f(),origin.subtract(eye),s.root().rotation(),1);
        mat("MVP",new Matrix4f(vp).mul(local));
        v("Eye",inverse.rotate(eye.subtract(origin)));
        v("Up",inverse.rotate(Vec3.Y));
        v("Sun",inverse.rotate(new Vec3(-Math.sin(sun),Math.cos(sun),0)));
        v("Drift",c.drift.add(c.flow.multiply(s.interpolation())));
        v("Flow",c.flow);
        glUniform3f(u("Motion"),(float)((s.entity().level().getGameTime()+Minecraft.getInstance().getFrameTime())*0.05),
            (float)c.vibration,(float)Math.min(1,c.flow.length()));
        v("Cabin",VehicleWeather.cabin(s.entity()));
        float cycle=c.wiper==0?0:(float)((c.wiper+c.sweepRate*s.interpolation())%1);
        glUniform4f(u("Climate"),(float)c.fog,cycle,brightness,(float)Math.max(c.motor,c.lamps));
        if(!c.visible()){
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER,Minecraft.getInstance().getMainRenderTarget().frameBufferId);
            glViewport(0,0,width,height);
            wipers(s,cycle);
            return;
        }
        var parts=body(s);
        if(parts.isEmpty())return;
        glUniform1f(u("Radius"),s.entity() instanceof AircraftEntity?16f:7f);
        float[] faces=new float[18];
        for(int i=0;i<6;i++) {
            var f=c.faces[i];
            faces[i*3]=(float)f.wet(); faces[i*3+1]=(float)f.cover(); faces[i*3+2]=(float)f.glaze();
        }
        glUniform3fv(u("Films[0]"),faces);
        glUniform3f(u("Warm"),(float)c.heated.wet(),(float)c.heated.cover(),(float)c.heated.glaze());
        int count=0;
        float[] zones=new float[16*4];
        for(var hot:VehicleWeather.heat(s)) {
            if(hot.power()<0.005 || count==16)continue;
            int k=count++*4;
            zones[k]=(float)hot.point().x();zones[k+1]=(float)hot.point().y();zones[k+2]=(float)hot.point().z();
            zones[k+3]=(float)(hot.radius()*Math.sqrt(hot.power()));
        }
        glUniform1i(u("Heaters"),count);
        glUniform4fv(u("Zones[0]"),zones);
        glActiveTexture(GL_TEXTURE1);glBindTexture(GL_TEXTURE_2D,0);
        glActiveTexture(GL_TEXTURE2);
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER,fbo);
        glViewport(0,0,SIZE,SIZE);
        glDepthMask(true);glDisable(GL_BLEND);glClear(GL_DEPTH_BUFFER_BIT);
        draw(parts,0);
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER,Minecraft.getInstance().getMainRenderTarget().frameBufferId);
        glViewport(0,0,width,height);
        glActiveTexture(GL_TEXTURE1);glBindTexture(GL_TEXTURE_2D,roof);
        glActiveTexture(GL_TEXTURE2);
        glDepthMask(false);glEnable(GL_BLEND);
        draw(parts,1);
        current=s;
        try {VehicleWeather.glass(s);} finally {current=null;}
        lights(s,inverse.rotate(eye.subtract(origin)),brightness);
        wipers(s,cycle);
    }

    private static void enable(int cap,boolean active){if(active)glEnable(cap);else glDisable(cap);}
    static void render(List<VehicleWeather.Snapshot> batch,Vec3 eye,Matrix4f vp,float partial) {
        Minecraft mc=Minecraft.getInstance();
        RenderTarget main=mc.getMainRenderTarget();
        int oldRead=glGetInteger(GL_READ_FRAMEBUFFER_BINDING),oldDraw=glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING);
        int oldProgram=glGetInteger(GL_CURRENT_PROGRAM),array=glGetInteger(GL_VERTEX_ARRAY_BINDING);
        int oldBuffer=glGetInteger(GL_ARRAY_BUFFER_BINDING),oldUnit=glGetInteger(GL_ACTIVE_TEXTURE);
        int unpack=glGetInteger(GL_PIXEL_UNPACK_BUFFER_BINDING);
        boolean depth=glIsEnabled(GL_DEPTH_TEST),mask=glGetBoolean(GL_DEPTH_WRITEMASK),cull=glIsEnabled(GL_CULL_FACE);
        boolean blend=glIsEnabled(GL_BLEND),scissor=glIsEnabled(GL_SCISSOR_TEST);
        int func=glGetInteger(GL_DEPTH_FUNC);
        int sr=glGetInteger(GL_BLEND_SRC_RGB),dr=glGetInteger(GL_BLEND_DST_RGB);
        int sa=glGetInteger(GL_BLEND_SRC_ALPHA),da=glGetInteger(GL_BLEND_DST_ALPHA);
        int[] viewport=new int[4],textures=new int[4],samplers=new int[4];
        int row=glGetInteger(GL_UNPACK_ROW_LENGTH),skipX=glGetInteger(GL_UNPACK_SKIP_PIXELS),skipY=glGetInteger(GL_UNPACK_SKIP_ROWS);
        glGetIntegerv(GL_VIEWPORT,viewport);
        for(int i=0;i<textures.length;i++) {
            glActiveTexture(GL_TEXTURE0+i);
            textures[i]=glGetInteger(GL_TEXTURE_BINDING_2D);
            samplers[i]=glGetInteger(GL_SAMPLER_BINDING);glBindSampler(i,0);
        }
        try {
            vertices=0;
            glActiveTexture(GL_TEXTURE0);
            glBindBuffer(GL_PIXEL_UNPACK_BUFFER,0);
            glPixelStorei(GL_UNPACK_ROW_LENGTH,0);
            glPixelStorei(GL_UNPACK_SKIP_PIXELS,0);glPixelStorei(GL_UNPACK_SKIP_ROWS,0);
            ensure(main);
            glBindFramebuffer(GL_READ_FRAMEBUFFER,main.frameBufferId);
            glCopyTexSubImage2D(GL_TEXTURE_2D,0,0,0,0,0,width,height);
            glUseProgram(program);
            glActiveTexture(GL_TEXTURE3);glBindTexture(GL_TEXTURE_2D,trailTex);
            glUniform1i(u("Trails"),3);
            glUniform1i(u("Scene"),0);glUniform1i(u("Roof"),1);glUniform1i(u("Atlas"),2);
            glDisable(GL_CULL_FACE);glDisable(GL_SCISSOR_TEST);
            glEnable(GL_DEPTH_TEST);glDepthFunc(GL_LEQUAL);
            glBlendFuncSeparate(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA,GL_ZERO,GL_ONE);
            double angle=mc.level.getSunAngle(partial);
            float brightness=mc.level.getSkyDarken(partial);
            for(int i=batch.size()-1;i>=0;i--)vehicle(batch.get(i),eye,vp,angle,brightness);
        } finally {
            glBindFramebuffer(GL_READ_FRAMEBUFFER,oldRead);glBindFramebuffer(GL_DRAW_FRAMEBUFFER,oldDraw);
            glViewport(viewport[0],viewport[1],viewport[2],viewport[3]);
            glUseProgram(oldProgram);
            glBindVertexArray(array);glBindBuffer(GL_ARRAY_BUFFER,oldBuffer);
            glBindBuffer(GL_PIXEL_UNPACK_BUFFER,unpack);
            glPixelStorei(GL_UNPACK_ROW_LENGTH,row);
            glPixelStorei(GL_UNPACK_SKIP_PIXELS,skipX);glPixelStorei(GL_UNPACK_SKIP_ROWS,skipY);
            for(int i=0;i<textures.length;i++) {
                glActiveTexture(GL_TEXTURE0+i);glBindTexture(GL_TEXTURE_2D,textures[i]);glBindSampler(i,samplers[i]);
            }
            glActiveTexture(oldUnit);
            enable(GL_SCISSOR_TEST,scissor);enable(GL_CULL_FACE,cull);
            glDepthMask(mask);glDepthFunc(func);enable(GL_DEPTH_TEST,depth);
            glBlendFuncSeparate(sr,dr,sa,da);enable(GL_BLEND,blend);
        }
    }
}
