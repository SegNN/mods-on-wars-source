package ivf.forge.vehicle;

import ivf.physics.math.Vec3;
import ivf.forge.vehicle.TrackedBallistics.Module;
import net.minecraft.client.*;
import net.minecraft.server.level.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.common.util.FakePlayer;
import java.util.UUID;
import com.flpv.hangar.FLPVGarageTerminals;
import com.flpv.block.FLPVBlocks;
import ru.front.field.*;

/** Isolated Forge trial. A real left-track mine, paid stock IVF rope, slabs, FLPV garage. */
public final class TrackTowTrial {
    public static final boolean ON=Boolean.getBoolean("field.towtest");
    static final org.slf4j.Logger LOG=com.mojang.logging.LogUtils.getLogger();
    static Bmp2Entity target,lead;
    static FakePlayer welder;
    static volatile int pic;
    static int last,arrival;
    static volatile boolean finished;
    public static boolean finishedNow(){return finished;}
    static boolean paid;
    static double maxSpan;
    public static void client(Minecraft mc){
        mc.options.hideGui=true;
        if(probe.Smoke.server%13==0)probe.BlastTrial.inventory(mc,probe.Smoke.server);
        if(!probe.Reel.ON&&pic>last){
            last=pic;
            try(var snap=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
                var file=new java.io.File(mc.gameDirectory,"screenshots/view-"+last+".png");
                file.getParentFile().mkdirs();snap.writeToFile(file);
            }catch(Exception e){LOG.error("BENCH RECOVERY photo",e);}
        }
        if(finished){probe.Reel.done();LOG.info("BENCH RECOVERY stopping");mc.stop();}
    }
    public static void event(ServerPlayer p,int n){
        if(finished)return;
        try{test(p,n);}catch(Throwable e){LOG.error("BENCH RECOVERY FAILED n="+n,e);finished=true;}
    }
    static void require(boolean status,String name){if(!status)throw new IllegalStateException(name);}
    static int ropeCount(ServerLevel l){
        return l.getEntitiesOfClass(ItemEntity.class,target.getBoundingBox().inflate(40)).stream()
            .filter(d->d.getItem().is(VehicleRegistry.TOW_ROPE.get())).mapToInt(d->d.getItem().getCount()).sum();
    }
    static void test(ServerPlayer p,int i){
        if(i<8)return;
        ServerLevel l=p.serverLevel();
        var sim=VehicleWorld.get(l);var phys=sim.physics();
        if(i==8){
            VehicleWorld.DORMANCY_FOR_TESTS=false;
            IvfSettings.get(l.getServer()).setTracks(TrackMode.CHAIN);
            IvfSettings.get(l.getServer()).setGuard(true);
            p.teleportTo(l,10,-59.35,3,90,8);
            for(int x=-2;x<2;x++){
                var pos=new BlockPos(x,-60,5);
                l.setBlockAndUpdate(pos,x>0?Blocks.SMOOTH_STONE_SLAB.defaultBlockState():Blocks.SNOW.defaultBlockState().setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS,2));
            }
            var depot=new BlockPos(4,-60,24);
            l.setBlockAndUpdate(depot,FLPVBlocks.GARAGE_TERMINAL.get().defaultBlockState());
            FLPVGarageTerminals.add(l,depot);
            welder=new FakePlayer(l,new com.mojang.authlib.GameProfile(UUID.nameUUIDFromBytes("TrackWorker".getBytes()),"TrackWorker"));
        }
        if(i==34){
            target=Bmp2Entity.spawn(l,0,-59.48,0,0);
            lead=Bmp2Entity.spawn(l,0,-59.48,10.5,0);
            lead.addTag("flpv_convoy");
        }
        if(i<35)return;
        if(i==83){
            p.teleportTo(l,8,-59.7,0,90,6);
            LOG.info("BENCH RECOVERY before tank={} hull={} chain={} z={}",target.spec(),target.hullHealth(),target.chain(),target.getZ());
        }
        if(i==100){
            var contact=target.hullPose().worldPoint(WheelContact.run(target,1).centre());
            var mine=new com.flpv.explosives.entity.Tm62MEntity(l,contact.x(),-59.94,contact.z(),null);
            require(l.addFreshEntity(mine),"mine spawn");
            mine.detonate();
        }
        if(i==140){
            LOG.info("BENCH RECOVERY blast mask={} hull={} chain={} lost={} locked={} allowed={} lead={}",target.damageMask(),target.hullHealth(),target.chain(),target.driveLost(),Fleet.locked(target),Fleet.mayRepair(target),lead.hullHealth());
            require(Service.broken(target,Module.LEFT_TRACK),"left track damage");
            require(!target.chain(),"fallen track mode");
            require(Fleet.locked(target)&&!Fleet.mayRepair(target),"field repair blocked");
            welder.moveTo(0,-60,target.getZ()+3.6,180,0);
            welder.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(VehicleRegistry.TOW_ROPE.get()));
            TowRopes.use(welder,target,true);
            welder.moveTo(0,-60,lead.getZ()-3.6,0,0);
            TowRopes.use(welder,lead,true);
            paid=welder.getMainHandItem().isEmpty();
            LOG.info("BENCH RECOVERY hooked={} paid={} position={} lead={}",TowRopes.roped(target),paid,target.position(),lead.position());
            require(TowRopes.roped(target)&&paid,"active stock tow rope");
            p.teleportTo(l,18,-57.3,9,90,12);
        }
        if(i>145&&arrival==0){
            if(i%20==0)LOG.info("BENCH RECOVERY tick={} target={} lead={} span={} pulling={} attached={} credit={}",
               i,target.getZ(),lead.getZ(),TowRopes.span(target),TowRopes.pulled(target),TowRopes.roped(target),target.getPersistentData().getCompound("fielddynamics:service").getDouble("towed"));
            if(Fleet.mayRepair(target)){
                arrival=i;
                p.teleportTo(l,9,-59.25,target.getZ(),90,8);
                LOG.info("BENCH RECOVERY garage z={} maxSpan={} attached={} before={} ropeDrops={}",target.getZ(),maxSpan,TowRopes.roped(target),target.damageMask(),ropeCount(l));
                require(!TowRopes.roped(target)&&ropeCount(l)==1,"automatic single refund");
                require(!Service.can(welder,target,Module.LEFT_TRACK),"links required");
            }else{
                require(TowRopes.roped(target),"cable came off");
                maxSpan=Math.max(maxSpan,TowRopes.span(target));
                var body=lead.rig().hull();
                var state=phys.state(body);
                if(state.linearVelocity().z()<3.35)
                    phys.addImpulse(body,new Vec3(0,0,lead.spec().mass()*.56),state.centerOfMass());
            }
        }
        if(i==arrival+32&&arrival>0){
            welder.moveTo(target.getX()+1.9,-60,target.getZ(),0,0);
            welder.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(FieldDynamics.TOOLS.get()));
            welder.getInventory().add(new ItemStack(FieldDynamics.LINK.get()));
            for(Module m:new Module[]{Module.LEFT_TRACK,Module.RIGHT_TRACK,Module.ENGINE}){
                for(int t=0;t<42&&Service.broken(target,m);t++){
                    Service.weld(welder,new Welding.Target(target,m.name(),m,0,target.hullPose().position(),1,Welding.Block.NONE));
                }
            }
            LOG.info("BENCH RECOVERY repaired mask={} stock={} locked={} driveLost={} ropeDrops={}",target.damageMask(),welder.getInventory().countItem(FieldDynamics.LINK.get()),Fleet.locked(target),target.driveLost(),ropeCount(l));
            require(!target.driveLost()&&!Fleet.locked(target)&&!Service.lostRunningGear(target),"recovery complete");
            require(ropeCount(l)==1&&welder.getInventory().countItem(FieldDynamics.LINK.get())==0,"cost once");
        }
        if(i==92||i==105||i==111||i==125||i==139||i==158||i==190||i==210||i==240||i==275||arrival>0&&(i==arrival+16||i==arrival+70))pic=i;
        if(arrival>0&&i>=arrival+95){LOG.info("BENCH RECOVERY OK restoredChain={}",target.chain());finished=true;}
        if(i>550)throw new IllegalStateException("recovery timeout");
    }
}
