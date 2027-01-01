package ru.front.field;

import ivf.forge.vehicle.VehicleSafeZones;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.network.NetworkHooks;
import static ru.front.field.CometMotion.*;

/** Rigid six-axle body. Keep the legacy rotation data slot for existing clients. */
public final class CometRig extends Entity {
    private static final EntityDataAccessor<Integer> CYCLE=SynchedEntityData.defineId(CometRig.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LOAD=SynchedEntityData.defineId(CometRig.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> REAR=SynchedEntityData.defineId(CometRig.class,EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TURN=SynchedEntityData.defineId(CometRig.class,EntityDataSerializers.FLOAT);
    private double speed,drop;
    private static final EntityDataAccessor<java.util.Optional<java.util.UUID>> DRIVER=SynchedEntityData.defineId(CometRig.class,EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<java.util.Optional<java.util.UUID>> PASSENGER=SynchedEntityData.defineId(CometRig.class,EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Float> RPM=SynchedEntityData.defineId(CometRig.class,EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> GEAR=SynchedEntityData.defineId(CometRig.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CONTROLS=SynchedEntityData.defineId(CometRig.class,EntityDataSerializers.INT);
    public CometChassis chassis;
    private int input;
    private final java.util.Map<java.util.UUID,Integer> seats=new java.util.HashMap<>();
    public int seat(Entity person){
        if(!hasPassenger(person))return -1;
        if(entityData.get(DRIVER).filter(id->id.equals(person.getUUID())).isPresent())return 0;
        return entityData.get(PASSENGER).filter(id->id.equals(person.getUUID())).isPresent()?1:-1;
    }
    public Player driver(){return getPassengers().stream().filter(e->e instanceof Player && seat(e)==0).map(e->(Player)e).findFirst().orElse(null);}

    private long inputAt=Long.MIN_VALUE;
    public float drivePower(){return level().getGameTime()-inputAt<10?((input&1)!=0?1:0):0;}
    public float driveBrake(){return level().getGameTime()-inputAt<10 && (input&2)!=0?1:0;}
    public float driveTurn(){return level().getGameTime()-inputAt<10?((input&4)!=0?1:0)-((input&8)!=0?1:0):0;}
    private ivf.physics.math.Quat savedRotation;
    public ivf.physics.math.Quat physicsRotation(){
        return savedRotation!=null?savedRotation:ivf.physics.math.Quat.axisAngle(ivf.physics.math.Vec3.Y,Math.toRadians(-getYRot()));
    }
    public boolean engine(){return (entityData.get(CONTROLS)&1)!=0;}
    public boolean reverse(){return (entityData.get(CONTROLS)&64)!=0;}
    public boolean lowRange(){return (entityData.get(CONTROLS)&128)!=0;}
    public float rpm(){return entityData.get(RPM);}
    public int gear(){return entityData.get(GEAR);}
    public void physicsEngine(double rpm,int gear){entityData.set(RPM,(float)rpm);entityData.set(GEAR,gear);}
    public boolean highBeam(){return (entityData.get(CONTROLS)&32)!=0;}
    public boolean parking(){return (entityData.get(CONTROLS)&2)!=0;}
    public boolean lights(){return (entityData.get(CONTROLS)&4)!=0;}
    public boolean door(int side){return (entityData.get(CONTROLS)&(8<<side))!=0;}
    public void physicsTurn(float turn){entityData.set(TURN,turn);}
    public void physicsSpeed(double metersPerSecond){speed=metersPerSecond/20;}
    public void receive(CometChassis.Packet packet){if(chassis!=null)chassis.receive(packet);}
    public void ensureChassis(){
        if(chassis==null)chassis=new CometChassis(this);
    }
    @Override public boolean canBeCollidedWith(){return false;}
    @Override public void remove(RemovalReason reason){
        if(chassis!=null){
            chassis.owner.detachAuxiliary(this,false);chassis=null;
        }
        super.remove(reason);
    }
    public void control(Player p,int action){
        if(p instanceof ServerPlayer server)command(server,action);
    }
    private final int[] nextSwitch=new int[9];
    private int cooldown,steps,lightIdle;
    private Vec3 goal=Vec3.ZERO;
    private float heading;
    public float roll,oldRoll,oldCycle;

    public CometRig(EntityType<? extends CometRig> type,Level world){
        super(type,world);setMaxUpStep(1.05f);
    }
    public static final class Kit extends Item {
        public Kit(){super(new Properties().stacksTo(1));}
        @Override public InteractionResult useOn(UseOnContext c){
            if(c.getClickedFace()!=Direction.UP||c.getPlayer()==null)return InteractionResult.FAIL;
            if(c.getLevel().isClientSide)return InteractionResult.SUCCESS;
            CometRig r=FieldDynamics.RIG.get().create(c.getLevel());
            if(r==null)return InteractionResult.FAIL;
            Vec3 at=Vec3.atBottomCenterOf(c.getClickedPos().above());
            float yaw=c.getRotation();
            r.moveTo(at.x,at.y,at.z,yaw,0);
            r.entityData.set(REAR,yaw);
            if(!r.clear(at,yaw)||!c.getLevel().getEntities(r,r.getBoundingBox().inflate(1),e->e instanceof CometRig).isEmpty()){
                c.getPlayer().displayClientMessage(Component.literal("Нужна свободная площадка под всю машину."),true);
                return InteractionResult.FAIL;
            }
            if(!c.getLevel().addFreshEntity(r))return InteractionResult.FAIL;
            if(!c.getPlayer().getAbilities().instabuild)c.getItemInHand().shrink(1);
            return InteractionResult.CONSUME;
        }
    }
    @Override protected void defineSynchedData(){
        entityData.define(PASSENGER,java.util.Optional.empty());entityData.define(DRIVER,java.util.Optional.empty());entityData.define(RPM,0f);entityData.define(GEAR,1);entityData.define(CONTROLS,2);entityData.define(CYCLE,0);entityData.define(LOAD,1);entityData.define(REAR,0f);entityData.define(TURN,0f);
    }
    public int cycle(){return entityData.get(CYCLE);}
    public int load(){return entityData.get(LOAD);}
    public float rear(){return getYRot();}
    public float turn(){return entityData.get(TURN);}
    public static Vec3 dir(float yaw){return Vec3.directionFromRotation(0,yaw);}
    public Vec3 pedestal(){return position().add(dir(getYRot()).scale(slide(1)+.82)).add(0,1.58,0);}
    @Override public AABB getBoundingBoxForCulling(){return getBoundingBox().inflate(15);}
    @Override public boolean isPickable(){return true;}
    @Override public boolean canCollideWith(Entity e){return false;}
    @Override protected boolean canAddPassenger(Entity e){return e instanceof Player && getPassengers().size()<2;}
    @Override public double getPassengersRidingOffset(){return 1.28;}
    public double steeringWheel(double partial){
        if(chassis==null)return 0;
        var front=chassis.car.wheels().stream().filter(w->Math.abs(w.definition().hub().z()-CometMotion.axle(0))<.001)
            .map(w->new ivf.humvee.HumveeSteeringVisual.Knuckle(w.steering().knuckle().id(),w.definition().hub().x())).toList();
        var spec=new ivf.humvee.HumveeSteeringVisual.Spec(ivf.physics.math.Vec3.ZERO,ivf.physics.math.Vec3.Z,
            8.55,Math.toRadians(21),3.5);
        return ivf.humvee.HumveeSteeringVisual.angle(spec,chassis.binding().rendered(partial),chassis.car.chassis().id(),front);
    }
    public void syncRiders(){for(var p:getPassengers())positionRider(p,Entity::setPos);}
    @Override protected void positionRider(Entity e,MoveFunction move){
        int seatIndex=seat(e);
        if(chassis!=null){
            var root=chassis.root();
            var at=root.worldPoint(new ivf.physics.math.Vec3(seatIndex==1?.86:-.86,
                    getPassengersRidingOffset()+e.getMyRidingOffset(),2.453));
            move.accept(e,at.x(),at.y(),at.z());return;
        }
        Vec3 seat=position().add(dir(getYRot()).scale(2.453)).add(dir(getYRot()+90).scale(seatIndex==1?-.86:.86));
        move.accept(e,seat.x,seat.y+getPassengersRidingOffset()+e.getMyRidingOffset(),seat.z);
    }
    @Override public Vec3 getDismountLocationForPassenger(net.minecraft.world.entity.LivingEntity passenger){
        int seat=seat(passenger);
        var side=dir(getYRot()+(seat==1?-90:90));
        for(int i=0;i<4;i++){
            Vec3 out=position().add(0,.35,0).add(dir(getYRot()).scale(2.65)).add(side.scale(2.3+i*.4));
            if(level().noCollision(passenger,passenger.getDimensions(passenger.getPose()).makeBoundingBox(out)))
                return out;
        }
        return super.getDismountLocationForPassenger(passenger);
    }
    @Override public InteractionResult interact(Player p,InteractionHand hand){
        if(p.isSpectator())return InteractionResult.FAIL;
        if(p.isSecondaryUseActive()&&p.isCreative()&&p.getItemInHand(hand).is(Items.BARRIER)&&!isVehicle()&&cycle()==0){
            if(!level().isClientSide)discard();
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if(p.isSecondaryUseActive()){
            var delta=p.position().subtract(position());
            var right=dir(getYRot()-90);
            int side=delta.dot(right)<0?0:1;
            if(!level().isClientSide)command((ServerPlayer)p,14+side);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if(getPassengers().size()>=2)return InteractionResult.PASS;
        if(!level().isClientSide){
            ensureChassis();
            var root=chassis.root();
            var point=root.rotation().conjugate().rotate(new ivf.physics.math.Vec3(p.getX(),p.getY(),p.getZ()).subtract(root.position()));
            if(Boolean.getBoolean("comet.qa"))System.out.println("COMETQA board point="+point+" slots="+seats.size()+" speed="+speed+" other="+(p.getVehicle()!=null));
            if(Math.abs(point.z()-2.82)>2.0||Math.abs(point.x())>4.5||Math.abs(point.y())>3){
                notice(p,"Подойдите к двери кабины.");return InteractionResult.FAIL;
            }
            int seat=point.x()<0?0:1;
            if(seats.containsValue(seat)){notice(p,"Это место занято.");return InteractionResult.FAIL;}
            if(Math.abs(speed)>.08){notice(p,"Дождитесь остановки машины.");return InteractionResult.FAIL;}
            seats.put(p.getUUID(),seat);
            entityData.set(seat==0?DRIVER:PASSENGER,java.util.Optional.of(p.getUUID()));
            entityData.set(CONTROLS,entityData.get(CONTROLS)|(8<<seat));
            if(!p.startRiding(this)){notice(p,"Не удалось занять место в кабине.");seats.remove(p.getUUID());if(seat>=0)entityData.set(seat==0?DRIVER:PASSENGER,java.util.Optional.empty());return InteractionResult.FAIL;}
            if(seat==0&&!engine()){
                entityData.set(CONTROLS,entityData.get(CONTROLS)|1);
                playSound(ivf.forge.vehicle.VehicleRegistry.START.get(),.8f,1);
            }
            ((ServerPlayer)p).connection.send(new net.minecraft.network.protocol.game.ClientboundSetPassengersPacket(this));
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
    @Override protected void removePassenger(Entity passenger){
        int seat=seat(passenger);
        super.removePassenger(passenger);
        seats.remove(passenger.getUUID());
        if(seat>=0)entityData.set(seat==0?DRIVER:PASSENGER,java.util.Optional.empty());
        if(!level().isClientSide&&seat>=0&&seat<2)entityData.set(CONTROLS,entityData.get(CONTROLS)|(8<<seat));
    }
    private boolean clear(Vec3 at,float yaw){
        Vec3 front=dir(yaw);
        for(int z=-11;z<=3;z+=2){
            if(!space(at.add(front.scale(z)),1.57,z==3?3.18:4.15))return false;
        }
        return space(at.add(front.scale(-11.67)),1.01,4.1);
    }
    private boolean space(Vec3 v,double half,double h){
        AABB box=new AABB(v.x-half,v.y+.12,v.z-half,v.x+half,v.y+h,v.z+half);
        return level().hasChunksAt(BlockPos.containing(box.minX,box.minY,box.minZ),BlockPos.containing(box.maxX,box.maxY,box.maxZ))
            && level().getWorldBorder().isWithinBounds(box) && !level().getBlockCollisions(this,box).iterator().hasNext();
    }
    private boolean open(){
        // Keep the entire animated model clear of roofs and overhanging blocks.
        Vec3 axis=dir(getYRot());
        for(int i=0;i<=7;i++){
            double z=i*2;
            if(!space(position().add(0,.8,0).add(axis.scale(slide(1)+z)),1.07,
                    3.98+Math.sqrt(Math.max(0,14*14-z*z))))return false;
        }
        return true;
    }
    public String blocked(){
        if(VehicleSafeZones.safe(this))return "В этой зоне пуск запрещён.";
        if(!onGround()||isInWater())return "Поставьте тягач на суше.";
        if(Math.abs(speed)>=.012)return "Остановите тягач.";
        if(!open())return "Над машиной препятствие.";
        return "";
    }
    private void notice(Player p,String s){p.displayClientMessage(Component.literal(s),true);if(Boolean.getBoolean("comet.qa"))System.out.println("COMETQA notice "+s);}
    public void command(ServerPlayer p,int action){
        if(!p.isAlive()||p.isSpectator())return;
        if(action>=32&&action<48){
            if(driver()==p){input=action-32;inputAt=level().getGameTime();}
            return;
        }
        if(action>=10 && action<=18){
            if(action==14||action==15){
                if(p.getVehicle()!=this&&p.distanceToSqr(this)>100)return;
            }else if(action==16){
                if(p.getVehicle()!=this)return;
            }else if(driver()!=p)return;
            int index=action-10;
            if(tickCount<nextSwitch[index])return;
            nextSwitch[index]=tickCount+(action==13?10:2);
        }else if(action<0||action>4||cooldown>0)return;
        if(action==16){
            if(p.getVehicle()!=this)return;
            if(seat(p)==1){
                entityData.set(CONTROLS,entityData.get(CONTROLS)^16);
                playSound(door(1)?ivf.forge.vehicle.VehicleRegistry.DOOR_OPEN.get():ivf.forge.vehicle.VehicleRegistry.DOOR_CLOSE.get(),.7f,1);
                return;
            }
            boolean close=door(0)||door(1);
            entityData.set(CONTROLS,close?entityData.get(CONTROLS)&~24:entityData.get(CONTROLS)|24);
            playSound(close?ivf.forge.vehicle.VehicleRegistry.DOOR_CLOSE.get():ivf.forge.vehicle.VehicleRegistry.DOOR_OPEN.get(),.7f,1);
            return;
        }
        if(action>=14&&action<=15){
            if(p.getVehicle()!=this&&p.distanceToSqr(this)>100)return;
            entityData.set(CONTROLS,entityData.get(CONTROLS)^(8<<(action-14)));
            playSound(door(action-14)?ivf.forge.vehicle.VehicleRegistry.DOOR_OPEN.get():ivf.forge.vehicle.VehicleRegistry.DOOR_CLOSE.get(),.7f,1);
            return;
        }
        if(driver()!=p)return;
        if(action==17||action==18){
            if(Math.abs(speed*20)>.5){notice(p,"Остановитесь для переключения трансмиссии.");return;}
            entityData.set(CONTROLS,entityData.get(CONTROLS)^(action==17?64:128));
            return;
        }
        if(action==12){
            var from=highBeam()?ivf.humvee.light.LightMode.HIGH:lights()?ivf.humvee.light.LightMode.LOW:ivf.humvee.light.LightMode.OFF;
            var next=from.next();
            if(!ivf.humvee.light.LightRules.accepts(0,engine(),false,next)){
                notice(p,"Для фар включите двигатель.");return;
            }
            entityData.set(CONTROLS,(entityData.get(CONTROLS)&~36)|(next.on()?4:0)|(next==ivf.humvee.light.LightMode.HIGH?32:0));
            return;
        }
        if(action>=10&&action<=12){
            entityData.set(CONTROLS,entityData.get(CONTROLS)^(1<<(action-10)));
            if(action==10)playSound(engine()?ivf.forge.vehicle.VehicleRegistry.START.get():ivf.forge.vehicle.VehicleRegistry.STOP.get(),.8f,1);
            return;
        }
        if(action==13){playSound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.get(),2,.65f);return;}
        cooldown=5;
        if(action==0){
            if(cycle()>0&&cycle()<RAISE+FLASH)fold();
            return;
        }
        if(cycle()!=0)return;
        if(action==1||action==2){
            if(load()!=0){notice(p,"На платформе уже есть ракета.");return;}
            Item item=(action==1?FieldDynamics.COMET:FieldDynamics.AURORA).get();
            if(!p.isCreative()){
                ItemStack stack=p.getInventory().items.stream().filter(s->s.is(item)).findFirst().orElse(ItemStack.EMPTY);
                if(stack.isEmpty()){notice(p,"Нет выбранной ракеты в инвентаре.");return;}
                stack.shrink(1);
            }
            entityData.set(LOAD,action);playSound(SoundEvents.IRON_TRAPDOOR_CLOSE,1,.62f);
        }else if(action==3 && load()!=0){
            String reason=blocked();
            if(!reason.isEmpty()){notice(p,reason);return;}
            entityData.set(CYCLE,1);playSound(SoundEvents.PISTON_EXTEND,1,.55f);
        }else if(action==4 && load()!=0){
            if(!p.isCreative())p.getInventory().placeItemBackInInventory(new ItemStack((load()==1?FieldDynamics.COMET:FieldDynamics.AURORA).get()));
            entityData.set(LOAD,0);playSound(SoundEvents.IRON_TRAPDOOR_OPEN,1,.75f);
        }
    }
    private void fold(){
        entityData.set(CYCLE,-Math.min(RAISE,cycle()));
        playSound(SoundEvents.PISTON_CONTRACT,.85f,.6f);
    }
    private void advance(ServerLevel world,Player p){
        int n=cycle();
        if(n<0){entityData.set(CYCLE,n+1);return;}
        if(n<RAISE+FLASH){
            if(p==null||!blocked().isEmpty()){fold();return;}
            if(n==RAISE)playSound(SoundEvents.IRON_DOOR_CLOSE,1,.64f);
            if(n==RAISE+FLASH-1){
                if(!CometFlight.start(world,this,p)){fold();return;}
                entityData.set(LOAD,0);
            }
        }
        entityData.set(CYCLE,n>=RAISE+FLASH+RESET?0:n+1);
    }
    @Override public void tick(){
        super.tick();
        if(level() instanceof ServerLevel world){
            if(cooldown>0)cooldown--;
            Player p=driver();
            lightIdle=p==null?Math.min(2400,lightIdle+1):0;
            var mode=highBeam()?ivf.humvee.light.LightMode.HIGH:lights()?ivf.humvee.light.LightMode.LOW:ivf.humvee.light.LightMode.OFF;
            var light=ivf.humvee.light.LightRules.tick(mode,engine()?0:1,lightIdle,false);
            if(light!=mode)entityData.set(CONTROLS,entityData.get(CONTROLS)&~36);
            if(p!=null&&p.isSpectator()){p.stopRiding();p=null;}
            ensureChassis();
            if(cycle()!=0)advance(world,p);
        }else{
            ensureChassis();
            oldRoll=roll;
            if(steps>0){
                Vec3 next=position().lerp(goal,1.0/steps);
                roll+=(float)(next.subtract(position()).dot(dir(getYRot()))/WHEEL);
                setPos(next);setYRot(Mth.rotLerp(1f/steps,getYRot(),heading));steps--;
            }
            if(tickCount==1){oldCycle=cycle();}
            else{
                if(cycle()<0 && oldCycle>0)oldCycle=-Math.min(oldCycle,RAISE);
                if(cycle()==0 && oldCycle>RAISE)oldCycle=0;
                oldCycle+=Mth.clamp(cycle()-oldCycle,-2,2);
            }
        }
    }
    @Override public void lerpTo(double x,double y,double z,float a,float b,int n,boolean teleport){
        goal=new Vec3(x,y,z);heading=a;steps=2;
    }
    @Override protected void addAdditionalSaveData(CompoundTag n){
        if(chassis!=null){
            var q=chassis.root().rotation();
            n.putDouble("qx",q.x());n.putDouble("qy",q.y());n.putDouble("qz",q.z());n.putDouble("qw",q.w());
        }
        n.putInt("controls",entityData.get(CONTROLS));n.putInt("payload",load());n.putFloat("rear",rear());
    }
    @Override protected void readAdditionalSaveData(CompoundTag n){
        if(n.contains("qw")){
            double x=n.getDouble("qx"),y=n.getDouble("qy"),z=n.getDouble("qz"),w=n.getDouble("qw");
            double norm=Math.sqrt(x*x+y*y+z*z+w*w);
            if(Double.isFinite(norm)&&norm>.01)savedRotation=new ivf.physics.math.Quat(x/norm,y/norm,z/norm,w/norm);
        }
        entityData.set(CONTROLS,n.contains("controls")?n.getInt("controls")&255:2);
        entityData.set(LOAD,Mth.clamp(n.getInt("payload"),0,2));
        entityData.set(REAR,getYRot());
    }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
}
