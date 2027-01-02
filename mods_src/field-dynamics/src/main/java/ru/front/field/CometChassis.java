package ru.front.field;

import ivf.forge.ForgeAssemblyBinding;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.VehiclePoseBuffer;
import ivf.physics.body.*;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.*;
import ivf.physics.vehicle.*;
import ivf.physics.force.*;
import ivf.physics.constraint.HingeDefinition;
import ivf.physics.world.*;
import java.util.*;
import net.minecraft.world.entity.Entity;
import static ru.front.field.CometMotion.*;

/** Native IVF chassis and twelve independent wheel bodies. */
public final class CometChassis implements VehicleWorld.Auxiliary {
    final CometRig entity;
    final VehicleWorld owner;
    public final WheeledVehicle car;
    public final double mass;
    private int freeUntil=-1;
    public boolean towing(){return entity.driver()==null && entity.tickCount<=freeUntil && entity.cycle()==0;}
    public void towNeutral(){freeUntil=entity.tickCount+7;}
    public final ivf.humvee.HumveePowertrain engine=new ivf.humvee.HumveePowertrain(ivf.humvee.HumveePowertrain.M939);
    final ForgeAssemblyBinding binding;
    final List<BodyHandle> bodies;
    public final List<HingeDefinition> doors=new ArrayList<>();
    final VehiclePoseBuffer timeline=new VehiclePoseBuffer();
    public CometChassis(CometRig e){
        entity=e;owner=VehicleWorld.get(e.level());
        var world=owner.physics();
        var parts=new ArrayList<RigidPart>();
        box(parts,"frame",0,1.3,-4.2,1.18,.37,7.44,16000);
        box(parts,"body",0,2.1,-4.51,1.54,.6,6.53,10000);
        box(parts,"floor",0,1.24,2.93,1.5,.15,.83,1100);
        box(parts,"front",0,1.63,3.75,1.54,.32,.11,900);
        box(parts,"roof",0,2.85,2.96,1.5,.1,.86,850);
        box(parts,"back",0,2.04,2.1,1.5,.7,.07,700);
        box(parts,"windscreen",0,2.33,3.77,1.39,.38,.04,300);
        box(parts,"container",0,3.09,-5.7,.91,.9,6.65,7000);
        for(int s:new int[]{-1,1}){
            box(parts,"pillar"+s,s*1.52,2.35,3.37,.06,.41,.1,80);
            box(parts,"side"+s,s*1.49,2.35,2.19,.06,.4,.12,80);
        }
        var wheels=new ArrayList<WheelMount>();
        for(int s:new int[]{-1,1})for(int i=0;i<AXLES;i++){
            SteeringMount mount=null;
            if(i<2){
                var hub=new Vec3(s*1.306,WHEEL,axle(i));
                var carriage=List.of(new RigidPart("carrier",new ShapeSpec.Box(new Vec3(.06,.06,.06)),25,Vec3.ZERO,Quat.IDENTITY));
                mount=new SteeringMount(carriage,carriage,Math.toRadians(29),new HingeServoSettings(180000,28000,60000),64,16);
            }
            wheels.add(new WheelMount("wheel"+s+"_"+i,new Vec3(s*1.306,WHEEL,axle(i)),WHEEL,.53,210,-.22,.24,310000,38000,.1,1.0,0,mount,TireSpec.truck()));
        }
        var spec=new WheeledVehicleDefinition("sever/"+e.getUUID(),parts,wheels,.65,0,
                new AckermannSteering(-7.21,8.55,2.35,2.78));
        Object tag=world.tagHooks(e);
        try{
            car=WheeledVehicle.spawn(world,spec,new Vec3(e.getX(),e.getY(),e.getZ()),
                    e.physicsRotation(),Vec3.ZERO,Vec3.ZERO);
            var all=new ArrayList<>(car.bodies());
            for(int s:new int[]{-1,1}){
                String id=spec.id()+"/door"+s;
                var origin=world.state(car.chassis());
                Vec3 local=new Vec3(s*1.58,1.94,2.83);
                var door=world.addBody(BodyDefinition.assembled(id,
                    List.of(new RigidPart("panel",new ShapeSpec.Box(new Vec3(.06,.73,.47)),90,Vec3.ZERO,Quat.IDENTITY)),
                    origin.worldPoint(local),origin.rotation(),Vec3.ZERO,Vec3.ZERO,.6,0));
                var hinge=new HingeDefinition(id+"/hinge",car.chassis(),door,new Vec3(s*1.58,1.94,3.3),
                    new Vec3(0,0,.47),Vec3.Y,Vec3.Y,s>0?-1.42:0,s>0?0:1.42,30);
                world.addHinge(hinge);doors.add(hinge);all.add(door);
            }
            bodies=List.copyOf(all);
            mass=bodies.stream().mapToDouble(b->world.definition(b).mass().mass()).sum();
        }finally{world.tagHooks(tag);}
        // The compound chassis must not collide with its own wheels and steering knuckles.
        // IVF's native wheeled assemblies configure the same internal contact exclusion.
        world.excludeInternalContacts(bodies);
        car.ignoreForGroundProbe(bodies);
        car.setDifferentials(java.util.Collections.nCopies(6,ivf.humvee.M939Spec.DIFFERENTIAL));
        car.setAntiRollBarsPerAxle(new double[]{ivf.humvee.M939Spec.FRONT_ANTI_ROLL,
            ivf.humvee.M939Spec.FRONT_ANTI_ROLL,ivf.humvee.M939Spec.MID_ANTI_ROLL,
            ivf.humvee.M939Spec.REAR_ANTI_ROLL,ivf.humvee.M939Spec.REAR_ANTI_ROLL,ivf.humvee.M939Spec.REAR_ANTI_ROLL});
        binding=new ForgeAssemblyBinding(world,e,car.chassis(),bodies);
        binding.presentationSupports(car.wheels().stream().map(WheeledVehicle.Wheel::body).toList());
        if(e.level().isClientSide){timeline.serverTimeline();binding.renderTimeline(timeline,owner::clientRenderTick);}
        owner.attach(this);
    }
    static void box(List<RigidPart> p,String id,double x,double y,double z,double hx,double hy,double hz,double mass){
        p.add(new RigidPart(id,new ShapeSpec.Box(new Vec3(hx,hy,hz)),mass,new Vec3(x,y,z),Quat.IDENTITY));
    }
    public Entity entity(){return entity;}
    public List<BodyHandle> bodies(){return bodies;}
    public ForgeAssemblyBinding binding(){return binding;}
    public double angle(HingeDefinition hinge){return owner.physics().hingeAngle(hinge.id());}
    public BodyState root(){return owner.physics().state(car.chassis());}
    private double steeringDemand;
    public int doorAt(net.minecraft.world.phys.Vec3 world){
        for(int i=0;i<doors.size();i++){
            var body=owner.physics().state(doors.get(i).bodyB());
            var local=body.rotation().conjugate().rotate(ivf.forge.ForgeGeometry.physics(world).subtract(body.position()));
            if(Math.abs(local.x())<=.14&&Math.abs(local.y())<=.8&&Math.abs(local.z())<=.54)return i;
        }
        return -1;
    }
    public void beforeStep(){
        var p=entity.driver();
        float power=entity.drivePower();
        float turn=entity.driveTurn();
        double speed=root().linearVelocity().dot(root().rotation().rotate(Vec3.Z));
        boolean towing=towing();
        boolean hold=!towing && (entity.parking() || entity.cycle()!=0 || p==null || !entity.engine()&&Math.abs(speed)<1.5);
        if(p==null){power=0;turn=0;}
        entity.physicsTurn(turn);
        double requested=turn*Math.toRadians(21);
        double step=.55*owner.physics().config().fixedStep();
        steeringDemand+=Math.max(-step,Math.min(step,requested-steeringDemand));
        car.steer(steeringDemand);
        if(entity.engine()&&!engine.running())engine.start();
        if(!entity.engine()&&engine.running())engine.stop();
        if(entity.reverse()!=engine.reverse()&&Math.abs(speed)<=.5)engine.direction(entity.reverse(),speed);
        if(entity.lowRange()!=engine.lowRange()&&Math.abs(speed)<=.5)engine.range(entity.lowRange(),speed);
        double omega=0;
        for(var wheel:car.wheels()){
            var axle=wheel.steering()==null?car.chassis():wheel.steering().knuckle();
            var state=owner.physics().state(axle);
            omega+=owner.physics().state(wheel.body()).angularVelocity().subtract(state.angularVelocity())
                .dot(state.rotation().rotate(Vec3.X))/car.wheels().size();
        }
        var output=engine.step(owner.physics().config().fixedStep(),power,omega,speed,hold);
        car.drive(hold||towing?0:output.torquePerWheel()*engine.profile().wheels()/car.wheels().size());
        car.setDriverBraking(hold||entity.driveBrake()>0);
        car.brakeByLoad(400+(hold?24000:0),entity.driveBrake()*350000);
        entity.physicsEngine(output.rpm(),output.gear());
        for(int i=0;i<doors.size();i++){
            int side=i==0?-1:1;
            var h=doors.get(i);
            double target=entity.door(i)?-side*1.36:0;
            owner.physics().setHingeServo(new HingeServo(h,new HingeServoSettings(5000,1800,3000),target));
        }
    }
    private ivf.forge.vehicle.WinterGround.Footprint winter;
    public void afterTick(List<WorldSnapshot> history){
        if(ivf.forge.vehicle.WinterGround.due(entity)){
            if(winter==null)winter=ivf.forge.vehicle.WinterGround.footprint(entity);
            ivf.forge.vehicle.WinterGround.tick(entity,winter,root(),null,mass);
        }
        var burn=engine.takeBurn();
        entity.burnFuel(burn);
        var s=root();
        entity.setDeltaMovement(s.linearVelocity().x()/20,s.linearVelocity().y()/20,s.linearVelocity().z()/20);
        entity.physicsSpeed(s.linearVelocity().length());
        entity.setOnGround(Math.abs(s.linearVelocity().y())<.2);

        entity.syncRiders();
        FieldNetwork.rig(entity,packet());
    }
    public record Pose(Vec3 at,Quat rotation){}
    public record Packet(int entity,UUID uuid,long step,List<Pose> poses,Vec3 velocity,Vec3 omega){}
    Packet packet(){
        var w=owner.physics();var root=root();
        return new Packet(entity.getId(),entity.getUUID(),w.snapshot().step(),
                bodies.stream().map(b->{var s=w.state(b);return new Pose(s.position(),s.rotation());}).toList(),
                root.linearVelocity(),root.angularVelocity());
    }
    public void receive(Packet packet){
        if(!packet.uuid().equals(entity.getUUID())||packet.poses().size()!=bodies.size())return;
        var w=owner.physics();var poses=new LinkedHashMap<String,BodyState>();
        for(int i=0;i<bodies.size();i++){
            var h=bodies.get(i);var p=packet.poses().get(i);
            Vec3 center=p.at().add(p.rotation().rotate(w.definition(h).mass().center()));
            poses.put(h.id(),new BodyState(p.at(),p.rotation(),center,packet.velocity(),packet.omega(),true));
        }
        timeline.accept(List.of(new WorldSnapshot(w.snapshot().worldId(),0,packet.step(),
                packet.step()*w.config().fixedStep(),poses)),Set.copyOf(bodies),owner.arrivalClock());
    }
    public Map<BodyHandle,BodyState> replicaPoses(long tick){
        var shot=timeline.ready(bodies)?timeline.sample(tick,car.chassis().id()).snapshot():owner.physics().snapshot();
        var result=new LinkedHashMap<BodyHandle,BodyState>();
        for(var b:bodies)result.put(b,shot.bodies().get(b.id()));
        return result;
    }
    public void afterClientTick(){entity.syncRiders();}
    public void release(boolean faulted){
        if(!faulted){
            for(var h:doors){owner.physics().removeJoint(h.id());owner.physics().removeBody(h.bodyB());}
            car.close();
        }
    }
    public BodyState rendered(String id,double dt){
        return binding.rendered(dt).bodies().get(id);
    }
}
