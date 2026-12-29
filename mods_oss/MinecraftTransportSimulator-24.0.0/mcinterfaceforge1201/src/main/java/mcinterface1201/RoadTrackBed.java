package mcinterface1201;

import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.entities.instances.PartGroundDevice;
import minecrafttransportsimulator.mcinterface.AWrapperWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** Track support is a strip, not a single contact at the highest block.
 * Coordinates are local to the moving vehicle. Reading terrain never loads chunks. */
public final class RoadTrackBed {
    private RoadTrackBed() {}
    public static double surface(AWrapperWorld handle,double x,double foot,double z) {
        if (!(handle instanceof WrapperWorld wrapper)) return Double.NaN;
        var level=wrapper.world;
        var pos=BlockPos.containing(x,foot+.78,z);
        if (!level.hasChunkAt(pos)) return Double.NaN;
        for(int i=0;i<3;i++,pos=pos.below()) {
            var state=level.getBlockState(pos);
            if(state.isAir()) continue;
            var shape=state.getCollisionShape(level,pos);
            if(shape.isEmpty()) continue;
            // In the Y cycle the two projected coordinates are Z and X.
            double top=shape.max(Direction.Axis.Y,z-pos.getZ(),x-pos.getX());
            if (!Double.isFinite(top)) continue;
            double y=pos.getY()+top;
            return y>=foot-1.10 && y<=foot+1.04 ? y : Double.NaN;
        }
        return Double.NaN;
    }
    private static double bound(double x,double m){return Math.max(-m,Math.min(m,x));}
    public static boolean support(EntityVehicleF_Physics v,Point3D shift){
        if(v.definition.motorized.isAircraft || v.towedByConnection!=null || v.ticksExisted<18 ||
                v.motion.y>.02 || v.motion.y<-.52 || Math.abs(v.orientation.angles.x)>22 ||
                Math.abs(v.orientation.angles.z)>20 || v.groundDeviceCollective.isBlockedVertically())return false;
        PartGroundDevice a=null,b=null;
        for (var p:v.allParts) {
            if (!(p instanceof PartGroundDevice g) || !g.definition.ground.isTread || g.isFake() ||
                    !g.isValid || g.isSpare || Math.abs(g.getLongPartOffset())<1.6) continue;
            if(g.localOffset.x>0)a=g;else b=g;
        }
        if(a==null || b==null || a.localOffset.x-b.localOffset.x<.4)return false;
        double baseY=(a.localOffset.y+b.localOffset.y)*.5-.25*(a.getHeight()+b.getHeight());
        double foot=v.position.y+baseY;
        double yaw=Math.toRadians(v.orientation.angles.y),c=Math.cos(yaw),s=Math.sin(yaw);
        double cx=v.position.x+v.motion.x*v.speedFactor, cz=v.position.z+v.motion.z*v.speedFactor;
        double z0=(a.localOffset.z+b.localOffset.z)*.5;
        double length=.5*(a.getLongPartOffset()+b.getLongPartOffset());
        if (length<1.5)return false;
        // Include the curved approach to the forward idler. The collision
        // boxes of long tracks often end inboard of the actual contact patch.
        double approach=Math.max(.30,Math.min(1.46, .21 + .213*length - (z0+length*.5)*.43));
        z0-=.43;length+=approach+.43;
        int n=Math.min(35,Math.max(14,(int)Math.ceil(length/.226)));
        double low=Double.POSITIVE_INFINITY,high=Double.NEGATIVE_INFINITY,ms=0,tilt=0,roll=0,zs=0;
        double[] h=new double[2*(n+1)];
        double mid=z0+length*.5;
        for(int side=0;side<2;side++) {
            double x=(side==0?a:b).localOffset.x;
            for(int i=0;i<=n;i++) {
                double z=z0+length*i/n;
                double y=surface(v.world,cx+x*c+z*s,foot,cz+z*c-x*s);
                // Leave gaps, water, tall ledges and take-off to MTS.
                if(!Double.isFinite(y))return false;
                h[side*(n+1)+i]=y;
                low=Math.min(low,y); high=Math.max(high,y);
                ms+=y;
                roll+=(side==0?1:-1)*y;
                tilt+=y*(z-mid);zs+=(z-mid)*(z-mid);
            }
        }
        if(high-low>1.01 || foot-high>.31 || low-foot>.21)return false;
        double dy=ms/h.length;
        double slope=bound(tilt/zs,.25);
        double bank=bound(roll/(n+1)/(a.localOffset.x-b.localOffset.x),.19);
        // Distribute the load. Limit jounce; the body takes only the remaining height.
        // Taper at both ends where the ground run meets a curved idler.
        double height=dy;
        double limit=Math.min(.301,.192+.021*length);
        for(int j=0;j<h.length;j++) {
            int k=j%(n+1);
            double x=(j<=n?a:b).localOffset.x,z=z0+length*k/n;
            double tip=Math.min(k,n-k)*length/n;
            height=Math.max(height,h[j]-slope*(z-mid)-bank*x-limit-.15*Math.max(0,1-tip/.58));
        }
        double target=height-slope*mid;
        if(Math.abs(target-foot)>.52)return false;
        double pitch=-Math.toDegrees(Math.atan(slope)), rollTarget=Math.toDegrees(Math.atan(bank));
        double travel=Math.hypot(v.motion.x,v.motion.z)*v.speedFactor;
        double step=Math.min(1.54,.56+travel*5.45);
        v.rotation.angles.x+=bound((pitch-v.orientation.angles.x)*.34,step);
        v.rotation.angles.z+=bound((rollTarget-v.orientation.angles.z)*.27,step*.86);
        shift.y=bound((target-foot)*.49,.056+.21*travel);
        v.motion.y=0;
        return true;
    }
}
