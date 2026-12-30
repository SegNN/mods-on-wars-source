package ru.front.field;

import ivf.forge.vehicle.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.util.FakePlayer;
import java.util.*;
import ru.front.field.physics.TrackBudget;

/** Только сервер. Клиенту приходит штатный массив поз IVF, по длине которого он
 * сам выбирает правильный набор катков/звеньев в Bmp2Entity.follow. */
public final class TrackPriority {
    private static final Map<ServerLevel,TrackPriority> WORLDS=new WeakHashMap<>();
    private final TrackBudget budget=new TrackBudget(FieldDynamics.CHAINS.get());
    private final Set<Integer> full=new HashSet<>();
    private final Set<Integer> assigned=new HashSet<>();
    private long next;
    private static boolean passenger(Bmp2Entity tank){
        for(Entity e:tank.getIndirectPassengers())
            if(e instanceof ServerPlayer p&&!(p instanceof FakePlayer)&&!p.isSpectator())return true;
        return false;
    }
    private static boolean convoy(Bmp2Entity tank){
        return tank.getTags().contains("flpv_convoy")||tank.isVehicle()&&!passenger(tank);
    }
    private static double distance(ServerLevel l,Bmp2Entity b){
        double d=Double.POSITIVE_INFINITY,spectator=Double.POSITIVE_INFINITY;
        for(var p:l.players())if(!(p instanceof FakePlayer)){
            if(p.isSpectator())spectator=Math.min(spectator,p.distanceToSqr(b));
            else d=Math.min(d,p.distanceToSqr(b));
        }
        return Math.sqrt(Double.isFinite(d)?d:spectator);
    }
    private static boolean allowed(Bmp2Entity b){
        // A broken track uses IVF's FallenTracks path. Rebuilding the intact
        // physical loop before a repair would put the belt back on its wheels.
        return b.spec().gear().chain()&&!b.displayMode()&&!b.exhibit()&&!b.isRemoved()&&!b.doomed()
            &&(b.damageMask()&3)==0;
    }
    private static TrackPriority of(ServerLevel l){return WORLDS.computeIfAbsent(l,key->new TrackPriority());}
    public static boolean initial(Bmp2Entity b,boolean chain){
        if(!chain||!(b.level() instanceof ServerLevel l)||!FieldDynamics.ADAPTIVE.get())return chain;
        TrackPriority state=of(l);
        if(state.assigned.contains(b.getId())||state.full.contains(b.getId()))return state.full.contains(b.getId());
        if(!allowed(b)||convoy(b)&&!passenger(b)||state.full.size()>=state.budget.current())return false;
        if(!passenger(b)&&distance(l,b)>50)return false;
        state.full.add(b.getId());return true;
    }
    public static boolean tick(ServerLevel l,Map<Entity,VehicleWorld.Auxiliary> aux,double ms,int floorTicks){
        if(!FieldDynamics.ADAPTIVE.get()||!IvfSettings.get(l.getServer()).tracks().chain()){
            WORLDS.remove(l);return false;
        }
        var state=of(l);
        boolean changed=state.budget.observe(ms,FieldDynamics.CHAINS.get(),floorTicks);
        long now=l.getGameTime();
        if(!changed&&now<state.next)return true;
        state.next=now+5;
        ArrayList<Bmp2Entity> tanks=new ArrayList<>();
        ArrayList<TrackBudget.Candidate> options=new ArrayList<>();
        for(var a:aux.values())if(a instanceof TrackedAssembly group){
            var b=group.entity();if(!b.spec().gear().chain()||b.isRemoved())continue;
            tanks.add(b);
            if(!allowed(b))continue;
            boolean human=passenger(b);
            boolean tow=TowRopes.roped(b)||Cable.attached(b);
            boolean can=!tow&&!b.driveLost()&&Math.abs(group.rig().speed())<2.1;
            options.add(new TrackBudget.Candidate(b.getId(),human,!human&&convoy(b),group.chain(),human?0:distance(l,b),can));
        }
        Set<Integer> chosen=state.budget.select(options);
        state.assigned.clear();for(var tank:tanks)state.assigned.add(tank.getId());
        state.full.clear();state.full.addAll(chosen);
        // Сначала освобождаем тела, затем добавляем нужные. Трос крепится к корпусу.
        for(int pass=0;pass<2;pass++)for(var tank:tanks){
            boolean want=chosen.contains(tank.getId());
            if(tank.chain()!=want&&want==(pass==1))tank.retrack(want);
        }
        return true;
    }
}