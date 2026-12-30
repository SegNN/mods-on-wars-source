package probe;
import ivf.forge.vehicle.*;
import ivf.humvee.*;
import ivf.physics.math.Vec3;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.Blocks;

public final class RideTrial {
    static boolean fail;
    static HumveeEntity car;
    static Bmp2Entity tracked;
    static int air;
    static double gap;
    static void event(ServerPlayer p,int n){
        if(fail)return;
        try{test(p,n);}catch(Throwable problem){Smoke.LOG.error("BENCH RIDE FAILED tick "+n,problem);fail=true;}
    }
    private static void test(ServerPlayer p,int i) {
        ServerLevel l=p.serverLevel();
        if(i==52){
            for(int z=-19;z<10;z++){
                int height=3;
                for(int x=-46;x<=-40;x++){
                    for(int d=0;d<height;d++)l.setBlock(new BlockPos(x,-60+d,z),Blocks.SMOOTH_STONE.defaultBlockState(),2);
                    if(z>=4)l.setBlock(new BlockPos(x,-60+height,z),Blocks.SNOW.defaultBlockState().setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS,z-2),2);
                }
            }
            l.setBlockAndUpdate(new BlockPos(-44,-60,-25),Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
            l.setBlockAndUpdate(new BlockPos(-44,-60,-26),Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
            l.setBlockAndUpdate(new BlockPos(-42,-60,-25),Blocks.BRICK_SLAB.defaultBlockState());
        }
        if(i==87){
            car=HumveeEntity.spawn(l,-43,-56.15,-7,0,HumveeVariant.M1167,HumveeLivery.GREEN);
            tracked=Bmp2Entity.spawn(l,-43,-58.72,-24,90);
        }
        if(i>=87&&i<=161&&i%3==0&&tracked!=null){
            var phys=VehicleWorld.get(l).physics();double m=1e6;
            for(var shoe:tracked.rig().shoes()){
                var pos=phys.state(shoe.body()).position();
                if(pos.x()>-44&&pos.x()<-43&&pos.z()<-25&&pos.z()>-26)m=Math.min(m,pos.y());
            }
            Smoke.LOG.info("BENCH CONTACT {} root={} aboveSlab={}",i,tracked.getY(),m+59.5-.033);
        }
        if(i==607)p.teleportTo(l,-43,-60.65,-32,0,0);
        if(i==631&&tracked!=null){
            var phys=VehicleWorld.get(l).physics();
            var shoes=tracked.rig().shoes();
            double min=32,max=-180;
            for(var shoe:shoes){
                var pos=phys.state(shoe.body()).position();
                if(pos.x()>-44.5&&pos.x()<-42.5&&pos.z()<-24.5&&pos.y()<-59.25)Smoke.LOG.info("BENCH SRV PAD {} {}",shoe.index(),pos);
                if(pos.y()<-59.31){min=Math.min(min,pos.y());max=Math.max(max,pos.y());}
            }
            Smoke.LOG.info("BENCH TRACK chain={} links={} rollers={} y range={}/{} at {}",tracked.chain(),shoes.size(),tracked.rig().rollers().size(),min,max,tracked.position());
        }
        if(i==633)p.teleportTo(l,-43.47,-60.72,-28.3,0,9);
        if(i==643)p.teleportTo(l,-41.24,-60.8,-28.1,40,9);
        if(i==653)p.teleportTo(l,-45.42,-60.62,-28.05,-39,8);
        if(i==667)p.teleportTo(l,-57,-58.75,13,-90,1);
        if(i==1086)p.teleportTo(l,-41.8,-60.44,-30.8,0,9);
        if(i>=1110&&i<1220&&tracked!=null){
            var sim=VehicleWorld.get(l).physics();var k=sim.state(tracked.rig().hull());
            if(i<1165&&tracked.getX()<-36&&k.linearVelocity().x()<3.35)
                sim.addImpulse(tracked.rig().hull(),new Vec3(tracked.spec().mass()*.55,0,0),k.centerOfMass());
            double most=100;int pads=0;
            for(var shoe:tracked.rig().shoes()){
                var s=sim.state(shoe.body());var pos=s.position();
                if(pos.x()>-44&&pos.x()<-43&&pos.z()<-25&&pos.z()>-26&&pos.y()<-59.12){
                    double depth=pos.y()+59.5-.033;
                    most=Math.min(most,depth);pads++;
                }
            }
            if(pads>0)Smoke.LOG.info("BENCH ROLL {} at={} count={} gap={}",i,TrackTrial.point(k.position()),pads,most);
        }
        if(i<680||car==null||car.isRemoved())return;
        var body=car.rig().car().chassis(); var phys=VehicleWorld.get(l).physics();var s=phys.state(body);
        if(car.getZ()<2.3&&i<702&&s.linearVelocity().z()<18)
            phys.addImpulse(body,new Vec3(0,0,car.variant().curbMass()*2.85),s.centerOfMass());
        double low=1e6;
        for(var w:car.rig().car().wheels())if(car.rig().car().attached(w)){
            Vec3 v=phys.state(w.body()).position();
            double ground=v.z()>=10?-60:v.z()>=4?-57+((int)v.z()-3)*.125:-57;
            low=Math.min(low,v.y()-car.variant().profile().wheelRadius()-ground);
        }
        if(low>.13&&low<10){air++;gap=Math.max(gap,low);}
        if(i%6==0&&i<754)
            Smoke.LOG.info("BENCH JUMP {} pos={} vel={} gap={} hull={} hits={}",i,car.position(),s.linearVelocity(),low,car.hullHealth(),car.getPersistentData().getCompound("fielddynamics:service").getInt("hits"));
        if(i==770)Smoke.LOG.info("BENCH RIDE airborne ticks={} maxGap={} hits={} pos={}",air,gap,car.getPersistentData().getCompound("fielddynamics:service").getInt("hits"),car.position());
    }
}
