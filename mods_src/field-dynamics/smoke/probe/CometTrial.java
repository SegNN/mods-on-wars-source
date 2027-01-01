package probe;

import net.minecraft.client.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;
import net.minecraft.core.Direction;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ru.front.field.*;
import ru.front.field.client.CometConsole;

@Mod.EventBusSubscriber(modid=FieldDynamics.ID,value=Dist.CLIENT)
public final class CometTrial {
    static boolean opened;
    static int menu,tick,warmup;
    static volatile boolean joined,done;
    static volatile String frame;
    static CometRig rig;
    static void report(String s){System.out.println("COMETQA "+s);}
    @SubscribeEvent public static void client(TickEvent.ClientTickEvent e){
        if(!Boolean.getBoolean("comet.qa")||e.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.getInstance();
        if(done){mc.stop();return;}
        if(!opened&&mc.level==null&&mc.getOverlay()==null&&mc.screen!=null&&++menu>35){
            opened=true;mc.options.pauseOnLostFocus=false;
            report("start");
            mc.createWorldOpenFlows().createFreshLevel("CometTest",new LevelSettings("CometTest",GameType.CREATIVE,false,Difficulty.PEACEFUL,true,
             new GameRules(),WorldDataConfiguration.DEFAULT),new WorldOptions(5214L,false,false),
             r->r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions());
        }
        if(opened&&mc.level!=null&&mc.player!=null&&mc.getOverlay()==null&&mc.getSingleplayerServer()!=null){
            if(mc.screen!=null&&mc.screen.getClass().getName().contains("AxiomIntroduction"))mc.setScreen(null);
            if(!joined && mc.getSingleplayerServer().getWorldData().getLevelName().startsWith("CometTest")){
                com.flpv.network.FLPVNetwork.CHANNEL.sendToServer(new com.flpv.network.FLPVAuthRequestPacket(java.util.UUID.randomUUID().toString()));
            }
            joined=true;
            if(mc.screen!=null && mc.screen.getClass().getName().startsWith("com.flpv.") && tick>2)mc.setScreen(null);
            if(frame!=null){
                String name=frame;frame=null;
                if(name.equals("hide"))mc.options.hideGui=true;
                else if(name.equals("show"))mc.options.hideGui=false;
                else if(name.equals("menu")&&mc.player.getVehicle() instanceof CometRig r)mc.setScreen(new CometConsole(r));
                else if(name.equals("close")){mc.setScreen(null);mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);}
                else if(name.equals("first"))mc.options.setCameraType(CameraType.FIRST_PERSON);
                else if(name.equals("start")&&mc.player.getVehicle() instanceof CometRig r)FieldNetwork.select(r.getId(),3);
                else if(name.equals("go"))mc.options.keyUp.setDown(true);
                else if(name.equals("halt"))mc.options.keyUp.setDown(false);
                else Screenshot.grab(mc.gameDirectory,name+".png",mc.getMainRenderTarget(),m->report("frame "+name));
            }
        }
    }
    @SubscribeEvent public static void test(TickEvent.ServerTickEvent e){
        if(!Boolean.getBoolean("comet.qa")||!joined||e.phase!=TickEvent.Phase.END||done)return;
        var server=e.getServer();
        if(server.isDedicatedServer()||server.getPlayerList().getPlayers().isEmpty())return;
        var p=server.getPlayerList().getPlayers().get(0);
        var w=server.overworld();
        if(tick==0 && !com.flpv.server.FLPVAuthStorage.isAuthenticated(p.getUUID()))return;
        if(++warmup<180)return;
        if(tick==0||tick==25||tick==90)p.setGameMode(GameType.CREATIVE);
        tick++;
        if(tick==1){
            w.setDayTime(1000);w.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false,server);
            p.teleportTo(w,0,-60,-20,0,0);
        }
        if(tick==22)frame="hide";
        if(tick==89)frame="show";
        if(tick==40){
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(FieldDynamics.CARRIER.get()));
            var hit=new BlockHitResult(new Vec3(.5,-60,.5),Direction.UP,new BlockPos(0,-61,0),false);
            report("kit "+p.getMainHandItem().getItem().useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,hit)));
            p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            var all=w.getEntitiesOfClass(CometRig.class,new AABB(-10,-65,-10,10,-50,10));
            if(all.size()!=1){report("failed spawn");done=true;return;}
            rig=all.get(0);p.getAbilities().flying=true;p.onUpdateAbilities();
            p.teleportTo(w,8,-56.5,5,133,17);
        }
        if(tick==64)frame="truck";
        if(tick==69)p.teleportTo(w,4.7,-58,-7,107,16);
        if(tick==84)frame="shell";
        if(tick==96){p.getAbilities().flying=false;p.onUpdateAbilities();p.teleportTo(w,1,-60,0,0,22);report("ride "+rig.interact(p,InteractionHand.MAIN_HAND));}
        if(tick==109)frame="hide";
        if(tick==118)frame="cab";
        if(tick==123)frame="show";
        if(tick==128)frame="menu";
        if(tick==140)frame="controls";
        if(tick==152)frame="close";
        if(tick==165)frame="go";
        if(tick==185)frame="halt";
        if(tick==219){
            report("after drive "+rig.position()+" mounted="+(p.getVehicle()==rig)+" ground="+rig.onGround());
            var block=BlockPos.containing(rig.pedestal().add(0,4,0));
            w.setBlockAndUpdate(block,Blocks.STONE.defaultBlockState());rig.command(p,3);
            report("obstructed="+rig.cycle()+" reason="+rig.blocked());w.setBlockAndUpdate(block,Blocks.AIR.defaultBlockState());
        }
        if(tick==232){
            report("blocked "+rig.blocked()+" driver="+(rig.getFirstPassenger()==p)+" spectator="+p.isSpectator()+" alive="+p.isAlive());
            rig.command(p,3);report("accepted "+rig.cycle());
        }
        if(tick==234)report("still "+rig.cycle()+" "+rig.blocked());
        if(tick==246){report("before cancel="+rig.cycle());rig.command(p,0);}
        if(tick==269){report("cancel="+rig.cycle()+" load="+rig.load());frame="start";}
        if(tick>=275&&tick%10==0){
            var f=w.getEntitiesOfClass(CometFlight.class,rig.getBoundingBox().inflate(130));
            report(tick+" state="+rig.cycle()+" load="+rig.load()+" flights="+f.size()+(f.isEmpty()?"":" at="+f.get(0).position()));
        }
        if(tick==310)frame="lift";
        if(tick==355)frame="flash";
        if(tick==465){
            report("reload at "+rig.position()+" "+rig.blocked());
            rig.command(p,2);
        }
        if(tick==480)rig.command(p,3);
        if(tick==544)frame="hide";
        if(tick==558){
            p.stopRiding();p.teleportTo(w,13,-60,6,123,-11);frame="first";
        }
        if(tick==566)frame="early";
        if(tick==570)frame="rise";
        if(tick==578)frame="plume";
        if(tick==640){
            p.getAbilities().flying=true;p.onUpdateAbilities();
            p.teleportTo(w,9,-56,9,142,14);
        }
        if(tick==646)p.teleportTo(w,4.5,-58,15.4,147,14);
        if(tick==664)frame="front";
        if(tick==674)p.teleportTo(w,6,-58,10,102,13);
        if(tick==696)frame="side";
        if(tick==705){
            net.minecraft.nbt.CompoundTag saved=new net.minecraft.nbt.CompoundTag();
            rig.saveWithoutId(saved);
            CometRig other=FieldDynamics.RIG.get().create(w);
            other.load(saved);report("persist load="+other.load()+" cycle="+other.cycle()+" yaw="+other.rear());
        }
        if(tick==710){report("end");done=true;}
    }
}
