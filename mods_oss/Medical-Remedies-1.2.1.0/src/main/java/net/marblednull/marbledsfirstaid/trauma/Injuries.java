package net.marblednull.marbledsfirstaid.trauma;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Server owns injuries. Projectiles are tested in the victim's local body frame.
 * No additional hit points are removed on impact. MTS supplies the speed/mass-scaled wheel damage. */
@Mod.EventBusSubscriber(modid="marbledsfirstaid")
public final class Injuries {
    private static final String KEY="road_trauma";
    private static final UUID CRAWL=UUID.fromString("973caa3d-c991-44c5-8535-d93e4097de30");
    private static final UUID LIMP=UUID.fromString("b6932f53-819b-4c7a-9c46-9e353a187b26");
    private static final UUID ARM=UUID.fromString("003bd01b-bdaa-431f-859a-114814de6e8d");

    private static Vec3 local(ServerPlayer p,Vec3 pos) {
        Vec3 v=pos.subtract(p.position()).yRot((float)Math.toRadians(p.yBodyRot));
        return p.getBbHeight()<1 ? new Vec3(v.x,1+v.z*1.35,v.y-.27) :
            new Vec3(v.x,2*v.y/p.getBbHeight(),v.z);
    }
    static VoxelBodyPart trace(Vec3 a,Vec3 b) {
        double nearest=Double.MAX_VALUE;
        VoxelBodyPart result=VoxelBodyPart.BODY;
        for(var part:VoxelBodyPart.values()){
            AABB box=new AABB(part.hitMinX(),part.hitMinY(),part.hitMinZ(),part.hitMaxX(),part.hitMaxY(),part.hitMaxZ());
            var hit=box.clip(a,b);
            if(hit.isPresent() && hit.get().distanceToSqr(a)<nearest){
                nearest=hit.get().distanceToSqr(a); result=part;
            }
        }
        return result;
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void hurt(LivingDamageEvent event){
        if(!(event.getEntity() instanceof ServerPlayer p) || p.isCreative() || p.isSpectator() || event.getAmount()<=.05f)return;
        var source=event.getSource();
        var direct=source.getDirectEntity();
        boolean crash=p.getPersistentData().getBoolean("mts_road_contact");
        boolean fall=source.is(DamageTypeTags.IS_FALL);
        boolean blast=source.is(DamageTypeTags.IS_EXPLOSION);
        boolean shot=source.is(DamageTypeTags.IS_PROJECTILE) || direct!=null && direct.getClass().getName().startsWith("com.tacz.guns.");
        if(!(fall || crash || blast || shot))return;
        VoxelBodyPart part=VoxelBodyPart.BODY;
        double force=event.getAmount();
        if (fall || crash) {
            part=crash && force>6 && p.getRandom().nextFloat()<Math.min(.6,force/24)
                ? VoxelBodyPart.HEAD : (p.getRandom().nextBoolean()?VoxelBodyPart.LEFT_LEG:VoxelBodyPart.RIGHT_LEG);
        } else if(shot && direct!=null){
            var v=direct.getDeltaMovement().normalize();
            var pos=direct.position();
            part=trace(local(p,pos.subtract(v.scale(32))),local(p,pos.add(v.scale(32))));
        } else if(blast) {
            part=VoxelBodyPart.values()[p.getRandom().nextInt(6)];
        }
        CompoundTag tag=p.getPersistentData().getCompound(KEY);
        if(shot || blast || crash && force>4)tag.putInt("bleed",Math.min(3,tag.getInt("bleed")+(force>7?2:1)));
        boolean leg=part==VoxelBodyPart.LEFT_LEG || part==VoxelBodyPart.RIGHT_LEG;
        boolean arm=part==VoxelBodyPart.LEFT_ARM || part==VoxelBodyPart.RIGHT_ARM;
        int ticks=(int)Math.min(3600,400+force*115);
        if(leg && force>=2)tag.putInt("leg",Math.max(tag.getInt("leg"),ticks));
        if(leg && (force>=5 || tag.getInt("bone")>0 && force>=3)){
            tag.putInt("crawl",Math.max(ticks,tag.getInt("crawl")));
        }
        if(leg && force>=3)tag.putInt("bone",Math.max(ticks,tag.getInt("bone")));
        if(arm && force>=3)tag.putInt("arm",Math.max(ticks,tag.getInt("arm")));
        if(part==VoxelBodyPart.HEAD && force>2){
            tag.putInt("head",100);
            p.addEffect(new MobEffectInstance(MobEffects.CONFUSION,90,0,false,false));
        }
        if(tag.isEmpty())return;
        p.getPersistentData().put(KEY,tag);
        status(p,tag);
    }

    private static void status(ServerPlayer p,CompoundTag data){
        String text=data.getInt("head")>0?"Ушиб головы   ":"";
        if(data.getInt("bleed")>0)text+="Кровотечение "+data.getInt("bleed")+"/3   ";
        if(data.getInt("leg")>0)text+=data.getInt("bone")>0?"Перелом ноги   ":"Повреждение ноги   ";
        if(data.getInt("arm")>0)text+="Перелом руки   ";
        if(data.getInt("crawl")>0)text+="Можно ползти";
        if(!text.isBlank())p.displayClientMessage(Component.literal(text.strip()),true);
    }

    public static void treat(LivingEntity patient,boolean kit) {
        if(!(patient instanceof ServerPlayer p) || !p.getPersistentData().contains(KEY))return;
        var data=p.getPersistentData().getCompound(KEY);
        data.remove("bleed");
        if(kit) {
            for(String key:new String[]{"arm","bone","crawl","head","helper"})data.remove(key);
            if(data.contains("leg"))data.putInt("leg",Math.min(200,data.getInt("leg")));
        }
        p.displayClientMessage(Component.literal(kit?"Помощь оказана. Движение восстанавливается.":"Повязка наложена. Кровотечение остановлено."),true);
    }

    @SubscribeEvent public static void help(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer helper) || event.getHand()!=InteractionHand.MAIN_HAND
            || !(event.getTarget() instanceof ServerPlayer patient) || !helper.isShiftKeyDown() ||
            !helper.getMainHandItem().isEmpty() || helper.isSpectator() || !helper.hasLineOfSight(patient)
            || patient.distanceToSqr(helper)>9 || helper.getPersistentData().getCompound(KEY).getInt("crawl")>0)return;
        var data=patient.getPersistentData().getCompound(KEY);
        if (data.getInt("crawl")<=0 || data.hasUUID("helper") && !helper.getUUID().equals(data.getUUID("helper")))return;
        if(data.hasUUID("helper"))data.remove("helper");
        else data.putUUID("helper",helper.getUUID());
        helper.displayClientMessage(Component.literal(data.hasUUID("helper")?"Тянете за руки. Отпустите Shift, чтобы отпустить.":"Отпустили."),true);
        event.setCanceled(true);event.setCancellationResult(InteractionResult.SUCCESS);
    }

    private static void drag(ServerPlayer patient,CompoundTag data){
        if(!data.hasUUID("helper"))return;
        Player h=patient.level().getPlayerByUUID(data.getUUID("helper"));
        if(h==null || !h.isAlive() || h.isSpectator() || h.isPassenger() || patient.isPassenger() ||
                !h.isShiftKeyDown() || patient.isShiftKeyDown() || !h.getMainHandItem().isEmpty() ||
                h.distanceToSqr(patient)>16 || !h.hasLineOfSight(patient) || data.getInt("crawl")<=0 ||
                h.getPersistentData().getCompound(KEY).getInt("crawl")>0) {
            data.remove("helper");return;
        }
        Vec3 delta=h.position().subtract(patient.position());
        if(delta.horizontalDistance()>.94){
            Vec3 pull=delta.normalize().scale(Math.min(.15,(delta.horizontalDistance()-.94)*.21));
            patient.setDeltaMovement(pull.x,patient.getDeltaMovement().y,pull.z);
            patient.hurtMarked=true;
        }
    }

    private static void modifier(AttributeInstance stat,UUID id,double amount,boolean active){
        if(stat==null)return;
        if(active && stat.getModifier(id)==null)stat.addTransientModifier(new AttributeModifier(id,"Injury",amount,AttributeModifier.Operation.MULTIPLY_TOTAL));
        if(!active && stat.getModifier(id)!=null)stat.removeModifier(id);
    }
    @SubscribeEvent public static void jump(LivingEvent.LivingJumpEvent event){
        if(event.getEntity() instanceof Player p && p.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(CRAWL)!=null && !p.isInWater()){
            Vec3 v=p.getDeltaMovement();p.setDeltaMovement(v.x,Math.min(v.y,0),v.z);
        }
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        Player p=e.player;
        var movement=p.getAttribute(Attributes.MOVEMENT_SPEED);
        if(p instanceof ServerPlayer server){
            CompoundTag tag=p.getPersistentData().getCompound(KEY);
            boolean valid=p.isAlive() && !p.isCreative() && !p.isSpectator();
            if(valid && !tag.isEmpty()){
                for(String k:new String[]{"leg","bone","arm","head","crawl"}){
                    int n=tag.getInt(k);
                    if(n>1)tag.putInt(k,n-1);else if(n==1)tag.remove(k);
                }
                drag(server,tag);
                int bleed=tag.getInt("bleed");
                if(bleed>0 && p.tickCount%60==0)p.hurt(p.damageSources().generic(),bleed*.5f);
                if(p.tickCount%80==0)status(server,tag);
                if(tag.isEmpty())p.getPersistentData().remove(KEY);
            }
            modifier(movement,CRAWL,-.72,valid && tag.getInt("crawl")>0);
            modifier(movement,LIMP,-.28,valid && tag.getInt("leg")>0 && tag.getInt("crawl")<=0);
            modifier(p.getAttribute(Attributes.ATTACK_SPEED),ARM,-.46,valid && tag.getInt("arm")>0);
        }
        boolean crawl=movement.getModifier(CRAWL)!=null && !p.isInWater() && !p.isPassenger() && p.isAlive();
        if(crawl && p.getForcedPose()==null){
            p.setForcedPose(Pose.SWIMMING);p.getPersistentData().putBoolean("road_pose",true);
        } else if(!crawl && p.getPersistentData().getBoolean("road_pose")){
            if(p.getForcedPose()==Pose.SWIMMING)p.setForcedPose(null);
            p.getPersistentData().remove("road_pose");
        }
        if(crawl)p.setSprinting(false);
    }
}
