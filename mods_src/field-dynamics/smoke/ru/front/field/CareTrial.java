package ru.front.field;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import java.util.UUID;

public final class CareTrial {
    static FakePlayer wounded,medic,other;
    private static boolean failed;
    private static final org.slf4j.Logger LOG=com.mojang.logging.LogUtils.getLogger();
    private static void check(boolean valid,String label){
        if(!valid)throw new IllegalStateException(label);
        LOG.info("BENCH CARE OK {}",label);
    }
    private static FakePlayer mock(ServerLevel l,String key,double x) {
        FakePlayer f=new FakePlayer(l,new GameProfile(UUID.nameUUIDFromBytes(key.getBytes()),key));
        f.moveTo(x,-60,28,0,0);
        f.setHealth(20);f.tickCount=2;
        return f;
    }
    public static void event(ServerLevel level,int i){
        if(failed)return;
        try{test(level,i);}catch(Throwable problem){LOG.error("BENCH CARE FAILED tick "+i,problem);failed=true;}
    }
    private static void test(ServerLevel level,int i) {
        if(i<8||i>289)return;
        if(i==8){
            medic=mock(level,"TrialMedic",2.5);
            wounded=mock(level,"TrialPatient",.5);
            other=mock(level,"TrialObserver",1.3);
            LOG.info("BENCH fake spec {} creative {} alive {}",wounded.isSpectator(),wounded.isCreative(),wounded.isAlive());
            Medicine.damage(new LivingDamageEvent(wounded,wounded.damageSources().fall(),10));
            check(Medicine.get(wounded).mustCrawl(),"two fractures after fall");
            Medicine.ram(other,10,14000,11,true);
            check(Medicine.get(other).concussion>0&&Medicine.get(other).injury[5]>0,"ram");
            Arrow arrow=new Arrow(level,medic.getX()-.12,medic.getY()+.35,medic.getZ()-.42);
            arrow.setDeltaMovement(0,0,1);
            Medicine.gun(medic,arrow,3,false);
            int loss=Medicine.get(medic).totalBleeding();
            LOG.info("BENCH gun zone {}",java.util.Arrays.toString(Medicine.get(medic).injury));
            Medicine.gun(medic,arrow,3,false);
            check(loss>0&&Medicine.get(medic).totalBleeding()==loss,"bleeding once per projectile");
        }
        var state=Medicine.get(wounded);
        if(i==9) {
            check(wounded.getForcedPose()==Pose.SWIMMING,"forced crawl");
            medic.setShiftKeyDown(true);
            var grip=new EntityInteract(medic,MAIN_HAND,wounded);
            Medicine.pull(grip);
            check(grip.isCanceled(),"grip");
        }
        if(i==10){
            check(wounded.getDeltaMovement().x>0,"drag impulse");
            wounded.setShiftKeyDown(true);
        }
        if(i==11) {
            wounded.setShiftKeyDown(false);medic.setShiftKeyDown(false);wounded.setDeltaMovement(0,0,0);
            medic.setItemInHand(MAIN_HAND,new ItemStack(FieldDynamics.SPLINT.get(),2));
            medic.getMainHandItem().interactLivingEntity(medic,wounded,MAIN_HAND);
            check(medic.isUsingItem(),"start partner");
        }
        if(i==14) {
            medic.releaseUsingItem();
            check(medic.getMainHandItem().getCount()==2&&state.splinted==0,"interruption consumes nothing");
        }
        if(i==16)medic.getMainHandItem().interactLivingEntity(medic,wounded,MAIN_HAND);
        if(i==96)check(state.splinted==0,"before 80t");
        if(i==97){
            check(Integer.bitCount(state.splinted)==1&&medic.getMainHandItem().getCount()==1,"partner 80t");
            wounded.setItemInHand(MAIN_HAND,new ItemStack(FieldDynamics.SPLINT.get(),2));
            wounded.getMainHandItem().use(level,wounded,MAIN_HAND);
            check(wounded.isUsingItem(),"start self");
            medic.setItemInHand(MAIN_HAND,new ItemStack(FieldDynamics.BANDAGE.get(),2));
            medic.getMainHandItem().use(level,medic,MAIN_HAND);
        }
        if(i==158)check(Medicine.get(medic).totalBleeding()==0&&medic.getMainHandItem().getCount()==1,"bandage 60t");
        if(i==257)check(Integer.bitCount(state.splinted)==1,"before 160t");
        if(i==258){
            check(state.splinted==48&&wounded.getMainHandItem().getCount()==1,"self 160t");
            check(wounded.getForcedPose()==null&&state.limp(),"walk with limp");
            medic.setItemInHand(MAIN_HAND,new ItemStack(FieldDynamics.PAIN.get(),2));
            medic.getMainHandItem().interactLivingEntity(medic,wounded,MAIN_HAND);
        }
        if(i==287)check(!state.limp()&&state.pain>1170&&state.broken==48,"temporary relief without healing");
        if(i==288){
            var care=Medicine.get(other);
            for(String name:new String[]{"pain_pills","morphine","morphine_syringe"}){
                care.pain=0;
                var item=net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("marbledsfirstaid",name));
                var finish=new net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Finish(other,new ItemStack(item),0,ItemStack.EMPTY);
                Medicine.usedMedicine(finish);
                check(care.pain==1200,"first aid "+name);
            }
        }
        for(FakePlayer p:new FakePlayer[]{medic,wounded,other}){
            p.tickCount++;
            Medicine.tick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END,p));
        }
    }
}
