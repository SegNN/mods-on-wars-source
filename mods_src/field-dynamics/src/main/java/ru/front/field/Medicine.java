package ru.front.field;

import com.flpv.knock.FLPVKnockState;
import com.flpv.kpz.FLPVKpz;
import com.flpv.medical.FLPVMedicine;
import com.flpv.medical.FLPVBodyDamageSystem;
import com.flpv.couple.FLPVCarry;
import com.flpv.server.combat.FLPVHitZone;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import ru.front.field.physics.Trauma;
import ru.front.field.physics.Trauma.Care;
import ru.front.field.physics.Trauma.Cause;
import ru.front.field.voxel.BodyTrace;

import java.util.*;

public final class Medicine {
    private static final String KEY="fielddynamics:trauma";
    private static final UUID SPEED=UUID.fromString("937bd495-948c-49df-ae3d-ecdb8f9174e4");
    private static final Map<ServerPlayer,State> ACTIVE=new IdentityHashMap<>();
    private static final Map<ServerPlayer,Use> USES=new IdentityHashMap<>();
    private static final Map<ServerPlayer,ServerPlayer> DRAG=new IdentityHashMap<>(),HELD=new IdentityHashMap<>();
    private record Use(ServerPlayer patient, InteractionHand hand, ItemStack stack, Care type, long start, int duration,
                       Vec3 origin, int slot) {}
    private static final class State {
        final Trauma t=new Trauma();
        boolean ownPose, wasDown;
        int lastBullet=-1;
        long lastShot=-1, lastRam=-1, lastGrip=-10;
        int lastBodyHash;
        FieldNetwork.Status sent;
        State(ServerPlayer p) {
            CompoundTag n=p.getPersistentData().getCompound(KEY);
            int[] injuries=n.getIntArray("parts"), bleeds=n.getIntArray("bleed");
            if(injuries.length==6)System.arraycopy(injuries,0,t.injury,0,6);
            if(bleeds.length==6)System.arraycopy(bleeds,0,t.bleed,0,6);
            t.broken=n.getInt("breaks"); t.splinted=n.getInt("splints");t.pain=n.getInt("pain");
            t.concussion=n.getInt("head");t.bloodDebt=n.getInt("debt");t.sanitize();
        }
        void save(ServerPlayer p) {
            if(!t.active()){p.getPersistentData().remove(KEY);return;}
            CompoundTag n=new CompoundTag();
            n.putIntArray("parts",t.injury.clone()); n.putIntArray("bleed",t.bleed.clone());
            n.putInt("breaks",t.broken);n.putInt("splints",t.splinted);n.putInt("pain",t.pain);
            n.putInt("head",t.concussion);n.putInt("debt",t.bloodDebt);p.getPersistentData().put(KEY,n);
        }
    }
    private Medicine(){}
    private static State state(ServerPlayer p){return ACTIVE.computeIfAbsent(p,State::new);}
    static Trauma get(ServerPlayer p){return state(p).t;}
    private static boolean down(ServerPlayer p){return FLPVKnockState.isKnocked(p.getUUID());}
    private static boolean alive(ServerPlayer p){return p!=null && !p.isRemoved() && p.isAlive() && !p.isSpectator();}
    private static boolean possible(ServerPlayer p){return alive(p)&&!p.isCreative()&&FieldDynamics.INJURIES.get();}
    private static boolean hands(ServerPlayer p){return alive(p)&&!down(p)&&!FLPVKpz.handsTied(p)&&!p.isPassenger();}
    private static boolean reaches(ServerPlayer a,ServerPlayer b,double d){
        return a.level()==b.level() && a.distanceToSqr(b)<=d*d && a.hasLineOfSight(b);
    }
    private static void hint(ServerPlayer p,String text){p.displayClientMessage(Component.literal(text),true);}
    private static void changed(ServerPlayer p){
        State s=state(p);s.save(p);sync(p);
        int hash=Arrays.hashCode(s.t.injury);
        if(hash!=s.lastBodyHash&&p.connection!=null&&alive(p)){
            s.lastBodyHash=hash;FLPVBodyDamageSystem.syncToClient(p);
        }
    }
    private static FieldNetwork.Status snapshot(ServerPlayer p){
        Use u=USES.get(p);
        int percent=u==null?0:(int)Math.min(100,Math.max(1,(p.level().getGameTime()-u.start)*100/u.duration));
        return FieldNetwork.Status.of(p,get(p),DRAG.containsKey(p)?DRAG.get(p).getId():-1,
            HELD.containsKey(p)?HELD.get(p).getId():-1,percent,u==null?-1:u.type.ordinal());
    }
    private static void sync(ServerPlayer p){
        if(!alive(p))return;
        State s=state(p);
        FieldNetwork.Status n=snapshot(p);
        if(!n.equals(s.sent)){
            s.sent=n;
            if(p.connection!=null)FieldNetwork.send(p,n);
        }
    }
    /** FLPV уже применил броню и ограничения дружественного огня. Здесь не отнимаем здоровье второй раз. */
    public static void gun(ServerPlayer p,Entity projectile,float points,boolean head) {
        if(projectile==null||!possible(p)||points<.5f||down(p))return;
        State s=state(p);
        long now=p.level().getGameTime();
        if(s.lastBullet==projectile.getId()&&s.lastShot==now)return;
        s.lastBullet=projectile.getId();s.lastShot=now;
        FLPVHitZone.Entry e=FLPVHitZone.entry(p,projectile);
        Vec3 point=e==null?projectile.position().subtract(p.position()):e.point().subtract(e.feet());
        Vec3 d=e==null?projectile.getDeltaMovement().normalize():e.dir();
        double a=Math.toRadians(p.yBodyRot),c=Math.cos(a),q=Math.sin(a);
        double x=c*point.x+q*point.z,z=-q*point.x+c*point.z,dx=c*d.x+q*d.z,dz=-q*d.x+c*d.z;
        double scale=2/Math.max(.5,p.getBbHeight()), y=point.y*scale,dy=d.y*scale;
        if(p.getPose()==Pose.SWIMMING || p.isFallFlying()){
            y=1+z;z=.29-point.y;dy=dz;dz=-d.y;
        }
        int fallback=head?0:y>1.55?0:y<.73?(x<0?4:5):Math.abs(x)>.255?(x<0?2:3):1;
        BodyTrace.Hit hit=BodyTrace.resolve(x,y,z,dx,dy,dz,fallback,head);
        s.t.hit(hit.part(),points,Cause.ROUND,hit.bone());
        changed(p);
    }
    public static void ram(ServerPlayer p,double points,double mass,double closing,boolean left){
        if(!possible(p)||points<=0)return;
        State s=state(p);
        if(s.lastRam==p.level().getGameTime())return;
        s.lastRam=p.level().getGameTime();
        s.t.ram(points,mass,closing,left,p.getPose()==Pose.SWIMMING || s.t.mustCrawl());
        changed(p);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void damage(LivingDamageEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p)||!possible(p)||e.getAmount()<=0)return;
        var source=e.getSource();float actual=e.getAmount();
        if(source.is(DamageTypeTags.IS_FALL)){
            get(p).fall(actual);
        } else if(source.is(DamageTypeTags.IS_EXPLOSION)){
            Vec3 center=source.getSourcePosition();
            boolean low=center==null || center.y<p.getY()+.68;
            boolean right=center!=null && center.subtract(p.position()).dot(p.getLookAngle().cross(new Vec3(0,1,0)))>0;
            get(p).hit(low?(right?4:5):0,actual*.8,Cause.BLAST,true);
            get(p).hit(1,actual*.58,Cause.BLAST,false);
        } else if(source.is(DamageTypeTags.IS_PROJECTILE) && source.getDirectEntity()!=null &&
                  !source.getDirectEntity().getClass().getName().startsWith("com.tacz.")){
            gun(p,source.getDirectEntity(),actual,false);return;
        } else return;
        changed(p);
    }
    public static boolean ownsLegMotion(ServerPlayer p){
        if(p==null||!possible(p))return false;
        Trauma t=get(p);
        return (t.broken&48)!=0||t.pain>0||t.limp();
    }
    /** Для восьми зон интерфейса FLPV. Никогда не записываем виртуальную потерю HP в его боевой расчёт. */
    public static float[] displayBody(ServerPlayer p,float[] nativeHealth){
        State s=ACTIVE.get(p);
        if(s==null||!possible(p)||!s.t.active())return nativeHealth;
        float[] shown=nativeHealth.clone();
        for(int i=0;i<Math.min(shown.length,6);i++){
            int damage=s.t.injury[i];
            if(damage==0)continue;
            float fraction=Math.max(i<2?.04f:0f,1-damage*.01f);
            shown[i]=Math.min(shown[i],FLPVBodyDamageSystem.getMaxHealth(i)*fraction);
        }
        return shown;
    }
    public static boolean hasBleed(ServerPlayer p){return possible(p)&&get(p).totalBleeding()>0;}
    public static void flpvTreated(ServerPlayer p,boolean kit) {
        if(p==null||!possible(p))return;
        if(kit)Arrays.fill(get(p).bleed,0);
        else get(p).treat(Care.BANDAGE);
        if(get(p).totalBleeding()==0)get(p).bloodDebt=0;
        changed(p);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void usedMedicine(LivingEntityUseItemEvent.Finish event){
        if(!(event.getEntity() instanceof ServerPlayer p)||!possible(p)||down(p))return;
        var id=net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(event.getItem().getItem());
        if(id==null||!"marbledsfirstaid".equals(id.getNamespace()))return;
        switch(id.getPath()){
            case "pain_pills","morphine","morphine_syringe" -> {
                if(get(p).treat(Care.PAINKILLER))changed(p);
            }
        }
    }
    static boolean begin(ServerPlayer actor,ServerPlayer patient,InteractionHand hand,Care type){
        if(!hands(actor)||!possible(patient)||USES.containsKey(actor)||FLPVMedicine.busy(actor)
                ||DRAG.containsKey(actor)||HELD.containsKey(actor)||patient.isPassenger())return false;
        if(actor!=patient && (!reaches(actor,patient,2.95)||get(actor).mustCrawl()))return false;
        if(get(patient).mostUrgent(type)<0){
            hint(actor,switch(type){
                case SPLINT -> "Нет перелома, которому нужна шина";
                case BANDAGE -> "Нет открытого кровотечения";
                case PAINKILLER -> "Сейчас обезболивающее не требуется";
            });return false;
        }
        for(Use active:USES.values())if(active.patient==patient&&active.type==type){hint(actor,"Уже оказывают помощь");return false;}
        USES.put(actor,new Use(patient,hand,actor.getItemInHand(hand),type,actor.level().getGameTime(),
                type.ticks(actor==patient),actor.position(),actor.getInventory().selected));
        sync(actor);return true;
    }
    static void cancel(ServerPlayer p){if(USES.remove(p)!=null)sync(p);}
    private static void treatment(ServerPlayer p,Use u){
        if(!hands(p)||!possible(u.patient)||!p.isUsingItem() || p.getUsedItemHand()!=u.hand ||
           p.getItemInHand(u.hand)!=u.stack||u.stack.isEmpty()||p.getInventory().selected!=u.slot||
           p.position().distanceToSqr(u.origin)>2.25||u.patient.isPassenger()||
           (p!=u.patient&&!reaches(p,u.patient,3.15))||FLPVMedicine.busy(p)||
           !((u.stack.getItem() instanceof MedicalSupply m)&&m.type==u.type)){
            cancel(p);if(p.isUsingItem()&&p.getUseItem()==u.stack)p.stopUsingItem();return;
        }
        if(p.level().getGameTime()-u.start<u.duration){if((p.tickCount&1)==0)sync(p);return;}
        USES.remove(p);
        if(get(u.patient).treat(u.type)){
            if(!p.getAbilities().instabuild)u.stack.shrink(1);
            changed(u.patient);
            String msg=switch(u.type){
                case BANDAGE -> get(u.patient).totalBleeding()>0 ? "Перевязано. Остались другие раны" : "Кровотечение остановлено";
                case SPLINT -> get(u.patient).mustCrawl() ? "Шина наложена. Проверь вторую ногу" : "Шина наложена";
                case PAINKILLER -> "Обезболивание · 60 с";
            };
            hint(p,msg); if(u.patient!=p)hint(u.patient,msg);
            p.level().playSound(null,u.patient.blockPosition(),SoundEvents.ARMOR_EQUIP_LEATHER,SoundSource.PLAYERS,.65f,.92f);
        }
        p.stopUsingItem();sync(p);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void pull(PlayerInteractEvent.EntityInteract event){interact(event,event.getTarget());}
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void pullAt(PlayerInteractEvent.EntityInteractSpecific event){interact(event,event.getTarget());}
    private static void interact(PlayerInteractEvent event,Entity target){
        if(!(target instanceof Player other) || event.getHand()!=InteractionHand.MAIN_HAND
           || !event.getItemStack().isEmpty() || !event.getEntity().isShiftKeyDown())return;
        if(!(event.getEntity() instanceof ServerPlayer p)||!(other instanceof ServerPlayer q)||p==q)return;
        if(DRAG.get(p)==q||HELD.get(p)==q){
            event.setCanceled(true);event.setCancellationResult(InteractionResult.SUCCESS);
            if(p.level().getGameTime()-state(p).lastGrip>=5){release(p);hint(p,"Хват отпущен");state(p).lastGrip=p.level().getGameTime();}
            return;
        }
        if(!hands(p)||!possible(q)||!reaches(p,q,2.8)||q.isPassenger()||USES.containsKey(p))return;
        if(!get(q).mustCrawl() && !down(q))return;
        if(FLPVCarry.busy(p.getUUID())||FLPVCarry.busy(q.getUUID())||FLPVMedicine.busy(p)||FLPVMedicine.busy(q))return;
        event.setCanceled(true);event.setCancellationResult(InteractionResult.SUCCESS);
        if(p.level().getGameTime()-state(p).lastGrip<5)return;
        state(p).lastGrip=p.level().getGameTime();
        if(DRAG.containsKey(p)||HELD.containsKey(p)||HELD.containsKey(q)||DRAG.containsKey(q)||get(p).mustCrawl())return;
        DRAG.put(p,q);HELD.put(q,p);sync(p);sync(q);
        hint(p,"Тащишь за руки. Ещё раз Shift + ПКМ или прыжок, чтобы отпустить");
        hint(q,"Тебя тащат. Нажми Shift, чтобы освободиться");
    }
    private static void release(ServerPlayer p){
        ServerPlayer actor=HELD.getOrDefault(p,p),q=DRAG.remove(actor);
        if(q!=null){HELD.remove(q);sync(actor);sync(q);}
    }
    private static void drag(ServerPlayer p,ServerPlayer q){
        if(!hands(p)||!possible(q)||!p.getMainHandItem().isEmpty()||q.isShiftKeyDown()
            ||FLPVCarry.busy(p.getUUID())||FLPVCarry.busy(q.getUUID())||FLPVMedicine.busy(p)||FLPVMedicine.busy(q)
            ||q.isPassenger()||!reaches(p,q,3.4)||(!get(q).mustCrawl()&&!down(q))||get(p).mustCrawl()){
            release(p);return;
        }
        Vec3 diff=p.position().subtract(q.position());
        if(Math.abs(diff.y)>1.1){release(p);return;}
        double sep=diff.horizontalDistance();
        if(sep>1.5){
            Vec3 old=q.getDeltaMovement();
            double rate=Math.min(.207,(sep-1.465)*.78)/sep;
            Vec3 move=new Vec3(diff.x*rate,0,diff.z*rate);
            if(!q.level().noCollision(q,q.getBoundingBox().move(move))){release(p);return;}
            q.setDeltaMovement(move.x,old.y,move.z);
            q.hurtMarked=true;
        }
        q.setYRot((float)Math.toDegrees(Math.atan2(-diff.x,diff.z)));
        q.setYBodyRot(q.getYRot());p.setSprinting(false);
    }
    private static void motion(ServerPlayer p,State s,boolean enabled) {
        Trauma t=s.t;
        boolean crawl=enabled&&t.mustCrawl()&&!p.isPassenger()&&!p.isInWater()&&!p.isSleeping()&&!p.isFallFlying();
        if(crawl){
            if(p.getForcedPose()==null){s.ownPose=true;p.setForcedPose(Pose.SWIMMING);}
            if(s.ownPose){p.setPose(Pose.SWIMMING);p.setSprinting(false);}
        } else if(s.ownPose){
            if(p.getForcedPose()==Pose.SWIMMING)p.setForcedPose(null);
            s.ownPose=false;
        }
        AttributeInstance speed=p.getAttribute(Attributes.MOVEMENT_SPEED);
        double factor=enabled?t.movement():1;
        if(enabled&&t.limp())p.setSprinting(false);
        if(DRAG.containsKey(p))factor*=.78;
        if(speed!=null){
            AttributeModifier old=speed.getModifier(SPEED);
            if(old!=null&&Math.abs(old.getAmount()-(factor-1))<.00001)return;
            if(old!=null)speed.removeModifier(SPEED);
            if(factor<.999)speed.addTransientModifier(new AttributeModifier(SPEED,"Field injury",factor-1,AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }
    @SubscribeEvent public static void jump(LivingEvent.LivingJumpEvent event){
        if(event.getEntity() instanceof ServerPlayer actor&&DRAG.containsKey(actor))release(actor);
        if(event.getEntity() instanceof ServerPlayer p && possible(p) && get(p).mustCrawl() && !p.isInWater()){
            Vec3 v=p.getDeltaMovement();p.setDeltaMovement(v.x,Math.min(v.y,0),v.z);p.hurtMarked=true;
        }
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event){
        if(event.phase!=TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)||p.connection==null)return;
        if(!alive(p)){clear(p);return;}
        State s=state(p);boolean knocked=down(p);
        if(!knocked&&s.wasDown){Arrays.fill(s.t.bleed,0);s.t.bloodDebt=0;changed(p);}
        s.wasDown=knocked;
        boolean active=possible(p)&&!knocked;
        if(active&&s.t.timers(1))changed(p);
        if(USES.containsKey(p))treatment(p,USES.get(p));
        if(DRAG.containsKey(p))drag(p,DRAG.get(p));
        motion(p,s,active);
        if(s.sent==null)changed(p);
        if(p.tickCount%20==0 && active && s.t.active()){
            int blood=s.t.wounds(p.isSprinting()||p.getDeltaMovement().horizontalDistance()>.14,false,p.tickCount/20);
            if(blood>0)p.hurt(p.damageSources().generic(),blood);
            changed(p);
        }
    }
    @SubscribeEvent public static void track(PlayerEvent.StartTracking e){
        if(e.getEntity() instanceof ServerPlayer observer && e.getTarget() instanceof ServerPlayer p)FieldNetwork.direct(observer,snapshot(p));
    }
    @SubscribeEvent public static void respawn(PlayerEvent.Clone e){
        if(e.getEntity() instanceof ServerPlayer p && !e.isWasDeath() && e.getOriginal().getPersistentData().contains(KEY))
            p.getPersistentData().put(KEY,e.getOriginal().getPersistentData().getCompound(KEY).copy());
        if(e.getOriginal() instanceof ServerPlayer old)clear(old);
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p)clear(p);
    }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e){
        if(e.getEntity() instanceof ServerPlayer p){release(p);cancel(p);state(p).sent=null;}
    }
    private static void clear(ServerPlayer p){
        State saved=ACTIVE.get(p);if(saved!=null&&p.isAlive())saved.save(p);
        release(p);USES.remove(p);USES.values().removeIf(u->u.patient==p);
        State s=ACTIVE.remove(p); if(s!=null)motion(p,s,false);
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent e){ACTIVE.clear();USES.clear();DRAG.clear();HELD.clear();}
}
