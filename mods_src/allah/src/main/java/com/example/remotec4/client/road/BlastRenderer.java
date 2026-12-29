package com.example.remotec4.client.road;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Random;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.BufferUtils;
import static org.lwjgl.opengl.GL32C.*;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;

final class BlastRenderer {
    private static int volume,streak,vao,depth,noise,w,h;
    private static boolean disabled;

    private static int shader(int type,String name) throws IOException {
        var file=new ResourceLocation("allah","shaders/road/"+name+".glsl");
        int shader=glCreateShader(type);
        try(var stream=Minecraft.getInstance().getResourceManager().open(file)){
            glShaderSource(shader,new String(stream.readAllBytes(),StandardCharsets.UTF_8));
            glCompileShader(shader);
            if(glGetShaderi(shader,GL_COMPILE_STATUS)==0)throw new IOException(name+" "+glGetShaderInfoLog(shader));
            return shader;
        }
    }
    private static int program(String vertex,String fragment) throws IOException {
        int p=glCreateProgram(),v=shader(GL_VERTEX_SHADER,vertex),f=shader(GL_FRAGMENT_SHADER,fragment);
        glAttachShader(p,v);glAttachShader(p,f);glLinkProgram(p);
        glDeleteShader(v);glDeleteShader(f);
        if(glGetProgrami(p,GL_LINK_STATUS)==0)throw new IOException(glGetProgramInfoLog(p));
        return p;
    }
    private static void init() throws IOException {
        vao=glGenVertexArrays();
        volume=program("volume","plume");
        streak=program("line","ember");
        noise=glGenTextures();
        depth=glGenTextures();
        var pixels=BufferUtils.createByteBuffer(64*64*64);
        Random random=new Random(6159);
        while(pixels.hasRemaining())pixels.put((byte)random.nextInt(256));
        pixels.flip();
        glBindTexture(GL_TEXTURE_3D,noise);
        glTexImage3D(GL_TEXTURE_3D,0,GL_R8,64,64,64,0,GL_RED,GL_UNSIGNED_BYTE,pixels);
        glTexParameteri(GL_TEXTURE_3D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_3D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
    }

    private static void flag(int option,boolean value){if(value)glEnable(option);else glDisable(option);}
    private static int loc(int program,String key){return glGetUniformLocation(program,key);}
    private static void number(String key,float v){glUniform1f(loc(volume,key),v);}
    private static void linePoint(int id,Vec3 p,Vec3 cam) {
        glUniform3f(id,(float)(p.x-cam.x),(float)(p.y-cam.y),(float)(p.z-cam.z));
    }

    // Snapshot only opaque scene depth, before the cloud pass, so high smoke
    // stays in front of distant sky geometry and behind solid buildings.
    static void capture(){
        if(disabled)return;
        int active=glGetInteger(GL_ACTIVE_TEXTURE);
        glActiveTexture(GL_TEXTURE0);
        int oldDepth=glGetInteger(GL_TEXTURE_BINDING_2D);
        glActiveTexture(GL_TEXTURE1);
        int oldNoise=glGetInteger(GL_TEXTURE_BINDING_3D);
        try{
            if(volume==0)init();
            glBindTexture(GL_TEXTURE_3D,noise);
            glActiveTexture(GL_TEXTURE0);
            glBindTexture(GL_TEXTURE_2D,depth);
            var win=Minecraft.getInstance().getWindow();
            if(w!=win.getWidth() || h!=win.getHeight()){
                w=win.getWidth(); h=win.getHeight();
                glTexImage2D(GL_TEXTURE_2D,0,GL_DEPTH_COMPONENT24,w,h,0,GL_DEPTH_COMPONENT,GL_FLOAT,0L);
                glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_NEAREST);
                glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_NEAREST);
            }
            glCopyTexSubImage2D(GL_TEXTURE_2D,0,0,0,0,0,w,h);
        }catch(Exception failure){
            disabled=true;
            com.mojang.logging.LogUtils.getLogger().error("Road depth capture unavailable",failure);
        }finally{
            glActiveTexture(GL_TEXTURE1);glBindTexture(GL_TEXTURE_3D,oldNoise);
            glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D,oldDepth);
            glActiveTexture(active);
        }
    }

    static void draw(RenderLevelStageEvent event, ArrayList<BlastScene.Cloud> clouds,double now) {
        if(disabled)return;
        int previous=glGetInteger(GL_CURRENT_PROGRAM),array=glGetInteger(GL_VERTEX_ARRAY_BINDING);
        int active=glGetInteger(GL_ACTIVE_TEXTURE);
        boolean blend=glIsEnabled(GL_BLEND),test=glIsEnabled(GL_DEPTH_TEST),cull=glIsEnabled(GL_CULL_FACE),write=glGetBoolean(GL_DEPTH_WRITEMASK);
        int sr=glGetInteger(GL_BLEND_SRC_RGB),dr=glGetInteger(GL_BLEND_DST_RGB);
        int sa=glGetInteger(GL_BLEND_SRC_ALPHA),da=glGetInteger(GL_BLEND_DST_ALPHA);
        glActiveTexture(GL_TEXTURE0);
        int oldDepth=glGetInteger(GL_TEXTURE_BINDING_2D);
        glActiveTexture(GL_TEXTURE1);
        int oldNoise=glGetInteger(GL_TEXTURE_BINDING_3D);
        try {
            if(volume==0||depth==0)return;
            glBindTexture(GL_TEXTURE_3D,noise);
            glActiveTexture(GL_TEXTURE0);
            glBindTexture(GL_TEXTURE_2D,depth);
            glBindVertexArray(vao);
            glDisable(GL_CULL_FACE);
            glDisable(GL_DEPTH_TEST);
            glDepthMask(false);
            glEnable(GL_BLEND);
            glBlendFuncSeparate(GL_ONE,GL_ONE_MINUS_SRC_ALPHA,GL_ZERO,GL_ONE);
            var view=new Matrix4f(event.getProjectionMatrix()).mul(event.getPoseStack().last().pose());
            Vec3 camera=event.getCamera().getPosition();
            glUseProgram(volume);
            glUniformMatrix4fv(loc(volume,"invView"),false,new Matrix4f(view).invert().get(new float[16]));
            glUniform1i(loc(volume,"field"),1);
            glUniform1i(loc(volume,"depthMap"),0);
            glUniform2f(loc(volume,"viewport"),w,h);
            var order=new ArrayList<>(clouds);
            order.sort(Comparator.comparingDouble(c->c.origin.distanceToSqr(camera)));
            int count=Math.min(8,order.size());
            for(int i=count-1;i>=0;i--){
                var c=order.get(i);
                Vec3 p=c.origin.subtract(camera);
                float t=c.age(now);
                double distance=p.length();
                if(distance>80 && t>7)continue;
                if(distance>38 && t>14)continue;
                if(t>5 && i>=4)continue;
                double r=c.scale*(t<.62?18:t<5.4?13:10+Math.sqrt(t));
                var projected=view.transform(new Vector4f((float)(p.x+c.scale*.41*t),(float)(p.y+c.scale*(t<5.4?2:1.6+1.48*Math.log1p(t*1.25)+.49*t)),(float)(p.z+c.scale*.13*t),1));
                if(projected.w<-r)continue;
                float px=0,py=0,bx=1,by=1;
                if(projected.w>r){
                    px=projected.x/projected.w; py=projected.y/projected.w;
                    float extent=(float)(r/(projected.w-r));
                    bx=extent*(Math.abs(px)+Math.abs(event.getProjectionMatrix().m00()));
                    by=extent*(Math.abs(py)+Math.abs(event.getProjectionMatrix().m11()));
                    if(Math.abs(px)>1+bx || Math.abs(py)>1+by)continue;
                }
                glUniform4f(loc(volume,"bounds"),px,py,bx,by);
                glUniform3f(loc(volume,"origin"),(float)p.x,(float)p.y,(float)p.z);
                number("age",t);number("scale",c.scale);number("floorY",c.ground);number("seed",c.seed);
                glUniform1i(loc(volume,"soil"),c.soil);
                glUniform1i(loc(volume,"layers"),distance>38||count>5?13:count>2?21:38);
                glDrawArrays(GL_TRIANGLE_STRIP,0,4);
            }
            glEnable(GL_DEPTH_TEST);
            glUseProgram(streak);
            glUniformMatrix4fv(loc(streak,"view"),false,view.get(new float[16]));
            glUniform2f(loc(streak,"viewport"),w,h);
            int head=loc(streak,"a"),tail=loc(streak,"b"),attr=loc(streak,"style");
            int remaining=640;
            for(var c:order){
                if(c.origin.distanceToSqr(camera)>52*52)continue;
                for(var s:c.shards){
                    if (remaining<=0)break;
                    for(int i=Math.min(s.tail.length-1,count>3?3:9);i>=1 && remaining>0;i--){
                        if(s.tail[i].equals(s.tail[i-1]))continue;
                        linePoint(head,s.tail[i-1],camera);linePoint(tail,s.tail[i],camera);
                        glUniform2f(attr,i,Math.min(1,(s.lifetime-c.age(now))*4));
                        glDrawArrays(GL_TRIANGLE_STRIP,0,4);
                        remaining--;
                    }
                }
            }
        } catch(Exception failure){
            disabled=true;
            com.mojang.logging.LogUtils.getLogger().error("Road volume unavailable",failure);
        } finally {
            glBindVertexArray(array);glUseProgram(previous);
            glActiveTexture(GL_TEXTURE1);glBindTexture(GL_TEXTURE_3D,oldNoise);
            glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D,oldDepth);
            glActiveTexture(active);
            glBlendFuncSeparate(sr,dr,sa,da);
            flag(GL_BLEND,blend);flag(GL_DEPTH_TEST,test);flag(GL_CULL_FACE,cull);
            glDepthMask(write);
        }
    }
}
