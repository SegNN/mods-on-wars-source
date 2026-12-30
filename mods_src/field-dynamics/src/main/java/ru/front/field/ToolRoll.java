package ru.front.field;

import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.TrackedBallistics.Module;
import ivf.forge.vehicle.Welding;
import ivf.humvee.HumveeDamage.Part;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.List;

@Mod.EventBusSubscriber(modid=FieldDynamics.ID)
public final class ToolRoll extends Item {
    public ToolRoll(){super(new Properties().durability(180));}
    private static final java.util.Map<ServerPlayer,Entity> REPAIR=new java.util.IdentityHashMap<>();
    public static final class Targets {
        @SubscribeEvent public static void logout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e){
            if(e.getEntity() instanceof ServerPlayer p)REPAIR.remove(p);
        }
        @SubscribeEvent public static void stop(net.minecraftforge.event.server.ServerStoppedEvent e){REPAIR.clear();}
        @SubscribeEvent public static void cleanup(net.minecraftforge.event.TickEvent.PlayerTickEvent e){
            if(e.player instanceof ServerPlayer p&&(!p.isUsingItem()||!p.isAlive()))REPAIR.remove(p);
        }
    }
    @Override public void releaseUsing(ItemStack s,Level level,LivingEntity user,int left){
        if(user instanceof ServerPlayer p)REPAIR.remove(p);
    }
    @Override public int getUseDuration(ItemStack s){return 72000;}
    @Override public UseAnim getUseAnimation(ItemStack s){return UseAnim.BOW;}
    @Override public void appendHoverText(ItemStack s,Level l,List<Component> lines,TooltipFlag f){
        lines.add(Component.translatable(s.getDescriptionId()+".hint").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void useAt(PlayerInteractEvent.EntityInteractSpecific e){start(e,e.getTarget());}
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void useOn(PlayerInteractEvent.EntityInteract e){start(e,e.getTarget());}
    private static void start(PlayerInteractEvent e,Entity v){
        if(!(e.getItemStack().getItem() instanceof ToolRoll roll))return;
        if(!(v instanceof HumveeEntity||v instanceof Bmp2Entity||MtsFleet.vehicle(v)!=null))return;
        roll.use(e.getLevel(),e.getEntity(),e.getHand());e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));e.setCanceled(true);
    }
    @Override public InteractionResultHolder<ItemStack> use(Level l,Player p,InteractionHand hand){
        ItemStack s=p.getItemInHand(hand);
        if(p.isPassenger()||p.isSpectator())return InteractionResultHolder.fail(s);
        if(p instanceof ServerPlayer sp){
            Entity mts=Cable.aim(sp,true);
            if(p.isShiftKeyDown()){
                if(mts!=null)Fleet.hint(sp,MtsFleet.report(mts));else Fleet.diagnose(sp);
                return InteractionResultHolder.success(s);
            }
            if(mts!=null)REPAIR.put(sp,mts);else REPAIR.remove(sp);
        }
        if(!p.isShiftKeyDown())p.startUsingItem(hand);
        return InteractionResultHolder.consume(s);
    }
    private static void stop(ServerPlayer p,String msg){Fleet.hint(p,msg);p.stopUsingItem();}
    @Override public void onUseTick(Level level,LivingEntity user,ItemStack stack,int remaining){
        if(!(user instanceof ServerPlayer p))return;
        int elapsed=getUseDuration(stack)-remaining;
        if(p.isPassenger()||!p.isAlive()||p.isSpectator()){p.stopUsingItem();return;}
        Entity mts=REPAIR.get(p);
        if(mts!=null){
            if(mts!=Cable.aim(p,true)||!MtsFleet.repair(p,mts,elapsed)){REPAIR.remove(p);p.stopUsingItem();return;}
            if((elapsed+1)%20==0&&!p.getAbilities().instabuild)stack.hurtAndBreak(1,p,x->x.broadcastBreakEvent(x.getUsedItemHand()));
            return;
        }
        var target=Welding.find(p);
        if(target==null){stop(p,"Наведи на повреждённый узел с расстояния до 5 блоков");return;}
        Entity v=target.vehicle();
        if(target.block()!=Welding.Block.NONE){
            stop(p,switch(target.block()){case MOVING->"Останови технику";case CREW->"Нужно освободить место у узла";default->"Остов восстановить нельзя";});return;
        }
        if(!Fleet.mayRepair(v)){stop(p,Fleet.reason(v));return;}
        boolean ground=v instanceof HumveeEntity||v instanceof Bmp2Entity;
        boolean engine=target.part()==Part.ENGINE||target.part()==Module.ENGINE;
        boolean coolant=ground&&engine&&Fleet.data(v).getDouble("cooling")>0;
        if(!target.damaged()&&!coolant){stop(p,ground?Fleet.report(v):"Узел исправен");return;}
        if(!Service.can(p,v,target.part())){
            if(!p.getAbilities().instabuild&&Service.replacement(v,target.part())!=null)
                Fleet.hint(p,target.part() instanceof Part?"Нужно запасное колесо":"Нужна секция гусеницы");
            else if(Fleet.locked(v))Fleet.hint(p,"Проверь доступ к гаражу и поставь ходовую перед ремонтом двигателя");
            p.stopUsingItem();return;
        }
        if(target.damaged())Service.weld(p,target);
        else Fleet.serviced(v,target.part(),1.0/160.0);
        if(elapsed%10==0){
            String name=engine?"Двигатель и охлаждение":target.part()==Part.TRANSMISSION?"Трансмиссия":
                target.part()==Module.LEFT_TRACK||target.part()==Module.RIGHT_TRACK?"Гусеница":
                target.part() instanceof Part x&&x.wheel()?"Колесо":"Ремонт";
            double left=coolant?Math.min(target.health(),1-Fleet.data(v).getDouble("cooling")):target.health();
            Fleet.hint(p,name+"  ·  "+Fleet.pct(left)+"%");
            level.playSound(null,p.blockPosition(),SoundEvents.ANVIL_USE,SoundSource.PLAYERS,.18f,1.35f);
        }
        if((elapsed+1)%20==0&&!p.getAbilities().instabuild)
            stack.hurtAndBreak(1,p,x->x.broadcastBreakEvent(x.getUsedItemHand()));
    }
}
