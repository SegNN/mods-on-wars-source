package ivf.forge.vehicle;
import com.mojang.authlib.GameProfile;
import ivf.humvee.*;
import ivf.humvee.HumveeDamage.Part;
import ivf.physics.math.Vec3;
import net.minecraft.server.level.*;
import net.minecraft.world.item.*;
import net.minecraftforge.common.util.FakePlayer;
import java.util.UUID;
import ru.front.field.*;

public final class TowTrial {
    static HumveeEntity target,lead,collision;
    static boolean done,started,failed;
    static FakePlayer welder;
    static final org.slf4j.Logger LOG=com.mojang.logging.LogUtils.getLogger();
    public static void event(ServerPlayer p,int n){
        if(failed)return;
        try{test(p,n);}catch(Throwable problem){LOG.error("BENCH TOW FAILED tick "+n,problem);failed=true;}
    }
    private static void test(ServerPlayer p,int i) {
        ServerLevel l=p.serverLevel();
        if(i==15){
            var s=l.getServer();
            s.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPosition(new net.minecraft.world.phys.Vec3(24,-60,18)),"field workshop set 9");
            target=HumveeEntity.spawn(l,24,-59.6,0,0,HumveeVariant.M1167,HumveeLivery.GREEN);
            lead=HumveeEntity.spawn(l,24,-59.6,9,0,HumveeVariant.URAL4320,HumveeLivery.GREEN);
            for(int x=22;x<=25;x++){
                var pos=new net.minecraft.core.BlockPos(x,-60,5);
                l.setBlockAndUpdate(pos,net.minecraft.world.level.block.Blocks.SNOW.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS,x<24?3:2));
            }
            welder=new FakePlayer(l,new GameProfile(UUID.nameUUIDFromBytes("TestWelder".getBytes()),"TestWelder"));
            collision=HumveeEntity.spawn(l,-23,-59.5,0,0,HumveeVariant.M1167,HumveeLivery.GREEN);
            for(int y=-60;y<-56;y++)for(int x=-26;x<=-20;x++)
                l.setBlockAndUpdate(new net.minecraft.core.BlockPos(x,y,13),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        }
        if(i<65||target==null||lead==null)return;
        var world=VehicleWorld.get(l);var phys=world.physics();
        if(i==65){
            MineTrial.detonate(target,false);
            welder.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(FieldDynamics.TOOLS.get()));
        }
        if(i==84){
            boolean blocked=!Service.can(welder,target,Part.RIGHT_FRONT);
            int a=TowRopes.sideToward(target,lead),b=TowRopes.sideToward(lead,target);
            var result=TowRopes.link(target,a,lead,b);
            LOG.info("BENCH TOW linked={} a={} b={} locked={} blocked={} z={} lead={}",result,a,b,Fleet.locked(target),blocked,target.position(),lead.position());
            started=result==null;
            var hangar=new com.flpv.hangar.FLPVHangarVehicles.Live(target,true);
            LOG.info("BENCH TOW garageRequiresService={}",com.flpv.hangar.FLPVHangarVehicles.stateOf(hangar)==null);
        }
        if(i>=95&&!done&&started){
            var body=lead.rig().car().chassis(); var k=phys.state(body);
            if(k.linearVelocity().z()<6.0)
                phys.addImpulse(body,new Vec3(0,0,lead.variant().curbMass()*.52),k.centerOfMass());
            if(i%30==0)LOG.info("BENCH TOW moving {} z={} lead={} span={} pulled={} credit={} may={}",i,target.getZ(),lead.getZ(),TowRopes.span(target),TowRopes.pulled(target),target.getPersistentData().getCompound("fielddynamics:service").getDouble("towed"),Fleet.mayRepair(target));
            if(Fleet.mayRepair(target)&&Fleet.locked(target)){
                done=true;
                LOG.info("BENCH TOW docked rope={} attached={} speed={}",TowRopes.roped(target),Cable.attached(target),world.root(target).linearVelocity());
                welder.moveTo(target.getX()+1,-60,target.getZ(),0,0);
                boolean missing=!Service.can(welder,target,Part.RIGHT_FRONT);
                welder.getInventory().add(new ItemStack(FieldDynamics.WHEEL.get(),1));
                for(var part:new Part[]{Part.RIGHT_FRONT,Part.TRANSMISSION,Part.ENGINE}){
                    var at=world.root(target).position();
                    for(int t=0;t<40&&target.damageState().broken(part);t++){
                        var hit=new Welding.Target(target,part.id,part,0,at,1,Welding.Block.NONE);
                        Service.weld(welder,hit);
                    }
                }
                int scrap=l.getEntitiesOfClass(ScrapWheel.class,target.getBoundingBox().inflate(48)).size();
                int remaining=welder.getInventory().countItem(FieldDynamics.WHEEL.get());
                LOG.info("BENCH TOW delivered at {} missingBlocked={} stock={} debris={} locked={} detached={} driveLost={}",target.position(),missing,remaining,scrap,Fleet.locked(target),target.damageState().broken(Part.RIGHT_FRONT),target.driveLost());
            }
        }
        if(i>=121&&i<144&&collision!=null&&!collision.isRemoved()&&collision.getZ()<8){
            var body=collision.rig().car().chassis();var state=phys.state(body);
            if(state.linearVelocity().z()<16)
                phys.addImpulse(body,new Vec3(0,0,collision.variant().curbMass()*1.75),state.centerOfMass());
        }
        if((i==121||i==144||i==170||i==245)&&collision!=null)
            LOG.info("BENCH COLLISION i={} car={} hits={} engine={} mask={} hull={}",i,collision.position(),collision.getPersistentData().getCompound("fielddynamics:service").getInt("hits"),collision.damageState().integrity(Part.ENGINE),collision.damageState().brokenMask(),collision.hullHealth());
        if(i==290)LOG.info("BENCH TOW finished {}",done);
    }
}
