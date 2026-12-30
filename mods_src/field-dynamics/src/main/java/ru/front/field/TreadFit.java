package ru.front.field;

import ivf.physics.math.*;
import ivf.physics.tracks.QmpTread;
import java.util.Arrays;

/**
 * Collision envelope for interpolated links. The server drives the physical chain.
 * Both shoes sharing a pin have one displacement. Only the lower run is projected.
 * Corrections move in world up so they cannot push a banked vehicle sideways.
 */
public final class TreadFit {
    private static final QmpTread.Pose ID=new QmpTread.Pose(Vec3.ZERO,Quat.IDENTITY);
    private final int n;
    private final double[] dy;
    private final boolean[] lower;
    private final Vec3[] centres,normals,tangents,cross;
    private final QmpTread.Pose[] corrections;
    private TrackSurface ground;
    private double halfLength,halfThickness;
    private boolean lift;
    public TreadFit(int count){
        n=count;
        dy=new double[n];
        lower=new boolean[n];
        centres=new Vec3[n];cross=new Vec3[n];
        tangents=new Vec3[n];normals=new Vec3[n];
        corrections=new QmpTread.Pose[n];
    }
    public void begin(){
        lift=false;
        Arrays.fill(lower,false);
        Arrays.fill(dy,0);
        Arrays.fill(corrections,ID);
    }

    // Local +Z points towards the next pad on a physical chain; on QMP it is -Z.
    public void contact(int i,TrackSurface terrain,Vec3 p,Quat rot,double halfWidth,
                        double halfThickness,double halfLength,int sign){
        Vec3 normal=rot.rotate(Vec3.Y);
        if(sign>0&&normal.y()>-.18)return;
        ground=terrain;
        this.halfThickness=halfThickness;
        this.halfLength=halfLength;
        lower[i]=true;
        centres[i]=p;cross[i]=rot.rotate(Vec3.X).multiply(halfWidth);
        normals[i]=normal;tangents[i]=rot.rotate(Vec3.Z);
        double h=clearance(i,0,0);
        if(h>0){
            lift=true;
            int next=(i+1)%n;
            dy[i]=Math.max(dy[i],h);dy[next]=Math.max(dy[next],h);
        }
    }
    private double clearance(int i,double offset,double angle){
        Vec3 p=centres[i],w=cross[i],axis=normals[i],forward=tangents[i];
        double c=Math.cos(angle),s=Math.sin(angle);
        double nx=axis.x()*c+forward.x()*s;
        double ny=axis.y()*c+forward.y()*s;
        double nz=axis.z()*c+forward.z()*s;
        double bottom=ny>0?-halfThickness:halfThickness;
        double h=ground.sole(p.x()+bottom*nx,p.y()+offset+bottom*ny,p.z()+bottom*nz,w.x(),w.y(),w.z(),
            halfLength*(forward.x()*c-axis.x()*s),halfLength*(forward.y()*c-axis.y()*s),halfLength*(forward.z()*c-axis.z()*s),.47,.10);
        // Keep the central vertical projection too, including a sloped face just
        // reaching the lip with its side wall first.
        double mid=ground.height(p.x(),p.z(),p.y()+.46,p.y()-.11)-p.y()-offset+Math.abs(ny)*halfThickness;
        return Math.max(h,mid)+.005;
    }
    private double bend(int i,double change,double pitch){
        return Math.atan2(-change*normals[i].y(),pitch+change*tangents[i].y());
    }
    public void solve(double pitch,int sign){
        if(!lift)return;
        double slope=pitch*.295;
        // Rechecking matters: lifting a shared pin also changes the angle and
        // therefore the horizontal footprint of its neighbour at a sharp edge.
        for(int pass=0;pass<4;pass++){
            for(int dir=-1;dir<=1;dir+=2){
                int a=0;
                for(int j=0;j<2*n;j++){
                    int b=(a+dir+n)%n;
                    if(lower[dir==1?a:b])dy[b]=Math.max(dy[b],dy[a]-slope);
                    a=b;
                }
            }
            if(pass==3)break;
            boolean again=false;
            for(int i=0;i<n;i++)if(lower[i]){
                int next=i+1==n?0:i+1;
                double off=.5*(dy[i]+dy[next]);
                if(off<1e-6)continue;
                double angle=bend(i,(dy[next]-dy[i])*sign,pitch);
                if(Math.abs(angle)<1e-6)continue;
                double add=clearance(i,off,angle);
                if(add>.0002){
                    dy[i]+=add;dy[next]+=add;again=true;
                }
            }
            if(!again)break;
        }
        for(int i=0;i<n;i++){
            int next=i+1==n?0:i+1;
            double offset=.5*(dy[i]+dy[next]);
            if(!lower[i]||offset<1e-6)continue;
            double angle=bend(i,(dy[next]-dy[i])*sign,pitch);
            corrections[i]=new QmpTread.Pose(new Vec3(0,offset,0),Quat.axisAngle(Vec3.X,angle));
        }
    }
    public QmpTread.Pose offset(int i){return corrections[i];}
}
