package lab;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.flat.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import java.nio.file.*;
import java.util.*;
import org.lwjgl.glfw.GLFW;

@Mod("allah")
public class Preview {
    static boolean started,ready;
    static volatile boolean finished;
    static int frames,ticks;
    static final String scene=System.getProperty("road.scene","garage");
    public Preview(){
        MinecraftForge.EVENT_BUS.addListener(this::tick);
        MinecraftForge.EVENT_BUS.addListener(this::draw);
    }
    private void run(String name){
        var server=Minecraft.getInstance().getSingleplayerServer();
        server.execute(()->{
            try{Class.forName("lab.Cars").getMethod(name,ServerLevel.class).invoke(null,server.overworld());}
            catch(Throwable failure){failure.printStackTrace();}
        });
    }
    void tick(TickEvent.ClientTickEvent e){
        Minecraft mc=Minecraft.getInstance();
        if (e.phase!=TickEvent.Phase.END) return;
        if(!started && mc.screen instanceof TitleScreen && mc.getOverlay()==null){
            started=true;
            mc.options.pauseOnLostFocus=false;
            mc.options.hideGui=true;
            mc.options.renderDistance().set(6);
            mc.options.simulationDistance().set(5);
            mc.options.framerateLimit().set(240);
            mc.options.enableVsync().set(false);
            mc.options.bobView().set(false);
            mc.options.fov().set(61);
            mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set(0.0);
            GLFW.glfwHideWindow(mc.getWindow().getWindow());
            var rules=new GameRules();
            for(var k: List.of(GameRules.RULE_DAYLIGHT,GameRules.RULE_WEATHER_CYCLE,GameRules.RULE_DOMOBSPAWNING))
                rules.getRule(k).set(false,null);
            String name="test_"+System.currentTimeMillis();
            mc.createWorldOpenFlows().createFreshLevel(name,
                new LevelSettings(name,GameType.SPECTATOR,false,Difficulty.PEACEFUL,true,rules,WorldDataConfiguration.DEFAULT),
                new WorldOptions(7391,false,false), reg->{
                    var biome=reg.lookupOrThrow(Registries.BIOME);
                    var flat=FlatLevelGeneratorSettings.getDefault(biome,reg.lookupOrThrow(Registries.STRUCTURE_SET),
                        reg.lookupOrThrow(Registries.PLACED_FEATURE)).withBiomeAndLayers(List.of(new FlatLayerInfo(1,Blocks.BEDROCK),
                        new FlatLayerInfo(61,Blocks.STONE),new FlatLayerInfo(2,Blocks.GRASS_BLOCK)),
                        Optional.empty(),biome.getOrThrow(Biomes.PLAINS));
                    return WorldPresets.createNormalWorldDimensions(reg).replaceOverworldGenerator(reg,new FlatLevelSource(flat));
                });
        }
        if(mc.level==null || mc.player==null || mc.getSingleplayerServer()==null || mc.getOverlay()!=null || mc.screen!=null)return;
        if(++ticks==4){
            var server=mc.getSingleplayerServer();
            server.execute(()->{
                ServerLevel level=server.overworld();
                level.setDayTime(11150);
                for (int x=-17;x<=17;x++)for(int z=-16;z<=29;z++){
                    if (Math.abs(x)<6)level.setBlockAndUpdate(new BlockPos(x,-1,z),
                        (Math.abs(x)==5?Blocks.LIGHT_GRAY_CONCRETE:x==0 && (z+36)%6<3?Blocks.YELLOW_TERRACOTTA:Blocks.GRAY_CONCRETE).defaultBlockState());
                    if((x==7||x==-7 && !scene.startsWith("car")) && (z+22)%8==0)for(int y=0;y<3;y++)
                        level.setBlockAndUpdate(new BlockPos(x,y,z),(y==2?Blocks.SEA_LANTERN:Blocks.COBBLESTONE_WALL).defaultBlockState());
                    if(z==20 && !scene.contains("ramp") && Math.abs(x)<7)for(int y=0;y<=6;y++)
                        level.setBlockAndUpdate(new BlockPos(x,y,z),(y==6||x%6==0||y==0?Blocks.DEEPSLATE_TILES:
                            y>1&&y<5?Blocks.CYAN_STAINED_GLASS:Blocks.LIGHT_GRAY_CONCRETE).defaultBlockState());
                }
                server.getPlayerList().getPlayers().get(0).teleportTo(scene.contains("close")?(scene.contains("_q_")?-5.62:-4.68):scene.contains("ramp")?-16.6:scene.contains("_q_")?-8.3:scene.contains("tank")?-5.9:scene.contains("drive")?-7.7:-4.7,
                        scene.contains("close")?-.49:scene.contains("_q_")?.1:scene.contains("tank")?-.02:1.8,scene.contains("ramp")?11:scene.contains("tank")?3.5:scene.contains("drive")?2.45:-9.25);
            });
        }
        if(ticks>5) {
            mc.player.setYRot((scene.startsWith("car")?(scene.contains("tank")||scene.contains("drive")?-90f:-33.5f):-14.6f));mc.player.setXRot((scene.startsWith("car")?(scene.contains("close")?6f:scene.contains("tank")?6.6f:scene.contains("ramp")?3.5f:16.5f):-6.5f));
            mc.player.yRotO=(scene.startsWith("car")?(scene.contains("tank")||scene.contains("drive")?-90f:-33.5f):-14.6f);mc.player.xRotO=(scene.startsWith("car")?(scene.contains("close")?6f:scene.contains("tank")?6.6f:scene.contains("ramp")?3.5f:16.5f):-6.5f);
        }
        if(scene.startsWith("parade")){
            if(finished || ticks>1650){mc.stop();return;}
            if(ticks>65)run("parade");
            return;
        }
        if(scene.startsWith("med")){
            mc.options.hideGui=false;
            mc.player.setXRot(4);mc.player.xRotO=4;
            if(ticks==52)run("survival");
            if(ticks==74)run("dragCheck");
            if(ticks==110)run("injure");
            if(ticks==150)run("bandage");
            if(ticks==213)run("kit");
            if(ticks==335)run("follow");
            mc.options.keyUp.setDown(ticks>111 && ticks<144 || ticks>317 && ticks<350);
        }
        if (ticks==24 && scene.startsWith("car")) run("setup");
        if (ticks>90) ready=true;
    }
    private static double serverVehicle(Minecraft mc){
        try {
            var v=Class.forName("lab.Cars").getMethod("centre").invoke(null);
            return (double)v;
        }catch(ReflectiveOperationException error){throw new RuntimeException(error);}
    }
    long zero;
    double followed=-2;
    void draw(TickEvent.RenderTickEvent e){
        if(!ready)return;
        if(e.phase==TickEvent.Phase.START){
            if (frames==0)zero=System.nanoTime();
            if(scene.contains("body")){
                var mc=Minecraft.getInstance();
                boolean tank=scene.contains("tank");
                double angle=-.28-frames*.0208,dist=tank?5.56-.95*Math.cos(2*angle):6.72;
                double x=-.6+Math.sin(angle)*dist,z=-.99+Math.cos(angle)*dist,y=.33+Math.cos(angle*2)*.23;
                if(tank){
                    x=.5+Math.sin(angle)*dist;z=-1.52+Math.cos(angle)*dist;
                    y=.49+Math.cos(angle*2.7)*.66;
                }
                mc.player.setPos(x,y,z);
                mc.player.xo=x;mc.player.yo=y;mc.player.zo=z;
                mc.player.setYRot(180-(float)Math.toDegrees(angle));mc.player.yRotO=mc.player.getYRot();
                mc.player.setXRot((float)Math.toDegrees(Math.atan2(y+(tank?.32:.63),dist)));mc.player.xRotO=mc.player.getXRot();
            }else if(scene.startsWith("recoil")){
                com.tacz.guns.resource.pojo.data.gun.ImpulseCheck.update(Minecraft.getInstance(),frames);
            } else if(scene.startsWith("car")){
                if(scene.contains("offset")){
                    var mc=Minecraft.getInstance();
                    double zCar=serverVehicle(mc);
                    followed+=.23*(zCar-followed);
                    double t=Math.min(1,Math.max(0,(followed+2)/12));
                    double a=-.77-1.42*t,dist=8.91;
                    double x=.5+Math.sin(a)*dist,z=followed+Math.cos(a)*dist,y=.58+.41*Math.cos(a*2);
                    mc.player.setPos(x,y,z);
                    mc.player.xo=x;mc.player.yo=y;mc.player.zo=z;
                    mc.player.setYRot(180-(float)Math.toDegrees(a));mc.player.yRotO=mc.player.getYRot();
                    mc.player.setXRot((float)Math.toDegrees(Math.atan2(y+.63,dist)));mc.player.xRotO=mc.player.getXRot();
                }
                if(frames==5 || (scene.contains("ramp") || scene.contains("tank")) && frames>42 && frames%2==0)run("inspect");
                if(frames==42 && !scene.contains("body"))run("hit");
                if(frames==94 || frames==210)run("inspect");
                if(frames==100 || frames==122 || frames==144)run(scene.contains("tank")||scene.contains("drive")?"inspect":"service");
            } else if (!scene.startsWith("med") && frames==18){
                var w=Minecraft.getInstance().level;
                w.addParticle(net.minecraft.core.particles.ParticleTypes.EXPLOSION_EMITTER,0.5,.38,3,0,0,0);
            }
            return;
        }
        Minecraft mc=Minecraft.getInstance();
        if(mc.screen!=null)return;
        try {
            if(scene.startsWith("recoil"))com.tacz.guns.resource.pojo.data.gun.ImpulseCheck.overlay(mc);
            var dir=Path.of("shots",scene);
            Files.createDirectories(dir);
            try(var im=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
                im.writeToFile(dir.resolve(String.format(Locale.ROOT,"%04d.png",frames)));
            }
            System.out.println("FRAME "+frames+" "+(System.nanoTime()-zero)/1000000);
            if (++frames>=(scene.startsWith("recoil")?396:scene.contains("body")?294:scene.contains("ramp")?163:scene.contains("_q_")?196:scene.startsWith("car")?154:900) || (scene.startsWith("med") && ticks>360) || (!scene.startsWith("recoil") && (System.nanoTime()-zero)>24500000000L)){ready=false;mc.stop();}
        }catch(Exception fail){throw new RuntimeException(fail);}
    }
}
