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

/** One persistent rig. The articulated rear frame cannot orphan when crossing chunk borders. */
public final class CometRig extends Entity {
    private static final EntityDataAccessor<Integer> CYCLE=SynchedEntityData.defineId(CometRig.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LOAD=SynchedEntityData.defineId(CometRig.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> REAR=SynchedEntityData.defineId(CometRig.class,EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TURN=SynchedEntityData.defineId(CometRig.class,EntityDataSerializers.FLOAT);
    private double speed,drop;
    private int cooldown,steps;
    private Vec3 goal=Vec3.ZERO;
    private float heading;
    public float lastRear,roll,oldRoll,oldCycle;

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
            if(!r.clear(at,yaw,yaw)||!c.getLevel().getEntities(r,r.getBoundingBox().inflate(1),e->e instanceof CometRig).isEmpty()){
                c.getPlayer().displayClientMessage(Component.literal("Нужна свободная площадка под тягач и прицеп."),true);
                return InteractionResult.FAIL;
            }
            if(!c.getLevel().addFreshEntity(r))return InteractionResult.FAIL;
            if(!c.getPlayer().getAbilities().instabuild)c.getItemInHand().shrink(1);
            return InteractionResult.CONSUME;
        }
    }
    @Override protected void defineSynchedData(){
        entityData.define(CYCLE,0);entityData.define(LOAD,1);entityData.define(REAR,0f);entityData.define(TURN,0f);
    }
    public int cycle(){return entityData.get(CYCLE);}
    public int load(){return entityData.get(LOAD);}
    public float rear(){return entityData.get(REAR);}
    public float turn(){return entityData.get(TURN);}
    public static Vec3 dir(float yaw){return Vec3.directionFromRotation(0,yaw);}
    public static Vec3 trailer(Vec3 at,float yaw,float rear){
        return at.subtract(dir(yaw).scale(HITCH)).subtract(dir(rear).scale(LINK));
    }
    public Vec3 pedestal(){return trailer(position(),getYRot(),rear()).subtract(dir(rear()).scale(2.45)).add(0,1.58,0);}
    @Override public AABB getBoundingBoxForCulling(){return getBoundingBox().inflate(15);}
    @Override public boolean isPickable(){return true;}
    @Override public boolean canCollideWith(Entity e){return e instanceof CometRig;}
    @Override protected boolean canAddPassenger(Entity e){return e instanceof Player && !isVehicle();}
    @Override public double getPassengersRidingOffset(){return 1.49;}
    @Override protected void positionRider(Entity e,MoveFunction move){
        Vec3 seat=position().add(dir(getYRot()).scale(2.173)).add(dir(getYRot()+90).scale(.57));
        move.accept(e,seat.x,seat.y+getPassengersRidingOffset()+e.getMyRidingOffset(),seat.z);
    }
    @Override public InteractionResult interact(Player p,InteractionHand hand){
        if(p.isSpectator())return InteractionResult.FAIL;
        if(p.isSecondaryUseActive()&&p.isCreative()&&!isVehicle()&&cycle()==0){
            if(!level().isClientSide)discard();
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if(isVehicle())return InteractionResult.PASS;
        if(!level().isClientSide && !p.startRiding(this))return InteractionResult.FAIL;
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
    private boolean clear(Vec3 at,float yaw,float rear){
        for(int i=-3;i<=3;i+=2){
            if(!space(at.add(dir(yaw).scale(i)),1.28,3.05))return false;
            if(!space(trailer(at,yaw,rear).add(dir(rear).scale(i)),1.18,2.52))return false;
        }
        return true;
    }
    private boolean space(Vec3 v,double half,double h){
        AABB box=new AABB(v.x-half,v.y+.12,v.z-half,v.x+half,v.y+h,v.z+half);
        return level().hasChunksAt(BlockPos.containing(box.minX,box.minY,box.minZ),BlockPos.containing(box.maxX,box.maxY,box.maxZ))
            && level().getWorldBorder().isWithinBounds(box) && !level().getBlockCollisions(this,box).iterator().hasNext();
    }
    private boolean open(){
        return space(pedestal(),1.18,9)&&space(pedestal().add(dir(rear()).scale(2.8)),1.02,6.6);
    }
    public String blocked(){
        if(VehicleSafeZones.safe(this))return "В этой зоне пуск запрещён.";
        if(!onGround()||isInWater())return "Поставьте тягач на суше.";
        if(Math.abs(speed)>=.012)return "Остановите тягач.";
        if(!open())return "Над прицепом препятствие.";
        return "";
    }
    private void notice(Player p,String s){p.displayClientMessage(Component.literal(s),true);}
    public void command(ServerPlayer p,int action){
        if(getFirstPassenger()!=p||!p.isAlive()||p.isSpectator()||cooldown>0)return;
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
    private void drive(Player p){
        float power=p==null||cycle()!=0?0:p.zza;
        float turn=p==null||cycle()!=0?0:p.xxa;
        double target=power*(power>0?.36:.17);
        speed+=Mth.clamp(target-speed,-.018,.012);
        if(power==0)speed*=.84;
        entityData.set(TURN,turn);
        float yaw=getYRot()-(float)(turn*speed*6);
        Vec3 at=position().add(dir(yaw).scale(speed));
        Vec3 toHitch=at.subtract(dir(yaw).scale(HITCH)).subtract(trailer(position(),getYRot(),rear()));
        float articulated=(float)follow(rear(),yaw,Math.toDegrees(Math.atan2(-toHitch.x,toHitch.z)));
        if(Math.abs(speed)>.0001){
            if(clear(at,yaw,articulated)){
                setYRot(yaw);entityData.set(REAR,articulated);setPos(at);
            }else speed=0;
        }
        drop=Math.max(-1,drop-.08);
        move(MoverType.SELF,new Vec3(0,drop,0));
        if(onGround())drop=0;

    }
    @Override public void tick(){
        super.tick();
        if(level() instanceof ServerLevel world){
            if(cooldown>0)cooldown--;
            Player p=getFirstPassenger() instanceof Player rider?rider:null;
            if(p!=null&&p.isSpectator()){p.stopRiding();p=null;}
            drive(p);
            if(cycle()!=0)advance(world,p);
        }else{
            oldRoll=roll;
            if(steps>0){
                Vec3 next=position().lerp(goal,1.0/steps);
                roll+=(float)(next.subtract(position()).dot(dir(getYRot()))/.631);
                setPos(next);setYRot(Mth.rotLerp(1f/steps,getYRot(),heading));steps--;
            }
            if(tickCount==1){lastRear=rear();oldCycle=cycle();}
            else{
                lastRear=Mth.rotLerp(.6f,lastRear,rear());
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
        n.putInt("payload",load());n.putFloat("rear",rear());
    }
    @Override protected void readAdditionalSaveData(CompoundTag n){
        entityData.set(LOAD,Mth.clamp(n.getInt("payload"),0,2));
        entityData.set(REAR,n.getFloat("rear"));
    }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
}
