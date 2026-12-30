package probe;
import ivf.forge.vehicle.*;
import ivf.humvee.*;
import ivf.physics.math.Vec3;
import net.minecraft.server.level.*;
import ru.front.field.Fleet;
public final class ShockTrial {
    static final HumveeEntity[] vehicles=new HumveeEntity[3];
    static final Vec3[] from=new Vec3[3];
    static boolean fail;
    static void event(ServerPlayer p,int n){
        if(fail)return;
        try{test(p,n);}catch(Throwable problem){Smoke.LOG.error("BENCH PUSH FAILED tick "+n,problem);fail=true;}
    }
    static void test(ServerPlayer p,int n) {
        if(n<50||n>347&&n<1229||n>1390)return;
        ServerLevel l=p.serverLevel();
        if(n==1229)p.teleportTo(l,-20,-59.61,18.3,0,3.8f);
        if(n==1240)for(int lane=0;lane<3;lane++){
            int x=-13-7*lane;
            for(int j=25;j<=37;j++)for(int k=-3;k<3;k++){
                var spot=new net.minecraft.core.BlockPos(x+k,-61,j);
                var tile=Math.abs(k+.5)==1.5||j==28||j==35?net.minecraft.world.level.block.Blocks.QUARTZ_BLOCK:net.minecraft.world.level.block.Blocks.STONE;
                l.setBlock(spot,tile.defaultBlockState(),2);
            }
        }
        var sim=VehicleWorld.get(l);
        for(int i=0;i<vehicles.length;i++){
            if(n==50)vehicles[i]=HumveeEntity.spawn(l,-13-7*i,-59.2,32,0,HumveeVariant.M1167,HumveeLivery.GREEN);
            var v=vehicles[i];
            var s=sim.rootIfPresent(v);if(s==null)continue;
            int k=n>=1320?n-1320:n>=1229?n-1260:n>=240?n-240:n-143;
            boolean wheelPhase=n<240||n>=1229&&n<1320;
            int side=i-1;
            if(k==0){
                var pos=s.position();from[i]=pos;
                boolean under=wheelPhase||i==1;
                Fleet.wave(v,new Vec3(pos.x()+side*(under?.97:2.2),under?-59.95:s.centerOfMass().y()+.18,pos.z()),3.5,1.0,under);
            }
            if(k==2||k==5||k==10||k==20||k==38||k==72){
                Vec3 d=s.position().subtract(from[i]);
                Smoke.LOG.info("BENCH PUSH {} side={} tick={} d={} roll={} v={} hull={}",
                    wheelPhase?"wheel":"side",side,k,TrackTrial.point(d),String.format(java.util.Locale.ROOT,"%.2f",Math.toDegrees(Math.asin(s.rotation().rotate(Vec3.X).y()))),
                    TrackTrial.point(s.linearVelocity()),v.hullHealth());
            }
        }
    }
}