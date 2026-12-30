package ru.front.field;

import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeDamage.Part;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import ru.front.field.physics.Rolling;

public final class ScrapWheel extends Entity {
    private static final EntityDataAccessor<Boolean> TRACK=SynchedEntityData.defineId(ScrapWheel.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> RADIUS=SynchedEntityData.defineId(ScrapWheel.class,EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TILT=SynchedEntityData.defineId(ScrapWheel.class,EntityDataSerializers.FLOAT);
    private int age,steps;
    private double tx,ty,tz;
    private float yaw,roll;
    public ScrapWheel(EntityType<? extends ScrapWheel> type,Level l){super(type,l);}
    @Override protected void defineSynchedData(){
        entityData.define(TRACK,false);entityData.define(RADIUS,.43f);entityData.define(TILT,0f);
    }
    public boolean tracked(){return entityData.get(TRACK);}
    public float radius(){return entityData.get(RADIUS);}
    public float tilt(){return entityData.get(TILT);}
    @Override public EntityDimensions getDimensions(Pose p){
        float r=radius();
        return EntityDimensions.scalable(1.65f*r,tracked()?.27f:Math.max(.18f,2*r*(1-.69f*tilt())));
    }
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key){
        super.onSyncedDataUpdated(key);
        if(key==RADIUS||key==TILT||key==TRACK)refreshDimensions();
    }
    public static void spawn(ServerLevel l,Vec3 at,Vec3 velocity,double r,boolean track){
        if(!l.hasChunkAt(net.minecraft.core.BlockPos.containing(at)))return;
        if(l.getEntitiesOfClass(ScrapWheel.class,new net.minecraft.world.phys.AABB(at,at).inflate(48)).size()>=48)return;
        var part=new ScrapWheel(FieldDynamics.SCRAP.get(),l);
        part.entityData.set(TRACK,track);
        part.entityData.set(RADIUS,(float)Math.max(.28,Math.min(.76,r)));
        part.setPos(at.x,at.y-part.getBbHeight()*.45,at.z);
        part.setDeltaMovement(velocity.length()>2.4?velocity.normalize().scale(2.4):velocity);
        part.setYRot((float)Math.toDegrees(Math.atan2(-velocity.x,velocity.z)));
        l.addFreshEntity(part);
    }
    /** Jolt продолжает двигать штатный отрыв вплоть до замены. Раньше ремонт просто удалял это тело. */
    public static void preserve(HumveeEntity v,Part part){
        if(!part.wheel()||!v.damageState().broken(part)||!(v.level() instanceof ServerLevel l))return;
        var phys=VehicleWorld.get(l).physics();
        for(var wheel:v.rig().car().wheels()){
            if(!wheel.definition().id().equals(part.id)||v.rig().car().attached(wheel))continue;
            var state=phys.state(wheel.body());var p=state.position();var velocity=state.linearVelocity();
            spawn(l,new Vec3(p.x(),p.y(),p.z()),new Vec3(velocity.x(),velocity.y(),velocity.z()).scale(.05),v.variant().profile().wheelRadius(),false);
            break;
        }
    }
    @Override public void tick(){
        super.tick();
        if(level().isClientSide){
            if(steps>0){
                setPos(getX()+(tx-getX())/steps,getY()+(ty-getY())/steps,getZ()+(tz-getZ())/steps);
                setYRot(getYRot()+net.minecraft.util.Mth.wrapDegrees(yaw-getYRot())/steps);
                setXRot(getXRot()+net.minecraft.util.Mth.wrapDegrees(roll-getXRot())/steps);
                steps--;
            }
            return;
        }
        if(++age>=12000||getY()<level().getMinBuildHeight()-6){discard();return;}
        Vec3 before=getDeltaMovement().add(0,isInWater()?-.007:-.032,0);
        if(isInWater())before=before.scale(.75);
        Vec3 prev=position();
        move(MoverType.SELF,before);
        Vec3 moved=position().subtract(prev);
        boolean down=onGround()&&before.y<=0;
        var next=Rolling.update(before.x,before.y,before.z,Math.abs(moved.x-before.x)>.0001,down,
                                Math.abs(moved.z-before.z)>.0001,tracked());
        double speed=Math.hypot(next.x(),next.z());
        if(speed>.015)setYRot((float)Math.toDegrees(Math.atan2(-next.x(),next.z())));
        if(!next.stopped())setXRot((float)((getXRot()+Math.toDegrees(moved.horizontalDistance()/radius()))%360));
        if(!tracked()&&down&&speed<.055&&tilt()<1)entityData.set(TILT,Math.min(1,tilt()+.068f));
        if(next.bounce())playSound(tracked()?SoundEvents.ANVIL_LAND:SoundEvents.WOOD_FALL,.38f,tracked()?.8f:.53f);
        setDeltaMovement(next.x(),next.y(),next.z());
    }
    @Override public void lerpTo(double x,double y,double z,float a,float b,int n,boolean teleport){
        tx=x;ty=y;tz=z;yaw=a;roll=b;steps=Math.max(1,Math.min(n,3));
    }
    @Override public boolean isPickable(){return false;}
    @Override protected void addAdditionalSaveData(CompoundTag n){
        n.putInt("age",age);n.putBoolean("track",tracked());n.putFloat("radius",radius());n.putFloat("tilt",tilt());
    }
    @Override protected void readAdditionalSaveData(CompoundTag n){
        age=n.getInt("age");entityData.set(TRACK,n.getBoolean("track"));entityData.set(RADIUS,Math.max(.28f,Math.min(.76f,n.getFloat("radius"))));
        entityData.set(TILT,Math.max(0,Math.min(1,n.getFloat("tilt"))));
    }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
}
