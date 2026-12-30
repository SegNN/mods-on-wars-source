package probe;
import ivf.forge.vehicle.*;
import ivf.humvee.*;
import ivf.humvee.HumveeDamage.Part;
import net.minecraft.server.level.*;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import ru.front.field.*;
public final class RigTrial {
    static HumveeEntity car;
    static Bmp2Entity tank;
    static double after;
    static void run(ServerPlayer p,int tick){
        ServerLevel l=p.serverLevel();
        if(tick==5){
            VehicleWorld.DORMANCY_FOR_TESTS=false;
            l.setDayTime(10800L);
            Smoke.LOG.info("BENCH observer {} {}",p.isSpectator(),p.position());
            p.teleportTo(l,.5,-59.6,.5,0,9);
            car=HumveeEntity.spawn(l,2.25,-58.9,9,147,HumveeVariant.M1167_M2,HumveeLivery.GREEN);
            tank=Bmp2Entity.spawn(l,-4.7,-58.85,13,116);
            Smoke.LOG.info("BENCH VEHICLES car {} tank {} chain {}",car!=null,tank!=null,tank!=null&&tank.chain());
        }
        if(tick==948)p.teleportTo(l,.5,-58.72,-34.9,180,-5);
        if(tick==775){
            p.teleportTo(l,.5,-60.28,35.1,0,7);
            for(int x=-4;x<6;x++)for(int z=37;z<=41;z++){
                var a=new BlockPos(x,-60,z);
                if(l.getBlockState(a).canBeReplaced())l.setBlockAndUpdate(a,Blocks.AIR.defaultBlockState());
            }
        }
        RideTrial.event(p,tick);
        TowTrial.event(p,tick);ShockTrial.event(p,tick);
        ru.front.field.MtsTrial.event(p,tick);
        if(car==null||car.isRemoved())return;
        if(tick==55){
            var root=VehicleWorld.get(l).rootIfPresent(car);
            var point=root.worldPoint(new ivf.physics.math.Vec3(0,.8,2.35));
            var hit=new ImpactWatch.Impact(ImpactWatch.Kind.HIT,.7,4.9,14,point,root.rotation().rotate(new ivf.physics.math.Vec3(0,0,1)));
            Fleet.contact(car,hit);Fleet.contact(car,hit);
        }
        if(tick==58){
            after=car.damageState().integrity(Part.ENGINE);
            Smoke.LOG.info("BENCH IMPACT health {} engine {} trans {} hits {}",car.hullHealth(),after,car.damageState().integrity(Part.TRANSMISSION),car.getPersistentData().getCompound("fielddynamics:service").getInt("hits"));
        }
        if(tick==151){
            Smoke.LOG.info("BENCH pre-blast car {} ch {} wheels {} tank {}",car.position(),car.hullHealth(),car.damageState().brokenMask(),tank.position());
            if(!car.damageState().broken(Part.RIGHT_FRONT))MineTrial.trigger(car);
        }
        if(tick==156||tick==260){
            Smoke.LOG.info("BENCH MINE wheel {} driveLost {} locked {} mayRepair {} hull {} real debris {}",
                car.damageState().broken(Part.RIGHT_FRONT),car.driveLost(),Fleet.locked(car),Fleet.mayRepair(car),car.hullHealth(),car.rig().debrisBodies().size());
        }
        if(tick==272)Smoke.LOG.info("BENCH remaining {}",car.position());
        if(tick==308)p.teleportTo(l,.5,-59.05,-10.7,0,1.8f);
        if(tick==459){p.teleportTo(l,.5,-59,-10,0,-12);l.setDayTime(17000);}
    }
}
