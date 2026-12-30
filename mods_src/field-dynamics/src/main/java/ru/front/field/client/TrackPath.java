package ru.front.field.client;

import java.util.ArrayList;
import java.util.List;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.PartGroundDevice;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import ru.front.field.TrackSurface;
import ru.front.field.physics.TreadFlex;

/**
 * Модель MTS выдаёт точки [y,z,угол] в координатах узла на танке.
 * Нижняя ветвь считывает коллизию под конкретным бортом, верхняя остаётся штатной.
 * Кэш принадлежит объекту рендера MTS. Его неизменённый маршрут не мутирует.
 */
public final class TrackPath {
    private List<Double[]> source;
    private final List<Double[]> out=new ArrayList<>();
    private double[] y,z,angle,d,previous,contact,weight;
    private long tick=Long.MIN_VALUE;
    private PartGroundDevice active;
    private ClientLevel worldLevel;
    private TrackSurface ground;
    private void prepare(List<Double[]> path,PartGroundDevice tread){
        int n=path.size();
        source=path;active=tread;out.clear();tick=Long.MIN_VALUE;
        y=new double[n];z=new double[n];angle=new double[n];
        d=new double[n];previous=new double[n];contact=new double[n];weight=new double[n];
        double lo=Double.POSITIVE_INFINITY,hi=Double.NEGATIVE_INFINITY;
        for(int i=0;i<n;i++){
            var p=path.get(i);y[i]=p[0];z[i]=p[1];angle[i]=p[2];
            lo=Math.min(lo,y[i]);hi=Math.max(hi,y[i]);out.add(p.clone());
        }
        for(int i=0;i<n;i++)weight[i]=TreadFlex.influence(hi,lo,y[i]);
    }
    public List<Double[]> path(List<Double[]> path,PartGroundDevice t,float partial){
        if(path==null||path.size()<5||t==null||t.vehicleOn==null||t.isSpare||!t.isValid||!t.world.isClient())return path;
        Minecraft mc=Minecraft.getInstance();var level=mc.level;var camera=mc.getCameraEntity();
        if(level==null||camera==null||camera.distanceToSqr(t.position.x,t.position.y,t.position.z)>72*72)return path;
        if(path!=source||t!=active||path.size()!=out.size())prepare(path,t);
        if(worldLevel!=level){worldLevel=level;ground=new TrackSurface(level);tick=Long.MIN_VALUE;}
        long now=level.getGameTime();
        double sy=Math.max(.01,Math.abs(t.entityOn.scale.y)),sz=Math.max(.01,Math.abs(t.entityOn.scale.z));
        int n=y.length;
        if(tick!=now){
            boolean snap=tick==Long.MIN_VALUE||now<tick||now-tick>3;tick=now;
            System.arraycopy(d,0,previous,0,n);
            boolean nested=t.entityOn instanceof APart;
            Point3D world=new Point3D();
            Point3D up=new Point3D(0,1,0).rotate(t.orientation);
            if(up.y<.58){tick=Long.MIN_VALUE;return path;}
            Point3D cross=new Point3D(Math.min(.67,Math.max(.09,.48*t.getWidth())),0,0).rotate(t.orientation);
            Point3D along=new Point3D(0,0,1).rotate(t.orientation);
            for(int i=0;i<n;i++){
                contact[i]=0;
                if(weight[i]<=0)continue;
                world.set(0,y[i]*sy-(nested?0:t.localOffset.y),z[i]*sz-(nested?0:t.localOffset.z)).rotate(t.orientation).add(t.position);
                double reach=Math.min(.18,Math.abs(z[(i+1)%n]-z[(i+n-1)%n])*.245*sz);
                double top=ground.support(world.x,world.y,world.z,cross.x,cross.y,cross.z,
                                          along.x*reach,along.y*reach,along.z*reach,1.055,.49);
                if(Double.isFinite(top)){
                    contact[i]=(top-world.y+.05)/up.y;
                }else if(t.vehicleOn.groundDeviceCollective!=null&&
                        !t.vehicleOn.groundDeviceCollective.groundedGroundDevices.isEmpty())contact[i]=-.14;
            }
            TreadFlex.solve(y,z,contact,d,weight,snap);
            if(snap)System.arraycopy(d,0,previous,0,n);
            else for(int i=0;i<n;i++)if(d[i]>previous[i]&&contact[i]>0)previous[i]=d[i];
        }
        double f=Math.min(1,Math.max(0,partial));
        for(int i=0;i<n;i++){
            if(weight[i]<=0)continue;
            int a=(i+n-1)%n,b=(i+1)%n;
            double mid=previous[i]+(d[i]-previous[i])*f;
            double left=previous[a]+(d[a]-previous[a])*f,right=previous[b]+(d[b]-previous[b])*f;
            var point=out.get(i);
            point[0]=y[i]+mid/sy;
            point[2]=angle[i]+weight[i]*TreadFlex.tilt(left,right,(z[b]-z[a])*sz);
        }
        return out;
    }
}
