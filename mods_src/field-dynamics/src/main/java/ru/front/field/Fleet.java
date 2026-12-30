package ru.front.field;
import com.flpv.inbound.compat.VehicleCombat;

import ivf.forge.vehicle.BallisticDamage;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.TowRopes;
import ivf.forge.vehicle.TrackedBallistics;
import ivf.forge.vehicle.TrackedBallistics.Module;
import ivf.forge.vehicle.VehicleSafeZones;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.Welding;
import ivf.humvee.HumveeDamage.Part;
import ivf.humvee.HumveeInspectionLayout;
import ivf.humvee.ImpactWatch;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import ru.front.field.physics.ImpactModel;
import ru.front.field.physics.Recovery;

public final class Fleet {
    private static final String KEY="fielddynamics:service";
    private static final Map<ServerLevel,Map<Entity,Frame>> ACTIVE=new IdentityHashMap<>();
    private static final int CAR_MASK, TANK_MASK=TrackedBallistics.bit(Module.LEFT_TRACK)
            |TrackedBallistics.bit(Module.RIGHT_TRACK)|TrackedBallistics.bit(Module.ENGINE);
    static {
        int mask=Part.ENGINE.bit()|Part.TRANSMISSION.bit();
        for(Part part:Part.values())if(part.wheel())mask|=part.bit();
        CAR_MASK=mask;
    }
    private static final class Frame {
        long lastCrash=-100,lastTow=-100,tick=-100;
        ru.front.field.physics.BlastModel.PushHistory pushes;
        Vec3 prev;
        double speed;
        boolean blast,mine;
        int previousMask;
        ImpactWatch watch;
        final ImpactModel.Landing fall=new ImpactModel.Landing();
        ImpactWatch.Impact pending;
        void offer(ImpactWatch.Impact impact) {
            if(impact==null||impact.kind()==ImpactWatch.Kind.SCRAPE)return;
            if(pending==null||impact.deltaV()>pending.deltaV())pending=impact;
        }
    }
    private Fleet(){}
    private static boolean ground(Entity e){return e instanceof HumveeEntity || e instanceof Bmp2Entity;}
    private static boolean healthyRig(Entity e){
        if(e.isRemoved())return false;
        VehicleWorld w=VehicleWorld.get(e.level());
        if(e instanceof HumveeEntity h)return !h.doomed()&&!h.displayMode()&&!h.exhibit()&&!h.displayFrozen()&&w.contains(h);
        return e instanceof Bmp2Entity b&&!b.doomed()&&!b.displayMode()&&!b.exhibit()&&!b.displayFrozen()&&w.hasAuxiliary(b);
    }
    private static Frame frame(ServerLevel l,Entity v){
        return ACTIVE.computeIfAbsent(l,k->new IdentityHashMap<>()).computeIfAbsent(v,k->new Frame());
    }
    @SubscribeEvent public static void join(EntityJoinLevelEvent event){
        if(event.getLevel() instanceof ServerLevel l&&ground(event.getEntity()))frame(l,event.getEntity());
    }
    @SubscribeEvent public static void leave(EntityLeaveLevelEvent event){
        if(event.getLevel() instanceof ServerLevel l&&ACTIVE.containsKey(l))ACTIVE.get(l).remove(event.getEntity());
    }
    @SubscribeEvent public static void unload(LevelEvent.Unload event){
        if(event.getLevel() instanceof ServerLevel l)ACTIVE.remove(l);
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent event){ACTIVE.clear();}
    public static void contact(Entity v,ImpactWatch.Impact impact){
        if(v.level() instanceof ServerLevel l&&ground(v)&&!v.isRemoved())frame(l,v).offer(impact);
    }
    private static int broken(Entity v){
        if(v instanceof HumveeEntity h)return h.damageState().brokenMask()&CAR_MASK;
        if(v instanceof Bmp2Entity b)return b.damageMask()&TANK_MASK;
        return 0;
    }
    /** До штатного расчёта взрыва запоминаем только состояние ходовой. Урон остаётся за IVF. */
    public static void beforeBlast(Entity v,boolean underneath){
        if(!(v.level() instanceof ServerLevel l)||!ground(v)||v.isRemoved()||VehicleSafeZones.safe(v))return;
        Frame f=frame(l,v);
        if(!f.blast)f.previousMask=broken(v);
        f.mine|=underneath;
        f.blast=true;
    }
    /** Толчок идёт через родную динамику IVF. VehicleWorld сам реплицирует его локальному водителю. */
    public static boolean wave(Entity v,Vec3 centre,double radius,double share,boolean underside){
        return wave(v,centre,radius,share,underside,null);
    }
    public static boolean wave(Entity v,Vec3 centre,double power,double share,boolean underside,DamageSource source){
        if(centre==null||!(v.level() instanceof ServerLevel l)||!ground(v)||!healthyRig(v)||VehicleSafeZones.safe(v))return false;
        Frame f=frame(l,v);
        var sim=VehicleWorld.get(l);
        var body=v instanceof HumveeEntity h?h.rig().car().chassis():((Bmp2Entity)v).rig().hull();
        var state=sim.physics().state(body);
        double mass=v instanceof HumveeEntity h?h.variant().curbMass():((Bmp2Entity)v).spec().mass();
        Vec3 com=state.centerOfMass(),origin=state.position();
        double x=centre.x()-origin.x(),z=centre.z()-origin.z(),dy=centre.y()-com.y();
        if(!Double.isFinite(x+dy+z+power+share)||power<=0)return false;
        if(share<0){
            var box=v.getBoundingBox();
            double gap=Math.sqrt(box.distanceToSqr(new net.minecraft.world.phys.Vec3(centre.x(),centre.y(),centre.z())));
            if(gap>=2*power)return false;
            double mask=net.minecraft.world.level.Explosion.getSeenPercent(
                new net.minecraft.world.phys.Vec3(centre.x(),centre.y()+.06,centre.z()),v);
            double full=Math.min(.99,power*.80);
            share=Math.pow(1-Math.max(0,gap-full)/(2*power-full),2)*(.16+.84*mask);
        }
        Vec3 across=state.rotation().rotate(Vec3.X);
        double len=Math.hypot(across.x(),across.z());
        double c=len>.01?across.x()/len:1,s=len>.01?across.z()/len:0;
        double localX=x*c+z*s,localZ=z*c-x*s;
        underside|=dy<-.42&&Math.abs(localX)<.78&&Math.abs(localZ)<1.76;
        double j=ru.front.field.physics.BlastModel.chassisKick(power,share,mass,underside);
        if(j<.07)return false;
        if(f.pushes==null)f.pushes=new ru.front.field.physics.BlastModel.PushHistory();
        var direct=source==null?null:source.getDirectEntity();
        // Continuous sources such as the operator of a weapon can hit more than once.
        int id=direct==null||direct instanceof net.minecraft.world.entity.LivingEntity?0:direct.getId();
        if(!f.pushes.accept(l.getGameTime(),id,centre.x(),centre.y(),centre.z()))return false;
        // Выбор только на стороне сервера. Клиенты получают готовую позу IVF.
        double roll=l.random.nextDouble()*2-1,pitch=l.random.nextDouble()*2-1;
        var a=ru.front.field.physics.BlastModel.reaction(localX,dy,localZ,j,underside,power,roll,pitch);
        Vec3 impulse=new Vec3(a.x()*c-a.z()*s,a.y(),a.x()*s+a.z()*c).multiply(mass);
        Vec3 point=com.add(new Vec3(a.armX()*c-a.armZ()*s,a.armY(),a.armX()*s+a.armZ()*c));
        VehicleCombat.markGroundWake(v);
        if(!sim.clientDriven(v)){
            if(sim.physics().frozen(body)){
                var bodies=v instanceof HumveeEntity h?h.rig().physicalBodies():((Bmp2Entity)v).rig().bodies();
                sim.physics().thaw(bodies);
            }
            sim.physics().activate(java.util.List.of(body));
        }
        sim.physics().addImpulse(body,impulse,point);
        return true;
    }
    static CompoundTag data(Entity v){
        CompoundTag root=v.getPersistentData();
        if(!root.contains(KEY,10))root.put(KEY,new CompoundTag());
        return root.getCompound(KEY);
    }
    public static boolean locked(Entity e){
        return e.getPersistentData().contains(KEY,10)&&data(e).getBoolean("evacuate");
    }
    static void immobilize(Entity e){
        CompoundTag n=data(e);
        n.putBoolean("evacuate",true);n.putDouble("towed",0);n.remove("arrived");n.remove("far");
        n.putBoolean("inside",FieldCommands.workshop((ServerLevel)e.level(),e.position()));
        n.putDouble("originX",e.getX());n.putDouble("originZ",e.getZ());n.putString("world",e.level().dimension().location().toString());
        if(e instanceof HumveeEntity h&&!h.driveLost())
            h.damagePart(Part.TRANSMISSION,Part.TRANSMISSION.failureJoules*1.01,h.damageSources().generic());
        if(e instanceof Bmp2Entity b&&!b.driveLost())
            b.damageModule(Module.ENGINE,TrackedBallistics.threshold(b.spec(),Module.ENGINE)*1.01);
        tellCrew(e,"Потерян ход. Нужен буксир до мастерской");
    }
    private static void tellCrew(Entity e,String msg){
        for(Entity x:e.getIndirectPassengers())if(x instanceof ServerPlayer p)p.displayClientMessage(Component.literal(msg),true);
    }
    static boolean locked(CompoundTag n){return n.getBoolean("evacuate");}
    static void towing(Entity e,CompoundTag n,double travel,double speed,double seconds,boolean pulled){
        if(!locked(n))return;
        double before=n.getDouble("towed");
        double after=Recovery.credit(before,travel,speed,seconds,pulled);
        if(before!=after)n.putDouble("towed",after);
        if(!pulled&&!n.getBoolean("arrived"))return;
        double displaced=Math.hypot(n.getDouble("originX")-e.getX(),n.getDouble("originZ")-e.getZ());
        double far=Math.max(n.getDouble("far"),pulled?displaced:0);n.putDouble("far",far);
        boolean in=FieldCommands.workshop((ServerLevel)e.level(),e.position());
        boolean ready=Recovery.delivered(in,n.getBoolean("arrived"),n.getBoolean("inside"),pulled,after,far,FieldDynamics.TOW_DISTANCE.get());
        n.putBoolean("arrived",ready);
        if(ready&&pulled)dock(e);
    }
    public static boolean mayRepair(Entity e){
        if(!locked(e))return true;
        CompoundTag n=data(e);
        if(!(e.level() instanceof ServerLevel l)||!n.getString("world").equals(l.dimension().location().toString()))return false;
        return n.getBoolean("arrived")&&FieldCommands.workshop(l,e.position());
    }
    public static boolean mayRepair(ServerPlayer p,Entity e){
        if(mayRepair(e)){
            if(!locked(e)||FieldCommands.access(p,e.position()))return true;
            if(p.tickCount%10==0)hint(p,"Это гараж другой команды");
            return false;
        }
        if(p.tickCount%10==0)hint(p,reason(e));
        return false;
    }
    static String reason(Entity e){
        return "Нужен въезд на буксире в ремзону  ·  "+(int)data(e).getDouble("towed")+" м  ·  /field workshop";
    }
    static void hint(ServerPlayer p,String s){p.displayClientMessage(Component.literal(s),true);}
    /** Снять ограничение можно лишь после полной замены повреждённых узлов в мастерской. */
    public static void dock(Entity e){
        if(e==null||e.level().isClientSide)return;
        if(TowRopes.roped(e))TowRopes.dock(e);
        Cable.release(e);
        var mts=MtsFleet.vehicle(e);
        if(mts!=null&&mts.towedByConnection!=null){
            var joint=mts.towedByConnection;
            var lead=joint.towingVehicle;
            if(lead!=null&&lead.isValid){
                int pos=lead.towingConnections.indexOf(joint);
                if(pos>=0)lead.disconnectTrailer(pos);
            }
        }
    }
    static void release(Entity e){
        dock(e);
        CompoundTag n=data(e);
        n.remove("arrived");n.remove("far");n.remove("inside");n.remove("evacuate");n.remove("towed");n.remove("originX");n.remove("originZ");n.remove("world");
    }
    public static void serviced(Entity e,Object part,double share){
        if(!ground(e))return;
        CompoundTag n=data(e);
        if(part==Part.ENGINE||part==Module.ENGINE){
            n.putDouble("cooling",Math.max(0,n.getDouble("cooling")-share*1.6));
            n.putDouble("heat",Math.max(0,n.getDouble("heat")-share*2.0));
        }
        if(broken(e)==0&&locked(e)&&mayRepair(e))release(e);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void tick(TickEvent.LevelTickEvent event){
        if(event.phase!=TickEvent.Phase.END||!(event.level instanceof ServerLevel l))return;
        Map<Entity,Frame> m=ACTIVE.get(l);if(m==null||m.isEmpty())return;
        for(var entry:new ArrayList<>(m.entrySet())){
            Entity v=entry.getKey();Frame f=entry.getValue();
            if(v.isRemoved()||v.level()!=l){m.remove(v);continue;}
            if(!healthyRig(v)){
                f.pending=null;f.prev=null;f.watch=null;f.blast=f.mine=false;continue;
            }
            step(l,v,f);
        }
    }
    private static void step(ServerLevel l,Entity v,Frame f){
        VehicleWorld world=VehicleWorld.get(l);
        BodyState state=v instanceof HumveeEntity h?world.rootIfPresent(h):((Bmp2Entity)v).hullPose();
        if(state==null)return;
        long now=l.getGameTime();
        Vec3 pos=state.position(),vel=state.linearVelocity();
        double speed=vel.length(),dt=(now-f.tick)*.05;
        double travel=f.prev==null?0:pos.subtract(f.prev).length();
        boolean jump=f.prev==null||ImpactModel.discontinuity(dt,travel,Math.max(f.speed,speed));
        if(f.blast){
            if(f.mine||(broken(v)&~f.previousMask)!=0)immobilize(v);
            f.blast=false;f.mine=false;f.lastCrash=now;f.pending=null;
        }
        // Strong collisions and direct hits can also destroy a whole wheel or track.
        if(!locked(v)&&Service.lostRunningGear(v)&&!VehicleSafeZones.safe(v))immobilize(v);
        if(locked(v)){
            if(TowRopes.pulled(v))f.lastTow=now;
            if(!jump)towing(v,data(v),travel,Math.max(f.speed,speed),dt,(now-f.lastTow<=8&&TowRopes.roped(v))||Cable.pulled(v));
        }
        if(jump){f.pending=null;f.watch=null;}
        // При локальном водителе IVF подавляет штатный серверный звук. Работаем по принятым сервером позам.
        if(!jump&&world.clientDriven(v)){
            if(f.watch==null){
                Vec3 min=v instanceof HumveeEntity h?h.variant().bodyMin():new Vec3(-1.6,0,-3.3);
                Vec3 max=v instanceof HumveeEntity h?h.variant().bodyMax():new Vec3(1.6,2.4,3.3);
                f.watch=new ImpactWatch(.05,min,max);
            }
            boolean climbing=v instanceof Bmp2Entity b && b.rig().climbing();
            f.watch.observe(pos,state.rotation(),vel,climbing,false,true);
            f.offer(f.watch.take());
        } else f.watch=null;
        // A parked rig may coalesce steps or suppress its audio callback during a
        // rebound. Compare the resolved poses as well. Both sources share one offer
        // and the same crash cooldown, never a second damage pass.
        boolean skip=jump||v.tickCount<12||now-f.lastCrash<10;
        if(!skip && (vel.y()<=-3.5 || f.fall.falling())){
            if(v instanceof HumveeEntity h){
                var rig=h.rig();
                skip=world.held(h)||rig.water().submerged()>.08
                        ||(rig.righting()!=null&&rig.righting().active());
            }else if(v instanceof Bmp2Entity b)skip=b.rig().water().submerged()>.08;
        }
        double vertical=f.fall.observe(dt,jump?0:pos.y()-f.prev.y(),vel.y(),skip);
        if(vertical>0.0){
            Vec3 down=new Vec3(0,-1,0);
            f.offer(new ImpactWatch.Impact(ImpactWatch.Kind.LANDING,Math.min(1,vertical/14.0),
                vertical,Math.hypot(vel.x(),vel.z()),pos.add(down.multiply(.2)),down));
        }
        f.prev=pos;f.tick=now;f.speed=speed;
        ImpactWatch.Impact impact=f.pending;f.pending=null;
        if(impact!=null&&now-f.lastCrash>=8&&v.tickCount>=12&&!VehicleSafeZones.safe(v)&&apply(v,state,impact)){
            f.lastCrash=now;
            if(healthyRig(v)&&!locked(v)&&Service.lostRunningGear(v))immobilize(v);
        }
        if(!v.isRemoved()&&v.tickCount%20==0&&v.getPersistentData().contains(KEY,10)&&!VehicleSafeZones.safe(v))temperature(v,speed);
    }
    private record Wheel(Part part,Vec3 at,double proximity){}
    private static Wheel nearest(HumveeEntity h,Vec3 at){
        var car=h.rig().car();var world=VehicleWorld.get(h.level()).physics();
        double nearest=Double.MAX_VALUE;Wheel best=null;
        for(var wheel:car.wheels()){
            if(!car.attached(wheel))continue;
            var part=Part.named(wheel.definition().id());
            if(part==null||!part.wheel()||h.damageState().broken(part))continue;
            var hub=world.state(wheel.body()).position();
            double d=at.subtract(hub).length();
            if(d<nearest){
                nearest=d;best=new Wheel(part,hub,ImpactModel.clamp(1-d/2.2,0,1));
            }
        }
        return best;
    }
    private static boolean apply(Entity v,BodyState s,ImpactWatch.Impact hit){
        boolean landing=hit.kind()==ImpactWatch.Kind.LANDING;
        Vec3 local=s.rotation().conjugate().rotate(hit.point().subtract(s.position()));
        var n=data(v);int hits=n.getInt("hits");
        boolean tracked=v instanceof Bmp2Entity;
        double mass=tracked?((Bmp2Entity)v).spec().mass():((HumveeEntity)v).variant().curbMass();
        double front=ImpactModel.clamp(.50+local.z()*.25,0,1);
        Wheel wheel=null;double proximity;
        if(v instanceof HumveeEntity h){
            wheel=nearest(h,hit.point());
            proximity=wheel==null?0:wheel.proximity();
            var engine=HumveeInspectionLayout.anchor(h.variant(),Part.ENGINE);
            if(engine!=null)front=Math.max(front*.56,1-Math.min(1,local.subtract(engine).length()/3.6));
        }else{
            proximity=Math.min(1,Math.abs(local.x())/1.2);
            front=1-Math.min(1,local.subtract(((Bmp2Entity)v).enginePoint()).length()/4.6);
        }
        double wear=n.getDouble("wear");
        double speed=landing?Math.max(hit.deltaV(),hit.speed()):hit.speed();
        var loss=ImpactModel.estimate(speed,hit.deltaV(),mass,landing,tracked,front,proximity,hits,wear,FieldDynamics.IMPACT.get());
        if(!loss.active()||loss.severity()<.016)return false;
        n.putInt("hits",Math.min(500,hits+1));
        n.putDouble("wear",Math.min(1,wear+.21*loss.severity()));
        double old=n.getDouble("cooling");
        n.putDouble("cooling",Math.min(1,old+loss.cooling()));
        DamageSource source=v.damageSources().generic();
        String fault=old<.7&&n.getDouble("cooling")>=.7?"Течёт радиатор":"";
        if(v instanceof HumveeEntity h){
            if(wheel!=null&&h.level().getRandom().nextDouble()<loss.separationChance()){
                Vec3 outward=wheel.at.subtract(s.centerOfMass());
                Vec3 normal=outward.lengthSquared()>.0001?outward.normalized():Vec3.Y;
                Vec3 dir=normal.add(Vec3.Y.multiply(.55)).normalized();
                double j=wheel.part.failureJoules*(1.01+Math.min(1.0,loss.severity())*.65);
                if(h.damagePart(wheel.part,j,source,new BallisticDamage.Separation(wheel.at,dir,normal,j)))fault="Оторвано колесо";
            }
            if(!h.damageState().broken(Part.TRANSMISSION)&&h.damagePart(Part.TRANSMISSION,Part.TRANSMISSION.failureJoules*loss.transmission(),source))
                fault="Отказ трансмиссии";
            if(!h.damageState().broken(Part.ENGINE)&&h.damagePart(Part.ENGINE,Part.ENGINE.failureJoules*loss.engine(),source))
                fault="Повреждён двигатель";
            if(loss.structure()>.1)h.applyWeaponDamage((float)loss.structure(),source);
        }else{
            Bmp2Entity b=(Bmp2Entity)v;
            Module side=local.x()>0?Module.LEFT_TRACK:Module.RIGHT_TRACK;
            int mask=b.damageMask();
            b.damageModule(side,loss.track()*TrackedBallistics.threshold(b.spec(),side),source);
            b.damageModule(Module.ENGINE,loss.engine()*TrackedBallistics.threshold(b.spec(),Module.ENGINE),source);
            if((b.damageMask()&~mask&TrackedBallistics.bit(side))!=0)fault=side==Module.LEFT_TRACK?"Сбита левая гусеница":"Сбита правая гусеница";
            if((b.damageMask()&~mask&TrackedBallistics.bit(Module.ENGINE))!=0)fault="Повреждён двигатель";
            if(loss.structure()>.1)b.applyHullDamage((float)loss.structure(),source);
        }
        if(!fault.isEmpty()&&!v.isRemoved())tellCrew(v,fault);
        return true;
    }
    private static void temperature(Entity e,double speed){
        CompoundTag n=data(e);
        double loss=n.getDouble("cooling"),last=n.getDouble("heat");
        if(loss<.7&&last==0)return;
        boolean running=e instanceof HumveeEntity h?h.rig().engine().running():((Bmp2Entity)e).running();
        double next=ImpactModel.heat(last,loss,speed,running);
        n.putDouble("heat",next);
        if(next>=1&&last<1){
            if(e instanceof HumveeEntity h)h.damagePart(Part.ENGINE,Part.ENGINE.failureJoules*1.01,h.damageSources().generic());
            if(e instanceof Bmp2Entity b)b.damageModule(Module.ENGINE,TrackedBallistics.threshold(b.spec(),Module.ENGINE)*1.01);
            tellCrew(e,"Перегрев. Двигатель вышел из строя");
        }else if(running&&next>.3&&e.tickCount%80==0)tellCrew(e,"Течёт радиатор  ·  нагрев "+pct(next)+"%");
    }
    static int pct(double f){return (int)Math.round(ImpactModel.clamp(f,0,1)*100);}
    static String report(Entity v){
        var n=data(v);String faults="";
        if(v instanceof HumveeEntity h){
            faults="ДВС "+pct(h.damageState().integrity(Part.ENGINE))+"%  ·  КПП "+pct(h.damageState().integrity(Part.TRANSMISSION))+"%";
        }else if(v instanceof Bmp2Entity b){
            faults="ДВС "+pct(1-b.moduleDamage(Module.ENGINE)/TrackedBallistics.threshold(b.spec(),Module.ENGINE))
                +"%  ·  Л "+pct(1-b.moduleDamage(Module.LEFT_TRACK)/TrackedBallistics.threshold(b.spec(),Module.LEFT_TRACK))
                +"%  ·  П "+pct(1-b.moduleDamage(Module.RIGHT_TRACK)/TrackedBallistics.threshold(b.spec(),Module.RIGHT_TRACK))+"%";
        }
        return faults+"  ·  радиатор "+pct(1-n.getDouble("cooling"))+"%  ·  ударов "+n.getInt("hits");
    }
    static void diagnose(ServerPlayer p){
        var t=Welding.find(p);
        if(t==null||!ground(t.vehicle()))return;
        Entity v=t.vehicle();
        p.sendSystemMessage(Component.literal(report(v)));
        if(locked(v))p.sendSystemMessage(Component.literal(mayRepair(v)?"Мастерская. Можно менять детали":reason(v)));
    }
}
