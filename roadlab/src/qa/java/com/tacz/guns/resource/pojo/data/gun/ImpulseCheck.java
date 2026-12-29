package com.tacz.guns.resource.pojo.data.gun;

import java.nio.file.*;
import com.google.gson.Gson;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.apache.commons.math3.analysis.polynomials.PolynomialSplineFunction;
import minecrafttransportsimulator.entities.instances.RoadDynamics;

public final class ImpulseCheck {
    record Gun(String id,boolean primary,String ammo,int rpm,GunRecoilKeyFrame[] pitch,GunRecoilKeyFrame[] yaw) {}
    static String[] ids={"glock_17","hk_mp5a5","ak47","m4a1","m870","m95"};
    static String[] names={"Glock 17","MP5A5","АК-47","M4A1","M870","M95"};
    static Gun[] examples=new Gun[6];
    static int index;
    static float pitch,yaw;
    static int shots;
    static double elapsed;

    static void validate(){
        int n=0;
        try {
            Gun[] guns=new Gson().fromJson(Files.readString(Path.of("curves.json")),Gun[].class);
            for(Gun gun:guns){
                var family=ImpulseCurve.select(gun.ammo,gun.rpm);
                for(double roll:new double[]{0,.5,1}){
                    for(boolean y:new boolean[]{false,true}){
                        var frames=y?gun.yaw:gun.pitch;
                        if(frames==null || frames.length==0)continue;
                        var f=ImpulseCurve.curve(frames,1,family,y,roll);
                        var half=ImpulseCurve.curve(frames,.5f,family,y,roll);
                        var zero=ImpulseCurve.curve(frames,0,family,y,roll);
                        for(int t=0;t<=family.duration;t+=3){
                            if(!Double.isFinite(f.value(t)) || Math.abs(f.value(t)*.5-half.value(t))>.00001 || zero.value(t)!=0)
                                throw new AssertionError(gun.id);
                        }
                        if(f.value(0)!=0 || Math.abs(f.value(family.duration))>1.e-6)throw new AssertionError(gun.id);
                    }
                }
                n++;
                for(int i=0;i<ids.length;i++) if(gun.primary && ids[i].equals(gun.id))examples[i]=gun;
            }
        } catch(Exception e){throw new RuntimeException(e);}
        for(var g:examples)if(g==null)throw new AssertionError("missing example");
        System.out.println("RECOIL PASS "+n);
        for(int hits=0;hits<18;hits++){
            double previous=0;
            for(int speed=0;speed<120;speed++){
                var test=RoadDynamics.resolve(speed,10,55,hits);
                var older=RoadDynamics.resolve(speed,10,55,hits+1);
                if(test.chance()<previous || test.chance()>1 || older.chance()<test.chance() ||
                        speed<=4 && test.damage()>0 || test.wear()<0)throw new AssertionError(test);
                previous=test.chance();
            }
        }
        if(RoadDynamics.impulse(3,2,900)<=RoadDynamics.impulse(3,2,3300) || RoadDynamics.impulse(3,90,900)!=0 ||
                RoadDynamics.repair(RoadDynamics.repair(RoadDynamics.repair(120)))!=0) throw new AssertionError("physics");
        System.out.println("ROAD PASS 2160");
    }
    public static void update(Minecraft mc,int frame){
        if(frame==0)validate();
        index=frame/66;
        if(index>=6)return;
        Gun gun=examples[index];
        elapsed=(frame%66)*1000.0/30-465;
        int count=index==1?7:index==2||index==3?5:index==0?3:2;
        double period=(index==4||index==5)?840:index==0?395:60000./gun.rpm;
        pitch=0;yaw=0;shots=0;
        var family=ImpulseCurve.select(gun.ammo,gun.rpm);
        for(int i=0;i<count && elapsed>=i*period;i++){
            double dt=elapsed-i*period;
            if(i+1<count)dt=Math.min(dt,period);
            double roll=.5+.46*Math.sin(i*12.69+5.4*index+1.5);
            var p=ImpulseCurve.curve(gun.pitch,1,family,false,roll);
            var y=ImpulseCurve.curve(gun.yaw,1,family,true,roll);
            pitch+=p.isValidPoint(dt)?p.value(dt):0;
            yaw+=y!=null && y.isValidPoint(dt)?y.value(dt):0;
            shots++;
        }
        mc.player.setXRot(1.7f-pitch);mc.player.xRotO=1.7f-pitch;
        mc.player.setYRot(-7.3f-yaw);mc.player.yRotO=-7.3f-yaw;
    }
    public static void overlay(Minecraft mc){
        var g=new GuiGraphics(mc,mc.renderBuffers().bufferSource());
        int cx=g.guiWidth()/2,cy=g.guiHeight()/2;
        g.fill(cx-6,cy,cx+7,cy+1,0xF9FFF0DF);
        g.fill(cx,cy-6,cx+1,cy+7,0xF9FFF0DF);
        g.fill(cx,cy,cx+1,cy+1,0xFFE87C3D);
        g.fill(12,12,157,48,0xC3141D23);
        g.fill(12,12,14,48,0xFFEE9B42);
        g.drawString(mc.font,names[index],21,19,0xFFF4E8,true);
        g.drawString(mc.font,"Выстрелы   "+shots+"    "+String.format(java.util.Locale.ROOT,"%.2f°",pitch),21,33,0xEFF3FF,true);
        g.flush();
    }
}
