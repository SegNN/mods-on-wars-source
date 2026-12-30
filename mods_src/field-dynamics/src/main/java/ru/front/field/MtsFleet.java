package ru.front.field;

import com.flpv.vehicledmg.*;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Map;
import mcinterface1201.BuilderEntityExisting;
import mcinterface1201.InterfaceInterface;
import mcinterface1201.WrapperPlayer;
import minecrafttransportsimulator.baseclasses.Damage;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.entities.components.AEntityF_Multipart;
import minecrafttransportsimulator.entities.instances.*;
import minecrafttransportsimulator.mcinterface.IWrapperPlayer;
import minecrafttransportsimulator.packloading.PackParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import ru.front.field.physics.ImpactModel;
import ru.front.field.physics.Winch;

/** MTS 24. Повреждение хранится на BuilderEntity, детали меняются через API паков. */
public final class MtsFleet {
    private static final Map<ServerLevel,Map<Entity,Sample>> MAP=new IdentityHashMap<>();
    private static final class Sample{
        Vec3 pos,velocity;
        long tick=-10,crash=-100,blast=-100;
        Vec3 epicentre;
        double radius,falloff,slope;
        boolean grounded;
        void prevReset(){pos=null;velocity=null;slope=0;epicentre=null;grounded=false;}
    }
    private MtsFleet(){}
    public static EntityVehicleF_Physics vehicle(Entity b){
        return b instanceof BuilderEntityExisting builder&&InterfaceInterface.toInternal(builder) instanceof EntityVehicleF_Physics v&&v.isValid?v:null;
    }
    private static Vec3 vector(Point3D p){return new Vec3(p.x,p.y,p.z);}
    static Vec3 mps(EntityVehicleF_Physics v){return vector(v.motion).scale(v.speedFactor*20);}
    private static boolean ground(EntityVehicleF_Physics v){return v!=null&&!v.definition.motorized.isAircraft&&!v.definition.motorized.isBlimp;}
    private static Sample sample(ServerLevel l,Entity e){return MAP.computeIfAbsent(l,k->new IdentityHashMap<>()).computeIfAbsent(e,k->new Sample());}
    @SubscribeEvent public static void join(EntityJoinLevelEvent e){
        if(e.getLevel() instanceof ServerLevel l&&e.getEntity() instanceof BuilderEntityExisting b)sample(l,b);
    }
    @SubscribeEvent public static void leave(EntityLeaveLevelEvent e){
        if(e.getLevel() instanceof ServerLevel l&&MAP.containsKey(l))MAP.get(l).remove(e.getEntity());
    }
    @SubscribeEvent public static void unload(LevelEvent.Unload e){if(e.getLevel() instanceof ServerLevel l)MAP.remove(l);}
    @SubscribeEvent public static void stop(ServerStoppedEvent e){MAP.clear();}
    private static Entity builder(EntityVehicleF_Physics v){
        return v==null||v.world.isClient()?null:VehicleState.of(v).builder();
    }
    private static boolean device(PartGroundDevice w){
        return w.isValid&&!w.isSpare&&!w.isFake()&&(w.definition.ground.isWheel||w.definition.ground.isTread);
    }
    static boolean wreck(EntityVehicleF_Physics v){
        return v==null||!v.isValid||v.outOfHealth||VehicleState.of(v).isDestroyed();
    }
    public static boolean disabled(EntityVehicleF_Physics v){
        Entity b=builder(v);
        return b!=null&&(Fleet.locked(b)||b.getPersistentData().getCompound("fielddynamics:service").getBoolean("stalled"));
    }
    public static double powerFactor(EntityVehicleF_Physics v){
        Entity b=builder(v);
        if(b==null||!b.getPersistentData().contains("fielddynamics:service",Tag.TAG_COMPOUND))return 1;
        var state=Fleet.data(b);
        if(Fleet.locked(state)||state.getBoolean("stalled"))return 0;
        return ImpactModel.clamp(1-.50*state.getDouble("engine")-.21*state.getDouble("drivetrain")
                              -.17*state.getDouble("heat"),.22,1);
    }
    public static void runOver(ServerPlayer p,Damage d,float lost){
        if(d==null||lost<=0||!(d.damgeSource instanceof PartGroundDevice w)||w.vehicleOn==null)return;
        var v=w.vehicleOn;
        Vec3 vel=mps(v);Vec3 off=p.position().subtract(vector(v.position));
        Medicine.ram(p,lost,Math.max(1,v.currentMass),vel.horizontalDistance(),vel.x*off.z-vel.z*off.x>0);
    }
    public static void blast(EntityVehicleF_Physics v,Point3D centre,double radius,double falloff){
        if(!ground(v)||centre==null||falloff<=0||!Double.isFinite(centre.x+centre.y+centre.z+radius+falloff))return;
        Entity b=builder(v);if(b==null||!(b.level() instanceof ServerLevel l))return;
        Sample s=sample(l,b);
        if(s.blast==l.getGameTime()&&s.falloff>=falloff)return;
        s.blast=l.getGameTime();s.epicentre=vector(centre);s.radius=radius;s.falloff=falloff;
    }
    static CompoundTag missing(Entity e){
        CompoundTag n=Fleet.data(e);
        if(!n.contains("missing",Tag.TAG_COMPOUND))n.put("missing",new CompoundTag());
        return n.getCompound("missing");
    }
    private static String slot(AEntityF_Multipart<?> parent,int i){
        return parent instanceof APart a?VehicleState.slotKey(a)+"_"+i:Integer.toString(i);
    }
    public static boolean slotLocked(AEntityF_Multipart<?> parent,int slot,IWrapperPlayer player){
        if(parent.world.isClient())return false;
        EntityVehicleF_Physics v=parent instanceof EntityVehicleF_Physics value?value:parent instanceof APart a?a.vehicleOn:null;
        Entity b=builder(v);
        if(b==null||!Fleet.locked(b)||!missing(b).contains(slot(parent,slot)))return false;
        if(wreck(v))return true;
        if(player instanceof WrapperPlayer w&&InterfaceInterface.toExternal(w) instanceof ServerPlayer p){
            if(!Fleet.mayRepair(p,b)){Fleet.hint(p,Fleet.reason(b));return true;}
            return false;
        }
        return true;
    }
    /** Не роняем рабочий предмет колеса при уничтожении. Сохраняем только ID и гнездо для новой запчасти. */
    public static boolean detach(PartGroundDevice w){
        if(!device(w)||w.vehicleOn==null||!ground(w.vehicleOn))return false;
        EntityVehicleF_Physics v=w.vehicleOn;
        Entity b=builder(v);if(b==null||!(b.level() instanceof ServerLevel l))return false;
        String key=VehicleState.slotKey(w);
        Sample s=sample(l,b);
        Vec3 at=vector(w.position),out=at.subtract(vector(v.position)).normalize();
        boolean explosion=s.epicentre!=null&&l.getGameTime()-s.blast<=1;
        double r=w.getHeight()*.5;
        var entry=new CompoundTag();
        entry.putString("pack",w.definition.packID);entry.putString("type",w.definition.systemName);
        entry.putString("sub",w.subDefinition.subName==null?"":w.subDefinition.subName);
        entry.putBoolean("track",w.definition.ground.isTread);
        entry.putInt("slot",w.placementSlot);
        Vec3 velocity=mps(v).scale(.05).add(out.scale(explosion?.32:.13)).add(0,explosion?.31:.12,0);
        if(!w.entityOn.parts.contains(w))return false;
        w.entityOn.removePart(w,false,true);
        missing(b).put(key,entry);
        ScrapWheel.spawn(l,at,velocity,r,entry.getBoolean("track"));
        if(!Fleet.locked(b)||Fleet.data(b).getBoolean("arrived"))Fleet.immobilize(b);
        return true;
    }
    private static PartGroundDevice nearest(EntityVehicleF_Physics v,Vec3 at){
        PartGroundDevice best=null;double d=Double.MAX_VALUE;
        for(var p:v.allParts)if(p instanceof PartGroundDevice w&&device(w)){
            double dist=at.distanceToSqr(vector(w.position));
            if(dist<d){best=w;d=dist;}
        }
        return best;
    }
    private static void aftermath(ServerLevel l,Entity b,EntityVehicleF_Physics v,Sample f){
        if(f.epicentre==null)return;
        if(l.getGameTime()-f.blast<=2&&v.towedByConnection==null){
            Vec3 delta=vector(v.position).subtract(f.epicentre);
            PartGroundDevice close=nearest(v,f.epicentre);
            boolean underneath=close!=null&&f.epicentre.y<=close.position.y+.1
                &&vector(close.position).distanceTo(f.epicentre)<close.getHeight()*.57+.61;
            double j=ru.front.field.physics.BlastModel.chassisKick(f.radius,f.falloff,v.currentMass,underneath);
            var a=ru.front.field.physics.BlastModel.reaction(-delta.x,-delta.y-.66,-delta.z,j,underneath,f.radius,0,0);
            double rate=1/(20*Math.max(.015,v.speedFactor));
            v.motion.add(a.x()*rate,a.y()*rate,a.z()*rate);
        }
        PartGroundDevice w=nearest(v,f.epicentre);
        if(w!=null&&l.getGameTime()-f.blast<=2&&f.radius>=1.5&&f.falloff>.15){
            double d=vector(w.position).distanceTo(f.epicentre);
            if(d<w.getHeight()*.55+.68&&f.epicentre.y<=w.position.y+.18){
                detach(w);
            }
        }
        f.epicentre=null;f.crash=l.getGameTime();
    }
    private static void crash(ServerLevel l,Entity b,EntityVehicleF_Physics v,Vec3 p,Sample s,Vec3 speed){
        Vec3 prior=s.velocity,change=prior.subtract(speed);
        double loss=change.horizontalDistance(),sink=-prior.y;
        boolean landing=sink>5.3&&speed.y-prior.y>loss;
        if(!landing&&(loss<3.8||prior.horizontalDistance()<2.4||prior.dot(change)<=0))return;
        if(landing)loss=Math.min(1.35*sink,speed.y-prior.y);
        Vec3 dir=landing?new Vec3(0,-1,0):new Vec3(change.x,0,change.z).normalize();
        Vec3 at=p.add(dir.scale(Math.max(.9,Math.min(3,b.getBbWidth()*.48))));
        PartGroundDevice w=nearest(v,at);
        double near=w==null?0:Math.max(0,1-at.distanceTo(vector(w.position))/3.3);
        boolean tracked=w!=null&&w.definition.ground.isTread;
        double front=.25;
        for(var engine:v.engines)front=Math.max(front,1-at.distanceTo(vector(engine.position))/3.6);
        var n=Fleet.data(b);
        int hits=n.getInt("hits");double wear=n.getDouble("wear");
        var result=ImpactModel.estimate(landing?sink:prior.horizontalDistance(),loss,Math.max(1,v.currentMass),
            landing,tracked,front,near,hits,wear,FieldDynamics.IMPACT.get());
        if(result.severity()<.016)return;
        n.putDouble("cooling",Math.min(1,n.getDouble("cooling")+result.cooling()));
        n.putInt("hits",Math.min(500,hits+1));n.putDouble("wear",Math.min(1,wear+.21*result.severity()));
        n.putDouble("drivetrain",Math.min(1,n.getDouble("drivetrain")+result.transmission()));
        double fraction=Math.min(1,n.getDouble("engine")+result.engine());
        n.putDouble("engine",fraction);
        if(fraction>=1||n.getDouble("drivetrain")>=1)n.putBoolean("stalled",true);
        if(w!=null&&l.random.nextDouble()<result.separationChance())detach(w);
        double scaled=VehicleProfiles.maxHealth(v)*(result.structure()/400.0);
        if(scaled>0)VehicleDamageService.applyHull(v,scaled,null,false);
        VehicleLifecycle.afterDamage(v,null);
        s.crash=l.getGameTime();
    }
    private static void power(EntityVehicleF_Physics v,Entity b,boolean off){
        if(!off)return;
        if(v.throttleVar.currentValue!=0)v.throttleVar.setTo(0,true);
        for(PartEngine motor:v.engines)if(motor.magnetoVar.isActive)motor.magnetoVar.setTo(0,true);
    }
    private static void sample(ServerLevel l,Entity b,EntityVehicleF_Physics v,Sample f){
        long now=l.getGameTime();
        Vec3 pos=vector(v.position),vel=mps(v);
        boolean hasContact=v.groundDeviceCollective!=null&&!v.groundDeviceCollective.groundedGroundDevices.isEmpty();
        Entity x=VehicleState.of(v).builder();
        if(x==null)VehicleState.of(v).setBuilder(b);
        // A stock fatal mine can finish the health model before the next level tick.
        // Leave that loss intact. The struck wheel still breaks off of a surviving wreck.
        boolean wreck=VehicleState.of(v).isDestroyed()||v.outOfHealth;
        if(!wreck||v.isValid)aftermath(l,b,v,f);
        if(wreck){f.prevReset();return;}
        double speed=vel.length(),dt=(now-f.tick)*.05;
        double travel=f.pos==null?0:pos.distanceTo(f.pos);
        boolean valid=f.pos!=null&&!ImpactModel.discontinuity(dt,travel,Math.max(f.velocity.length(),speed));
        if(valid){
            if(Fleet.locked(b))Fleet.towing(b,Fleet.data(b),travel,Math.max(f.velocity.length(),speed),dt,
                v.towedByConnection!=null||Cable.pulled(b));
            if(v.ticksExisted>16&&now-f.crash>8&&v.towedByConnection==null&&FieldDynamics.IMPACT.get()>0
                    &&f.velocity.subtract(vel).lengthSqr()>14.43&&!VehicleDamageService.isProtected(v,null))
                crash(l,b,v,pos,f,vel);
            double rise=(pos.y-f.pos.y)/dt;
            // После выхода последних колёс с уклона MTS может обнулить вертикальную составляющую.
            if(f.grounded&&!hasContact&&f.slope>1.1&&speed>4.5&&vel.y>=-.15&&vel.y<f.slope&&v.towedByConnection==null){
                v.motion.y=Math.min(f.slope,Math.min(7.5,speed*.62))/(20*Math.max(.015,v.speedFactor));
            }
            if(hasContact)f.slope=rise>0?Math.min(8,f.slope*.58+rise*.42):0;
            else f.slope=0;
        }
        f.tick=now;f.pos=pos;f.velocity=vel;f.grounded=hasContact;
        if(!b.getPersistentData().contains("fielddynamics:service",10))return;
        var n=Fleet.data(b);
        if(now%20==0){
            boolean running=false;
            for(var motor:v.engines)if(motor.running){running=true;break;}
            double h=ImpactModel.heat(n.getDouble("heat"),n.getDouble("cooling"),speed,running);
            n.putDouble("heat",h);
            if(h>=1){n.putBoolean("stalled",true);n.putDouble("engine",1);}
        }
        // MTS 24 без части ходовой иногда перестаёт считать трение качения. Сопротивление
        // от сорванной ступицы действует только на земле, не гасит отрыв и не добавляет тягу.
        if(Fleet.locked(n)&&n.contains("missing",Tag.TAG_COMPOUND)&&!n.getCompound("missing").isEmpty()
            &&valid&&v.towedByConnection==null&&hasContact){
            double drag=Winch.dragScale(vel.horizontalDistance(),dt,Cable.pulled(b));
            v.motion.x*=drag;v.motion.z*=drag;
        }
        power(v,b,Fleet.locked(n)||n.getBoolean("stalled"));
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void tick(TickEvent.LevelTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.level instanceof ServerLevel l))return;
        var map=MAP.get(l);
        if(map==null||map.isEmpty())return;
        for(var entry:new ArrayList<>(map.entrySet())){
            Entity b=entry.getKey();
            if(b.isRemoved()){map.remove(b);continue;}
            var v=vehicle(b);
            if(!ground(v)){
                if(v!=null||b.tickCount>200)map.remove(b);
                continue;
            }
            if(v.speedFactor>0&&v.currentMass>0)sample(l,b,v,entry.getValue());
        }
    }
    private static AEntityF_Multipart<?> parent(EntityVehicleF_Physics v,String key){
        int cut=key.lastIndexOf('_');
        if(cut<0)return v;
        String suffix=key.substring(0,cut);
        for(APart p:v.allParts)if(VehicleState.slotKey(p).equals(suffix))return p;
        return null;
    }
    static String report(Entity b){
        var n=Fleet.data(b);
        return "MTS  ·  ДВС "+Fleet.pct(1-n.getDouble("engine"))+"%  ·  КПП "+Fleet.pct(1-n.getDouble("drivetrain"))
            +"%  ·  радиатор "+Fleet.pct(1-n.getDouble("cooling"))+"%  ·  замен "+missing(b).size();
    }
    private static boolean replace(ServerPlayer p,Entity b,EntityVehicleF_Physics v,String key){
        var parts=missing(b);var request=parts.getCompound(key);
        AEntityF_Multipart<?> parent=parent(v,key);int i=request.getInt("slot");
        if(parent==null||i<0||i>=parent.partsInSlots.size()){Fleet.hint(p,"Сначала восстанови крепление");return false;}
        if(parent.partsInSlots.get(i)==null){
            Item cost=request.getBoolean("track")?FieldDynamics.LINK.get():FieldDynamics.WHEEL.get();
            if(!p.getAbilities().instabuild&&Service.find(p,cost).isEmpty()){
                Fleet.hint(p,request.getBoolean("track")?"Нужна новая секция гусеницы":"Нужно запасное колесо");return false;
            }
            var item=PackParser.getItem(request.getString("pack"),request.getString("type"),request.getString("sub"));
            if(item==null||parent.addPartFromStack(item.getNewStack(null),null,i,false,false)==null){
                Fleet.hint(p,"Проверь совместимость детали из контент-пака");return false;
            }
            Service.consume(p,cost);
        }else if(!(parent.partsInSlots.get(i) instanceof PartGroundDevice))return false;
        VehicleState state=VehicleState.of(v);state.setMount(key,0);state.setTire(key,0);
        parts.remove(key);return true;
    }
    private static boolean nearEngine(ServerPlayer p,EntityVehicleF_Physics v){
        if(v.engines.isEmpty())return true;
        for(PartEngine motor:v.engines){
            var delta=vector(motor.position).subtract(p.getEyePosition());
            if(delta.length()<4.25&&delta.normalize().dot(p.getLookAngle())>.79)return true;
        }
        return false;
    }
    static boolean repair(ServerPlayer p,Entity b,int elapsed){
        EntityVehicleF_Physics v=vehicle(b);
        if(v==null||!ground(v)||v.outOfHealth||VehicleState.of(v).isDestroyed()||!p.hasLineOfSight(b))return false;
        if(mps(v).length()>.5){Fleet.hint(p,"Останови технику");return false;}
        if(!Fleet.mayRepair(p,b))return false;
        var n=Fleet.data(b);var parts=missing(b);
        boolean service=n.getBoolean("stalled")||n.getDouble("cooling")>0||n.getDouble("engine")>0||n.getDouble("drivetrain")>0;
        if(parts.isEmpty()&&!service&&!Fleet.locked(n)){Fleet.hint(p,report(b));return false;}
        if(parts.isEmpty()&&service&&!nearEngine(p,v)){Fleet.hint(p,"Подойди к двигателю и смотри под капот");return false;}
        int duration=parts.isEmpty()?160:140;
        if(elapsed%5==0)Fleet.hint(p,(parts.isEmpty()?"Ремонт под капотом":"Замена ходовой")+"  ·  "+Math.min(100,elapsed*100/duration)+"%");
        if(elapsed<duration)return true;
        if(!parts.isEmpty()){
            String key=parts.getAllKeys().iterator().next();
            if(!replace(p,b,v,key))return false;
        }else{
            n.remove("stalled");n.remove("engine");n.remove("drivetrain");n.remove("heat");n.remove("cooling");
            n.putDouble("wear",n.getDouble("wear")*.45);
        }
        if(parts.isEmpty()&&!n.getBoolean("stalled")){
            if(Fleet.locked(n))Fleet.release(b);
            else if(Cable.attached(b))Fleet.dock(b);
        }
        Fleet.hint(p,"Готово  ·  "+report(b));return false;
    }
}
