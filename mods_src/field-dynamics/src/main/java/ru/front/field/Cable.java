package ru.front.field;

import ivf.forge.vehicle.*;
import ivf.physics.body.BodyHandle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.ClipContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ru.front.field.physics.Winch;

@Mod.EventBusSubscriber(modid=FieldDynamics.ID)
public final class Cable extends Item {
    private record Choice(Entity v,long until){}
    private static final class Link {
        final Entity tow,lead;
        final double slack;
        long pulled=-100;
        int strained;
        Link(Entity tow,Entity lead,double slack){this.tow=tow;this.lead=lead;this.slack=slack;}
    }
    private static final Map<UUID,Choice> FIRST=new HashMap<>();
    private static final Map<Entity,Link> LINKS=new HashMap<>();
    public Cable(){super(new Properties().durability(96));}
    @Override public void appendHoverText(ItemStack s,Level l,java.util.List<Component> text,TooltipFlag f){
        text.add(Component.translatable(s.getDescriptionId()+".hint").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
    static boolean compatible(Entity v){
        if(v==null||v.isRemoved())return false;
        if(v instanceof HumveeEntity h)return !h.doomed()&&!h.displayMode()&&!h.exhibit()&&VehicleWorld.get(h.level()).contains(h);
        if(v instanceof Bmp2Entity b)return !b.doomed()&&!b.displayMode()&&!b.exhibit()&&VehicleWorld.get(b.level()).hasAuxiliary(b);
        var m=MtsFleet.vehicle(v);
        return !MtsFleet.wreck(m)&&!m.definition.motorized.isAircraft&&!m.definition.motorized.isBlimp&&m.towedByConnection==null;
    }
    static Entity aim(ServerPlayer p,boolean mts){
        Vec3 eye=p.getEyePosition(),end=eye.add(p.getLookAngle().scale(5));
        var trace=p.level().clip(new ClipContext(eye,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
        if(trace.getType()!=HitResult.Type.MISS)end=trace.getLocation();
        Entity found=null;double best=25.001;
        for(var e:p.level().getEntities(p,p.getBoundingBox().inflate(9),v->compatible(v)&&(!mts||MtsFleet.vehicle(v)!=null))){
            var box=e.getBoundingBox().inflate(.12);var hit=box.contains(eye)?eye:box.clip(eye,end).orElse(null);
            if(hit==null)continue;double dist=hit.distanceToSqr(eye);if(dist>=best)continue;
            found=e;best=dist;
        }
        return found;
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void specific(PlayerInteractEvent.EntityInteractSpecific e){select(e,e.getTarget());}
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void interact(PlayerInteractEvent.EntityInteract e){select(e,e.getTarget());}
    private static void select(PlayerInteractEvent e,Entity v){
        if(!(e.getItemStack().getItem() instanceof Cable))return;
        if(e.getEntity() instanceof ServerPlayer p&&compatible(v)&&aim(p,false)==v)click(p,v,e.getHand());
        e.setCanceled(true);e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        if(player instanceof ServerPlayer p)click(p,aim(p,false),hand);
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand),level.isClientSide);
    }
    private static double mass(Entity e){
        var m=MtsFleet.vehicle(e);return m==null?TowRopes.mass(e):Math.max(1,m.currentMass);
    }
    private static void click(ServerPlayer p,Entity e,InteractionHand hand){
        if(p.isPassenger()||p.isSpectator()||p.getCooldowns().isOnCooldown(FieldDynamics.CABLE.get()))return;
        p.getCooldowns().addCooldown(FieldDynamics.CABLE.get(),5);
        var id=p.getUUID();long now=p.level().getGameTime();
        if(e==null||p.isShiftKeyDown()){
            FIRST.remove(id);if(e!=null&&LINKS.containsKey(e)){unlink(LINKS.get(e));Fleet.hint(p,"Трос снят");}
            else Fleet.hint(p,"Выбор сброшен. Сначала укажи повреждённый транспорт");
            return;
        }
        if(LINKS.containsKey(e)||TowRopes.roped(e)){Fleet.hint(p,"Этот транспорт уже на буксире");return;}
        Choice previous=FIRST.remove(id);
        if(previous==null||previous.until<now||previous.v.level()!=p.level()||!compatible(previous.v)){
            if(!Fleet.locked(e)&&!e.getPassengers().isEmpty()){Fleet.hint(p,"Высади пассажиров перед эвакуацией");return;}
            FIRST.put(id,new Choice(e,now+600));Fleet.hint(p,"Теперь укажи тягач");return;
        }
        Entity tow=previous.v;
        if(e==tow||LINKS.containsKey(tow)||TowRopes.roped(tow)||Fleet.locked(e)||e.distanceTo(tow)>13||e.distanceTo(tow)<1.9){
            Fleet.hint(p,"Выбери исправный тягач на расстоянии 2–13 м");return;
        }
        if(TowRopes.towable(e)&&TowRopes.towable(tow)){Fleet.hint(p,"Для двух машин IVF используй их штатный буксировочный трос");return;}
        if(!Fleet.locked(tow)&&!Fleet.data(tow).getBoolean("stalled")&&!(tow instanceof HumveeEntity h&&h.driveLost())
            &&!(tow instanceof Bmp2Entity b&&b.driveLost())){
            Fleet.hint(p,"Лебёдка предназначена для обездвиженной техники");return;
        }
        if(mass(tow)>mass(e)*2.2){Fleet.hint(p,"Нужен более тяжёлый тягач");return;}
        var hit=e.level().clip(new ClipContext(anchor(e),anchor(tow),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
        if(hit.getType()==HitResult.Type.BLOCK){Fleet.hint(p,"Между машинами есть препятствие");return;}
        Link link=new Link(tow,e,Math.max(2.15,e.distanceTo(tow)-.25));
        LINKS.put(tow,link);LINKS.put(e,link);
        if(!p.getAbilities().instabuild)p.getItemInHand(hand).hurtAndBreak(1,p,x->x.broadcastBreakEvent(hand));
        Fleet.hint(p,"Трос натянут. Shift + ПКМ на машине, чтобы снять");
        FieldNetwork.cable(tow,e);
    }
    private static Vec3 anchor(Entity e){return e.position().add(0,Math.max(.38,Math.min(1.05,e.getBbHeight()*.42)),0);}
    private static void unlink(Link l){
        LINKS.remove(l.tow);LINKS.remove(l.lead);
        if(!l.tow.isRemoved()&&Fleet.locked(l.tow)){
            var parked=MtsFleet.vehicle(l.tow);
            if(parked!=null&&!parked.parkingBrakeVar.isActive)parked.parkingBrakeVar.setTo(1,true);
        }
        if(!l.tow.isRemoved())FieldNetwork.cable(l.tow,null);
    }
    public static boolean attached(Entity e){return LINKS.containsKey(e);}
    public static void release(Entity e){Link link=LINKS.get(e);if(link!=null)unlink(link);}
    public static boolean pulled(Entity e){
        Link link=LINKS.get(e);return link!=null&&link.tow==e&&e.level().getGameTime()-link.pulled<=8;
    }
    private static Vec3 velocity(Entity e){
        var m=MtsFleet.vehicle(e);if(m!=null)return MtsFleet.mps(m);
        var state=e instanceof HumveeEntity h?VehicleWorld.get(e.level()).rootIfPresent(h):((Bmp2Entity)e).hullPose();
        if(state==null)return Vec3.ZERO;
        var v=state.linearVelocity();return new Vec3(v.x(),v.y(),v.z());
    }
    private static void push(Entity e,Vec3 acceleration,boolean towing){
        var m=MtsFleet.vehicle(e);
        if(m!=null){
            if(towing){
                if(m.parkingBrakeVar.isActive)m.parkingBrakeVar.setTo(0,true);
                if(m.brakeVar.isActive)m.brakeVar.setTo(0,true);
            }
            double factor=.05/(20*Math.max(.015,m.speedFactor));
            m.motion.add(acceleration.x*factor,acceleration.y*factor,acceleration.z*factor);return;
        }
        var world=VehicleWorld.get(e.level());
        BodyHandle body=e instanceof HumveeEntity h?h.rig().car().chassis():((Bmp2Entity)e).rig().hull();
        Vec3 dv=acceleration.scale(.05*mass(e));
        world.physics().addImpulse(body,new ivf.physics.math.Vec3(dv.x,dv.y,dv.z),world.physics().state(body).centerOfMass());
    }
    @SubscribeEvent public static void tick(TickEvent.LevelTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.level instanceof ServerLevel l))return;
        long time=l.getGameTime();
        if(!FIRST.isEmpty()&&time%40==0)FIRST.values().removeIf(x->x.v.isRemoved()||x.v.level()==l&&x.until<time);
        if(LINKS.isEmpty())return;
        for(var a:new ArrayList<>(LINKS.keySet())){
            Link link=LINKS.get(a);
            if(link==null||link.tow!=a||a.level()!=l)continue;
            var b=link.lead;
            if(!compatible(a)||!compatible(b)||b.level()!=l||Fleet.locked(b)||TowRopes.roped(a)||TowRopes.roped(b)){unlink(link);continue;}
            if((time&7)==0)FieldNetwork.cable(a,b);
            Vec3 delta=anchor(b).subtract(anchor(a));Vec3 dir=delta.normalize();
            double rate=velocity(b).subtract(velocity(a)).dot(dir);
            var pull=Winch.solve(delta.length(),link.slack,rate,mass(a),mass(b));
            if(pull.broken()||Math.abs(delta.y)>5){
                double length=delta.length(),cap=link.slack+5.25;
                if(Math.abs(delta.y)>5||length<=cap||ru.front.field.physics.Recovery.snap(length,cap,++link.strained,Fleet.locked(a))){
                    unlink(link);continue;
                }
                pull=Winch.solve(cap,link.slack,rate,mass(a),mass(b));
            }else link.strained=0;
            if(pull.acceleration()<=.01)continue;
            link.pulled=time;Vec3 acc=dir.multiply(1,.32,1).scale(pull.acceleration());
            push(a,acc,true);push(b,acc.scale(-mass(a)/mass(b)),false);
        }
    }
    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent e){FIRST.remove(e.getEntity().getUUID());}
    @SubscribeEvent public static void unload(LevelEvent.Unload e){
        if(e.getLevel() instanceof ServerLevel l){LINKS.entrySet().removeIf(x->x.getKey().level()==l);FIRST.values().removeIf(x->x.v.level()==l);}
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent e){FIRST.clear();LINKS.clear();}
}
