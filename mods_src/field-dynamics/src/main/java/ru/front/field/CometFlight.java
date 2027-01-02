package ru.front.field;

import ivf.forge.vehicle.VehicleSafeZones;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.network.NetworkHooks;
import static ru.front.field.CometMotion.*;

/** Short-lived server-owned effect. Never loads terrain or resumes a flight after saving. */
public final class CometFlight extends Entity implements net.minecraftforge.entity.IEntityAdditionalSpawnData {
    private static final EntityDataAccessor<Boolean> HEAVY=SynchedEntityData.defineId(CometFlight.class,EntityDataSerializers.BOOLEAN);
    private static final SoundEvent RISE=SoundEvent.createFixedRangeEvent(FieldDynamics.key("comet.rise"),90);
    private Vec3 origin=Vec3.ZERO,forward=Vec3.ZERO,goal,impactPoint;
    private float pitch;
    private int steps;
    private boolean cloudStarted;
    private Player owner;
    private final Vec3[] wake=new Vec3[28];
    public Vec3 wake(int age){return wake[age];}
    public int wakeSize(){return wake.length;}
    public CometFlight(EntityType<? extends CometFlight> t,Level w){super(t,w);noPhysics=true;}
    public boolean heavy(){return false;}
    @Override protected void defineSynchedData(){entityData.define(HEAVY,false);}
    public static boolean start(ServerLevel w,CometRig rig,Player player){
        CometFlight f=FieldDynamics.FLIGHT.get().create(w);
        if(f==null)return false;
        f.entityData.set(HEAVY,false);
        if(rig.target()==null)return false;
        f.owner=player;
        f.origin=rig.pedestal().subtract(CometRig.dir(rig.rear()).scale(.82));
        f.impactPoint=Vec3.atCenterOf(rig.target());
        Vec3 heading=f.impactPoint.subtract(f.origin).multiply(1,0,1).normalize();f.forward=heading;
        float yaw=(float)Math.toDegrees(Math.atan2(-heading.x,heading.z));
        f.moveTo(f.origin.x,f.origin.y,f.origin.z,yaw,-90);
        if(!w.addFreshEntity(f))return false;
        return true;
    }
    public static final int EXIT=28;
    private static final double RIM=height(1)+11.421-1.58;
    private Vec3 mouth;
    private int joinedAt;
    public int age(){return joinedAt+tickCount;}
    // Observers joining mid-animation use the original rim and phase.
    @Override public void writeSpawnData(net.minecraft.network.FriendlyByteBuf buf){
        buf.writeVarInt(tickCount);
        buf.writeDouble(origin.x);buf.writeDouble(origin.y+RIM);buf.writeDouble(origin.z);
    }
    @Override public void readSpawnData(net.minecraft.network.FriendlyByteBuf buf){
        joinedAt=buf.readVarInt();
        mouth=new Vec3(buf.readDouble(),buf.readDouble(),buf.readDouble());
    }
    public Vec3 mouth(){return mouth;}
    public Vec3 launchBase(){return mouth==null?null:mouth.add(0,-RIM+.35,0);}
    public Vec3 visual(Vec3 actual,double age){return actual;}
    private void vent(ServerLevel level){
        var at=origin.add(0,RIM,0);
        if(tickCount==EXIT+1)level.playSound(null,at.x,at.y,at.z,RISE,SoundSource.BLOCKS,1.55f,heavy()?.83f:1.04f);

    }
    private Vec3 frame(int tick){
        double t=Math.min(1,(double)tick/duration(heavy()));
        double range=impactPoint.subtract(origin).horizontalDistance();
        return origin.add(forward.scale(range*horizontal(t))).add(0,vertical(t,impactPoint.y-origin.y),0);
    }
    private void update(ServerLevel w){
        if(tickCount>duration(heavy())||origin==Vec3.ZERO){discard();return;}
        if(tickCount>EXIT&&tickCount<=EXIT+15)vent(w);
        Vec3 next=frame(tickCount);
        Vec3 delta=next.subtract(position());
        setXRot((float)-Math.toDegrees(Math.atan2(delta.y,delta.horizontalDistance())));
        Vec3 tip=next.add(delta.normalize().scale(ROCKET_LENGTH));
        if(!w.hasChunksAt(blockPosition(),BlockPos.containing(tip))||!w.getWorldBorder().isWithinBounds(BlockPos.containing(tip))
            ||w.isOutsideBuildHeight(BlockPos.containing(next))){discard();return;}
        var hit=w.clip(new ClipContext(position(),tip,ClipContext.Block.COLLIDER,ClipContext.Fluid.ANY,this));
        if(hit.getType()==HitResult.Type.BLOCK){
            Vec3 at=hit.getLocation();
            setPos(at);
            if(!VehicleSafeZones.safe(this)){
                w.sendParticles(ParticleTypes.FLASH,at.x,at.y+.6,at.z,1,0,0,0,0);
                w.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,at.x,at.y+.5,at.z,40,1.3,.5,1.3,.075);
                w.explode(owner!=null&&owner.level()==w?owner:null,at.x,at.y,at.z,heavy()?4.6f:3.1f,Level.ExplosionInteraction.NONE);
            }
            discard();return;
        }
        setPos(next);
    }
    @Override public void tick(){
        super.tick();
        if(level() instanceof ServerLevel s){update(s);return;}
        Vec3 old=position();
        System.arraycopy(wake,0,wake,1,wake.length-1);
        int age=age();
        wake[0]=age>EXIT?visual(old,age-1):null;
        if(steps>0){
            setPos(old.lerp(goal,1d/steps));
            setXRot(Mth.rotLerp(1f/steps,getXRot(),pitch));steps--;
        }
        if(age<=EXIT)return;
        if(!cloudStarted){
            cloudStarted=true;
            if(age<EXIT+25)ru.front.field.client.CometSmoke.launch(launchBase());
        }
        ru.front.field.client.CometSmoke.trail(old,position(),Vec3.directionFromRotation(getXRot(),getYRot()),age-EXIT);
    }
    @Override public void lerpTo(double x,double y,double z,float a,float b,int n,boolean teleport){
        goal=new Vec3(x,y,z);pitch=b;setYRot(a);steps=2;
    }
    @Override public boolean shouldRenderAtSqrDistance(double distance){return distance<512d*512;}
    @Override public AABB getBoundingBoxForCulling(){
        var box=getBoundingBox().inflate(40);
        return mouth!=null&&age()<EXIT+110?box.minmax(new AABB(mouth,launchBase()).inflate(16)):box;
    }
    @Override protected void addAdditionalSaveData(CompoundTag n){/* noSave entity */}
    @Override protected void readAdditionalSaveData(CompoundTag n){discard();}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
}
