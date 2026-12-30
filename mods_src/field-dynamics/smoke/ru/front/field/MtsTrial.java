package ru.front.field;

import com.flpv.hangar.FLPVHangarIv;
import com.flpv.vehicledmg.*;
import com.flpv.vehicledmg.model.AmmoClass;
import minecrafttransportsimulator.entities.instances.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;

public final class MtsTrial {
    static EntityVehicleF_Physics car,tank;
    static Entity truck,belt,chargeTarget;
    static EntityVehicleF_Physics challenge;
    static boolean fail,delivered;
    static ivf.forge.vehicle.Bmp2Entity lead;
    static net.minecraftforge.common.util.FakePlayer fitter;
    static void click(Entity vehicle,boolean release){
        var at=vehicle.position();
        fitter.moveTo(at.x+3.6,at.y+.12,at.z,90,16);
        fitter.setShiftKeyDown(release);
        var selected=Cable.aim(fitter,false);
        LOG.info("BENCH WINCH aim target={} actual={} box={} can={}",vehicle.getId(),selected==null?-1:selected.getId(),vehicle.getBoundingBox(),Cable.compatible(vehicle));
        fitter.getMainHandItem().use(fitter.level(),fitter,net.minecraft.world.InteractionHand.MAIN_HAND);
    }
    static final org.slf4j.Logger LOG=com.mojang.logging.LogUtils.getLogger();
    public static void event(ServerPlayer p,int n){
        if(fail)return;
        try{test(p,n);}catch(Throwable problem){LOG.error("BENCH MTS FAILED tick "+n,problem);fail=true;}
    }
    static int wheels(EntityVehicleF_Physics v){
        int c=0;
        for(var e:v.allParts)if(e instanceof PartGroundDevice wheel&&!wheel.isSpare&&!wheel.isFake())c++;
        return c;
    }
    static void test(ServerPlayer p,int i) {
        ServerLevel l=p.serverLevel();
        if(i==19){
            var suv=FLPVHangarIv.spawn(l,null,"qmp_n:maxxpro","","",12,-58.1,-19,0,false);
            var heavy=FLPVHangarIv.spawn(l,null,"qmp_n:m60a1","","",1,-58.1,-25,90,false);
            LOG.info("BENCH MTS spawn {} {}",suv!=null,heavy!=null);
            if(suv!=null)car=suv.veh();if(heavy!=null)tank=heavy.veh();
        }
        if(i==68){
            if(car!=null){
                truck=VehicleState.of(car).builder();
                LOG.info("BENCH MTS MaxxPro {} mass={} parts={} wheels={} pos={} rate={} valid={}",truck!=null,car.currentMass,car.allParts.size(),wheels(car),car.position,car.speedFactor,car.isValid);
            }
            if(tank!=null){
                belt=VehicleState.of(tank).builder();
                LOG.info("BENCH MTS tank {} mass={} parts={} treads={} pos={}",belt!=null,tank.currentMass,tank.allParts.size(),wheels(tank),tank.position);
                for(var e:tank.allParts)if(e instanceof PartGroundDevice t&&!t.isSpare&&!t.isFake()){
                    LOG.info("BENCH MTS track {} tread={} world={} local={}",t.definition.systemName,t.definition.ground.isTread,t.position,t.localOffset);
                }
            }
        }
        if(truck!=null&&i==108){
            for(var e:car.allParts)if(e instanceof PartGroundDevice w&&!w.isSpare&&!w.isFake()){
                var at=w.position.copy().add(0,-.19,0);
                LOG.info("BENCH MTS ground contact {}",at);
                AmmoInfo spec=new AmmoInfo(AmmoClass.BLAST,VehicleDamageSettings.get().ammo(AmmoClass.BLAST),24,0,"trial",true,2.4,24);
                var result=VehicleDamageService.applyBlast(car,at,2.4,24,spec,null,null,null,"EXPLOSION");
                LOG.info("BENCH MTS blast {} {}",result.result,result.reason);break;
            }
        }
        if(truck!=null&&(i==112||i==195)){
            LOG.info("BENCH MTS after wheels={} power={} locked={} may={} missing={} vel={} health={}",wheels(car),MtsFleet.powerFactor(car),Fleet.locked(truck),Fleet.mayRepair(truck),MtsFleet.missing(truck).getAllKeys(),car.motion,VehicleLifecycle.healthLeft(car));
        }
        if(i==147&&truck!=null){
            lead=ivf.forge.vehicle.Bmp2Entity.spawn(l,truck.getX(),-59.08,truck.getZ()+9.4,0);
            l.getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withPosition(truck.position().add(0,0,13)),"field workshop set 7");
            fitter=new net.minecraftforge.common.util.FakePlayer(l,new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("FieldFitter".getBytes()),"FieldFitter"));
            fitter.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(FieldDynamics.CABLE.get()));
        }
        if(lead!=null&&i>=161){
            fitter.getCooldowns().tick();
            if(i==161)click(truck,false);
            if(i==169)click(lead,false);
            if(i>=177&&i<339&&!delivered){
                var phys=ivf.forge.vehicle.VehicleWorld.get(l).physics();
                var body=lead.rig().hull();
                var k=phys.state(body);
                if(k.linearVelocity().z()<3.35)
                    phys.addImpulse(body,new ivf.physics.math.Vec3(0,0,lead.spec().mass()*.56),k.centerOfMass());
            }
            if(i%30==0&&i<356) LOG.info("BENCH WINCH {} tow={} lead={} pulling={} distance={} credit={} mayRepair={}",
                i,truck.position(),lead.position(),Cable.pulled(truck),truck.distanceTo(lead),Fleet.data(truck).getDouble("towed"),Fleet.mayRepair(truck));
            if(i%30==0&&i<356) LOG.info("BENCH GROUND {} devices={} mps={} brake={}",i,car.groundDeviceCollective.groundedGroundDevices.size(),MtsFleet.mps(car),car.parkingBrakeVar.isActive);
            if(!delivered&&Fleet.locked(truck)&&Fleet.mayRepair(truck)){
                delivered=true;
                LOG.info("BENCH WINCH docked attached={} brake={}",Cable.attached(truck),car.parkingBrakeVar.isActive);
            }
            if(delivered&&Fleet.locked(truck)&&i%10==0&&MtsFleet.mps(car).length()<.46){
                fitter.moveTo(truck.getX()+3.6,truck.getY(),truck.getZ(),90,16);
                fitter.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(FieldDynamics.TOOLS.get()));
                if(fitter.getInventory().countItem(FieldDynamics.WHEEL.get())==0)fitter.getInventory().add(new ItemStack(FieldDynamics.WHEEL.get()));
                MtsFleet.repair(fitter,truck,141);
                LOG.info("BENCH WINCH repair={} stock={} power={} locked={} missing={}",wheels(car),fitter.getInventory().countItem(FieldDynamics.WHEEL.get()),MtsFleet.powerFactor(car),Fleet.locked(truck),MtsFleet.missing(truck).size());
            }
        }
        if(i==383){
            var spawned=FLPVHangarIv.spawn(l,null,"qmp_n:maxxpro","","",25,-58.1,-28,0,false);
            if(spawned!=null)challenge=spawned.veh();
        }
        if(i==452&&challenge!=null){
            chargeTarget=VehicleState.of(challenge).builder();
            for(var e:challenge.allParts)if(e instanceof PartGroundDevice wheel&&!wheel.isSpare&&!wheel.isFake()){
                var at=wheel.position.copy().add(0,-Math.max(.38,.47*wheel.getHeight()),0);
                LOG.info("BENCH MTS native mine BEFORE at={} wheels={} health={}",at,wheels(challenge),VehicleLifecycle.healthLeft(challenge));
                var mine=new com.flpv.explosives.entity.Tm62MEntity(l,at.x,at.y,at.z,null);
                if(l.addFreshEntity(mine))mine.detonate();
                break;
            }
        }
        if((i==458||i==488)&&chargeTarget!=null)
            LOG.info("BENCH MTS native mine AFTER exists={} wheels={} locked={} missing={} power={} health={} pos={}",
                 !chargeTarget.isRemoved(),wheels(challenge),Fleet.locked(chargeTarget),MtsFleet.missing(chargeTarget).size(),
                 MtsFleet.powerFactor(challenge),VehicleLifecycle.healthLeft(challenge),challenge.position);
        if(i==196&&tank!=null){
            for(var e:tank.allParts)if(e instanceof PartGroundDevice t&&!t.isSpare&&!t.isFake()){
                var at=new BlockPos((int)Math.floor(t.position.x),(int)Math.floor(tank.position.y),(int)Math.floor(t.position.z));
                l.setBlockAndUpdate(new BlockPos(0,-60,-27),Blocks.STONE_SLAB.defaultBlockState());
                l.setBlockAndUpdate(new BlockPos(2,-60,-28),Blocks.COBBLESTONE_SLAB.defaultBlockState());
                break;
            }
        }
        if(i==550 && belt!=null) p.teleportTo(l,.5,-60.65,-33,0,1.5f);
        if(i==575 && belt!=null)LOG.info("BENCH MTS tracking treads={} tank={}",wheels(tank),tank.position);
    }
}
