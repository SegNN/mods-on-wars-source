package ru.front.field;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import ivf.forge.vehicle.IvfSettings;
import ivf.forge.vehicle.TrackMode;
import ivf.forge.vehicle.VehicleMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FieldCommands {
    private FieldCommands(){}
    record Zone(BlockPos centre,int radius) {
        boolean inside(Vec3 p){return p.distanceToSqr(Vec3.atCenterOf(centre))<=radius*radius;}
        String label(){return centre.toShortString()+"  ·  радиус "+radius;}
    }
    static final class Depots extends SavedData{
        boolean applied;
        final List<Zone> zones = new ArrayList<>();
        static Depots load(CompoundTag n){
            Depots d = new Depots();d.applied=n.getBoolean("applied");
            ListTag list=n.getList("depots",Tag.TAG_COMPOUND);
            for(int i=0;i<list.size();i++){
                CompoundTag t=list.getCompound(i);
                d.zones.add(new Zone(BlockPos.of(t.getLong("p")),Math.max(3,Math.min(96,t.getInt("r")))));
            }
            return d;
        }
        @Override public CompoundTag save(CompoundTag n){
            ListTag list=new ListTag();
            for(Zone z:zones){
                CompoundTag t=new CompoundTag();t.putLong("p",z.centre.asLong());t.putInt("r",z.radius);list.add(t);
            }
            n.put("depots",list);n.putBoolean("applied",applied);return n;
        }
    }
    private static Depots depots(ServerLevel l){
        return l.getDataStorage().computeIfAbsent(Depots::load,Depots::new,"fielddynamics_depots");
    }
    private static boolean custom(ServerLevel l,Vec3 at){
        for(Zone z:depots(l).zones)if(z.inside(at))return true;
        return false;
    }
    static boolean workshop(ServerLevel l,Vec3 at){
        if(custom(l,at))return true;
        var dimension=l.dimension().location().toString();
        for(var t:com.flpv.hangar.FLPVGarageTerminals.all()){
            if(t.air||t.gone||!dimension.equals(t.dim))continue;
            BlockPos p=new BlockPos(t.x,t.y,t.z);
            if(at.distanceToSqr(Vec3.atCenterOf(p))<=14*14&&l.hasChunkAt(p)
                &&l.getBlockState(p).is(com.flpv.block.FLPVBlocks.GARAGE_TERMINAL.get()))return true;
        }
        return false;
    }
    static boolean access(net.minecraft.server.level.ServerPlayer p,Vec3 at){
        if(custom(p.serverLevel(),at))return true;
        String group=com.flpv.hangar.FLPVHangar.groupOf(p);
        String dim=p.level().dimension().location().toString();
        for(var t:com.flpv.hangar.FLPVGarageTerminals.all()){
            if(t.air||t.gone||!dim.equals(t.dim))continue;
            if(!p.hasPermissions(2)&&t.side!=null&&!t.side.isEmpty()&&!t.side.equals(group))continue;
            BlockPos b=new BlockPos(t.x,t.y,t.z);
            if(at.distanceToSqr(Vec3.atCenterOf(b))<=14*14&&p.level().hasChunkAt(b)
                &&p.level().getBlockState(b).is(com.flpv.block.FLPVBlocks.GARAGE_TERMINAL.get()))return true;
        }
        return false;
    }
    @SubscribeEvent public static void start(ServerStartedEvent event){
        var s=event.getServer();Depots data=depots(s.overworld());
        if(data.applied)return;
        var settings=IvfSettings.get(s);
        if(FieldDynamics.REAL_DRIVE.get())settings.set(VehicleMode.REALISTIC);
        if(FieldDynamics.TRACKS.get()){settings.setTracks(TrackMode.CHAIN);settings.setGuard(true);}
        settings.setWrecks(true);
        data.applied=true;data.setDirty();
        FieldDynamics.LOG.info("IVF defaults for this world: {}, tracks {}, wrecks {}",settings.mode(),settings.tracks(),settings.wrecks());
    }
    @SubscribeEvent public static void register(RegisterCommandsEvent e){
        e.getDispatcher().register(Commands.literal("field")
            .then(Commands.literal("workshop")
                .executes(c->show(c.getSource()))
                .then(Commands.literal("list").executes(c->show(c.getSource())))
                .then(Commands.literal("set").requires(s->s.hasPermission(2))
                    .executes(c->set(c.getSource(),12))
                    .then(Commands.argument("radius",IntegerArgumentType.integer(3,96))
                        .executes(c->set(c.getSource(),IntegerArgumentType.getInteger(c,"radius")))))
                .then(Commands.literal("remove").requires(s->s.hasPermission(2)).executes(c->remove(c.getSource()))))
            .then(Commands.literal("status").executes(c->{
                var p=c.getSource().getPlayerOrException();var t=Medicine.get(p);
                var settings=IvfSettings.get(p.serverLevel().getServer());
                p.sendSystemMessage(Component.literal("IVF  "+settings.mode()+"  /  "+settings.tracks()+"  ·  ремзон "+depots(p.serverLevel()).zones.size()));
                p.sendSystemMessage(Component.literal("Переломов "+Integer.bitCount(t.broken)+"  ·  шин "+Integer.bitCount(t.splinted)
                    +"  ·  кровопотеря "+(t.totalBleeding()/100f)+" ед./с  ·  обезболивание "+((t.pain+19)/20)+" с"));
                Fleet.diagnose(p);return 1;
            })));
    }
    private static int set(CommandSourceStack s,int r){
        var d=depots(s.getLevel());BlockPos p=BlockPos.containing(s.getPosition());
        Zone z=new Zone(p,r);d.zones.removeIf(a->a.centre.equals(p));d.zones.add(z);d.setDirty();
        s.sendSuccess(()->Component.literal("Мастерская  "+z.label()),true);return 1;
    }
    private static int remove(CommandSourceStack s){
        var d=depots(s.getLevel());Vec3 p=s.getPosition();
        Zone z=d.zones.stream().filter(a->a.inside(p)).min(Comparator.comparingDouble(a->p.distanceToSqr(Vec3.atCenterOf(a.centre)))).orElse(null);
        if(z==null){s.sendFailure(Component.literal("Встань в мастерской, которую нужно убрать"));return 0;}
        d.zones.remove(z);d.setDirty();s.sendSuccess(()->Component.literal("Убрана мастерская  "+z.label()),true);return 1;
    }
    private static int show(CommandSourceStack s){
        var d=depots(s.getLevel());
        if(d.zones.isEmpty())s.sendSuccess(()->Component.literal("Подойдёт наземный гараж FLPV. Для отдельной зоны есть команда /field workshop set 12"),false);
        for(Zone z:d.zones)s.sendSuccess(()->Component.literal((z.inside(s.getPosition())?"Здесь  ":"Мастерская  ")+z.label()),false);
        return d.zones.size();
    }
}
