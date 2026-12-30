package probe;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.client.event.RenderGuiEvent;
import org.slf4j.Logger;
import ru.front.field.FieldDynamics;

@Mod.EventBusSubscriber(modid=FieldDynamics.ID,value=Dist.CLIENT)
public final class Smoke {
    static final Logger LOG=LogUtils.getLogger();
    public static volatile int server;
    static int ticks,age,screenTicks,blast=-1,lastCapture=-1; static boolean opened;
    static String last="";
    @SubscribeEvent public static void frame(TickEvent.RenderTickEvent e){if(e.phase==TickEvent.Phase.END&&Boolean.getBoolean("field.test"))BlastTrial.frame();}
    @SubscribeEvent public static void hud(RenderGuiEvent.Post e){if(Boolean.getBoolean("field.test"))MedicalScene.render(e);}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(!Boolean.getBoolean("field.test")||e.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.getInstance();ticks++;
        String ui=(mc.screen==null?"-":mc.screen.getClass().getName())+" / "+(mc.getOverlay()==null?"-":mc.getOverlay().getClass().getName());
        if(!last.equals(ui)){LOG.info("BENCH screen {}",ui);last=ui;screenTicks=0;}
        screenTicks++;
        if(ticks>(LoadTrial.ON?10200:4100)){LOG.error("BENCH timeout");mc.stop();return;}
        if(!opened&&mc.level==null&&mc.getOverlay()==null&&mc.screen!=null&&screenTicks>=45){
            if(mc.screen.getClass().getName().contains("Error")){LOG.error("BENCH load error");mc.stop();return;}
            opened=true;
            var flow=mc.createWorldOpenFlows();
            mc.options.pauseOnLostFocus=false;
            LOG.info("BENCH creating flat world");
            if(new java.io.File(mc.gameDirectory,"saves/Bench/level.dat").exists())flow.loadLevel(mc.screen,"Bench");
            else flow.createFreshLevel("Bench",new LevelSettings("Bench",GameType.CREATIVE,false,Difficulty.PEACEFUL,true,
                  new GameRules(),WorldDataConfiguration.DEFAULT),new WorldOptions(5214L,false,false),
                  r->r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions());
        }
        if(mc.level!=null&&mc.player!=null&&mc.getOverlay()==null){
            if(mc.screen!=null && mc.screen.getClass().getName().equals("com.moulberry.axiom.screen.AxiomIntroductionScreen"))mc.setScreen(null);
            age++;
            if(ivf.forge.vehicle.TrackTowTrial.ON){ivf.forge.vehicle.TrackTowTrial.client(mc);return;}
            if(EffectTrial.ON){EffectTrial.client(mc);return;}
            if(TrackClimbTrial.ON){TrackClimbTrial.client(mc);return;}
            if(LoadTrial.ON){LoadTrial.client(mc);return;}
            if(ivf.forge.vehicle.WaveTrial.ON){ivf.forge.vehicle.WaveTrial.client(mc);return;}
            if(age==40)GunTrial.client(mc);
            if(age==10)LOG.info("BENCH joined {}",mc.player.getId());
            if(age>30)mc.options.hideGui=server<800||server>945;
            var point=ivf.forge.vehicle.MineTrial.explosion;
            if(blast<0 && point!=null){
                blast=age;
                LOG.info("BENCH visual {} {}",age,point);
                LOG.info("BENCH native mine, visual via FLPV network");
            }
            int time=blast<0?-1:age-blast;
            if(time==180){
                LOG.info("BENCH open field fuel");
                ivf.forge.client.particle.BlastClient.api(.20,-59.86,8.5,31,"fuel",false);
            }
            if(time==355){
                LOG.info("BENCH air");
                ivf.forge.client.particle.BlastClient.api(.2,-53.8,14,24,"he",true);
            }
            if(!Reel.ON&&(age==72||age==138||time==1||time==4||time==5||time==7||time==8||time==9||time==11||
                time==181||time==183||time==185||time==188||time==192||time==199||time==210||time==235||time==251||time==319||
                time==356||time==360||time==365||time==370||time==381||time==418||time==430||time==3||time==6||time==10||time==15||time==25||time==42||time==65||time==100||time==138)){
                var dir=new java.io.File(mc.gameDirectory,"screenshots");
                dir.mkdirs();
                String file="view-"+(time>=0?151+time:age)+".png";
                try(var snap=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
                    snap.writeToFile(new java.io.File(dir,file));LOG.info("BENCH saved {}",file);
                }catch(java.io.IOException ex){LOG.error("BENCH save failed",ex);}
            }
            int n=server;
            BlastTrial.test(mc,n,time);TrackTrial.report(mc,n);MedicalScene.update(mc,n);
            if(!Reel.ON&&n!=lastCapture&&(n>=822&&n<945&&n%6==0||n>=1000&&n<=1085&&n%12==0||n>=1107&&n<=1200&&n%4==0||n>=1250&&n<=1344&&(n%4==0||n==1266||n==1270||n==1326)||n==630||n==640||n==649||n==660||n==671||n>=690&&n<=756&&n%3==0)){
                lastCapture=n;
                try(var snap=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
                    snap.writeToFile(new java.io.File(mc.gameDirectory,"screenshots/view-"+n+".png"));
                }catch(java.io.IOException ex){LOG.error("BENCH save failed",ex);}
            }
            if(server>=1396||age>1850){Reel.done();LOG.info("BENCH success, stopping");mc.stop();}
        }
    }
    @SubscribeEvent public static void world(TickEvent.ServerTickEvent e){
        if(!Boolean.getBoolean("field.test")||e.phase!=TickEvent.Phase.END)return;
        var s=e.getServer();if(s.getPlayerList().getPlayers().isEmpty())return;
        server++;
        if(ivf.forge.vehicle.TrackTowTrial.ON){ivf.forge.vehicle.TrackTowTrial.event(s.getPlayerList().getPlayers().get(0),server);return;}
        if(EffectTrial.ON){EffectTrial.event(s.getPlayerList().getPlayers().get(0),server);return;}
        if(TrackClimbTrial.ON){TrackClimbTrial.event(s.getPlayerList().getPlayers().get(0),server);return;}
        if(LoadTrial.ON){LoadTrial.event(s.getPlayerList().getPlayers().get(0),server);return;}
        if(ivf.forge.vehicle.WaveTrial.ON){ivf.forge.vehicle.WaveTrial.event(s.getPlayerList().getPlayers().get(0),server);return;}
        ru.front.field.CareTrial.event(s.overworld(),server);
        RigTrial.run(s.getPlayerList().getPlayers().get(0),server);
        if(server==25)GunTrial.run();
        if(server==6){
            var p=s.getPlayerList().getPlayers().get(0);
            p.getInventory().add(new net.minecraft.world.item.ItemStack(FieldDynamics.TOOLS.get()));
            p.getInventory().add(new net.minecraft.world.item.ItemStack(FieldDynamics.SPLINT.get()));
            p.getInventory().add(new net.minecraft.world.item.ItemStack(FieldDynamics.BANDAGE.get()));
            p.getInventory().add(new net.minecraft.world.item.ItemStack(FieldDynamics.PAIN.get()));
            s.getCommands().performPrefixedCommand(p.createCommandSourceStack(),"field workshop set 12");
            s.getCommands().performPrefixedCommand(p.createCommandSourceStack(),"field status");
            LOG.info("BENCH server loaded, {} {}",ivf.forge.vehicle.IvfSettings.get(s).mode(),ivf.forge.vehicle.IvfSettings.get(s).tracks());
        }
    }
}
