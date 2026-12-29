package minecrafttransportsimulator.rendering;

import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.entities.components.AEntityD_Definable;
import java.util.WeakHashMap;

/** One continuous lower-run envelope for the belt and every axle on a side.
 * Slopes propagate into the adjacent links before the roller touches a corner. */
final class RoadContactProfile {
    private static final WeakHashMap<AEntityD_Definable<?>,RoadContactProfile[]> cache=new WeakHashMap<>();
    private static final double STEP=.097;
    private static final int MIDDLE=74;
    private final double[] heights=new double[MIDDLE*2+1],work=new double[MIDDLE*2+1];
    private final Point3D origin=new Point3D();
    private double lastX,lastBase,updated=-1;
    private static double clip(double d,double min,double max){return Math.max(min,Math.min(max,d));}
    static RoadContactProfile lookup(AEntityD_Definable<?> parent, double x,double base,float partial) {
        RoadContactProfile[] pair=cache.computeIfAbsent(parent,k->new RoadContactProfile[]{new RoadContactProfile(),new RoadContactProfile()});
        var p=pair[x>0?1:0];
        double time=parent.ticksExisted+(double)partial;
        if(p.updated!=time || Math.abs(p.lastX-x)>.001 || Math.abs(p.lastBase-base)>.012){
            p.updated=time;p.lastX=x;p.lastBase=base;
            p.sample(parent,x,base,partial);
        }
        return p;
    }
    private void sample(AEntityD_Definable<?> parent,double x,double base,float partial) {
        origin.set(parent.prevPosition).interpolate(parent.position,partial);
        var point=new Point3D();
        for(int i=0;i<heights.length;i++){
            point.set(x,base,(i-MIDDLE)*STEP).multiply(parent.scale).rotate(parent.orientation).add(origin);
            double top=mcinterface1201.RoadTrackBed.surface(parent.world,point.x,point.y,point.z);
            double travel=Double.isFinite(top)?(top-point.y)/parent.scale.y:0;
            // Do not extend the track towards empty space during a jump.
            heights[i]=travel<-.48?0:clip(travel+.033,-.242,.408);
        }
        double maxSlope=STEP*.55;
        for(int i=1;i<heights.length;i++)heights[i]=Math.max(heights[i],heights[i-1]-maxSlope);
        for(int i=heights.length-2;i>=0;i--)heights[i]=Math.max(heights[i],heights[i+1]-maxSlope);
        for(int pass=0;pass<5;pass++){
            for(int i=1;i<heights.length-1;i++)
                work[i]=.25*(heights[i-1]+2*heights[i]+heights[i+1]);
            System.arraycopy(work,1,heights,1,heights.length-2);
        }
    }
    double at(double z) {
        double i=clip(z/STEP+MIDDLE,0,heights.length-1.0001);
        int a=(int)i;
        return heights[a]+(heights[a+1]-heights[a])*(i-a);
    }
    double axle(double z,double r){
        double lift=at(z);
        for(int j=1;j<=6;j++){
            double d=r*j/7;
            double loss=r-Math.sqrt(Math.max(0,r*r-d*d));
            lift=Math.max(lift,Math.max(at(z-d),at(z+d))-loss);
        }
        return lift+.02;
    }
}
