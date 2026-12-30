package ru.front.field;

import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.TrackedBallistics;
import ivf.forge.vehicle.TrackedBallistics.Module;
import ivf.forge.vehicle.Welding;
import ivf.humvee.HumveeDamage.Part;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Серверная проверка общей для сварки, ключа и набора инструментов замены. */
public final class Service {
    private Service(){}
    public static boolean broken(Entity v,Object part){
        if(part instanceof Part p&&v instanceof HumveeEntity h)return h.damageState().broken(p);
        if(part instanceof Module m&&v instanceof Bmp2Entity b)return (b.damageMask()&TrackedBallistics.bit(m))!=0;
        return false;
    }
    private static boolean chassis(Object part){
        return (part instanceof Part p && p.wheel())||part==Module.LEFT_TRACK||part==Module.RIGHT_TRACK;
    }
    public static boolean lostRunningGear(Entity v){
        if(v instanceof HumveeEntity h){
            for(var p:Part.values())if(p.wheel()&&h.damageState().broken(p))return true;
        }
        return broken(v,Module.LEFT_TRACK)||broken(v,Module.RIGHT_TRACK);
    }
    public static Item replacement(Entity v,Object part){
        if(!chassis(part)||!broken(v,part))return null;
        return part instanceof Part ? FieldDynamics.WHEEL.get():FieldDynamics.LINK.get();
    }
    static ItemStack find(ServerPlayer p,Item want){
        for(int i=0;i<p.getInventory().getContainerSize();i++){
            ItemStack s=p.getInventory().getItem(i);
            if(!s.isEmpty()&&s.is(want))return s;
        }
        return ItemStack.EMPTY;
    }
    public static boolean can(ServerPlayer p,Entity v,Object part){
        if(v instanceof Bmp2Entity b&&b.doomed()||v instanceof HumveeEntity h&&h.doomed())return false;
        if(!Fleet.locked(v)&&lostRunningGear(v)){
            if(p.tickCount%10==0)Fleet.hint(p,"При потере ходовой нужна эвакуация в мастерскую");
            return false;
        }
        if(!Fleet.mayRepair(p,v))return false;
        if(Fleet.locked(v)&&lostRunningGear(v)&&(part==Part.ENGINE||part==Part.TRANSMISSION||part==Module.ENGINE)){
            if(p.tickCount%10==0)Fleet.hint(p,"Сначала замени колёса или гусеницы");
            return false;
        }
        Item cost=replacement(v,part);
        if(cost!=null&&!p.getAbilities().instabuild&&find(p,cost).isEmpty()){
            if(p.tickCount%10==0)Fleet.hint(p,cost==FieldDynamics.WHEEL.get()?"Нужно новое колесо":"Нужна новая секция гусеницы");
            return false;
        }
        return true;
    }
    public static void consume(ServerPlayer p,Item cost){
        if(cost!=null&&!p.getAbilities().instabuild)find(p,cost).shrink(1);
    }
    public static Entity weld(ServerPlayer p,Welding.Target target){
        Entity v=target.vehicle();Object part=target.part();
        if(!can(p,v,part))return v;
        Item cost=replacement(v,part);
        Entity result=Welding.weld(target);
        if(cost!=null&&!broken(v,part)){consume(p,cost);if(!lostRunningGear(v))Fleet.dock(v);}
        return result;
    }
}
