package example.bodycam;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import java.nio.file.*;

@Mod.EventBusSubscriber(modid="bodycam",value=Dist.CLIENT)
public class BodySmoke{
 static int phase,ticks,at,renderFrames;static boolean ended;static long measuredAt;
 @SubscribeEvent public static void perf(TickEvent.RenderTickEvent e){
  if(Boolean.getBoolean("bodycam.smoke") && e.phase==TickEvent.Phase.END)renderFrames++;
 }
 static void measure(String name){
  long now=System.nanoTime();
  if(measuredAt!=0)System.out.println("G0 PERFORMANCE "+name+" "+(renderFrames*1000000000.0/(now-measuredAt))+" rendered frames/s");
  measuredAt=now;renderFrames=0;
 }
 @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e)throws Exception{
  if(!Boolean.getBoolean("bodycam.smoke") || e.phase!=TickEvent.Phase.END || ended)return;
  var mc=Minecraft.getInstance();ticks++;
  if(phase==0 && mc.level==null && mc.screen!=null && ticks>90 && mc.getOverlay()==null){
   GameRules rules=new GameRules();rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false,null);
   mc.createWorldOpenFlows().createFreshLevel("bodycam-test-"+System.currentTimeMillis(),
    new LevelSettings("Body Cam Test",GameType.CREATIVE,false,Difficulty.PEACEFUL,true,rules,net.minecraft.world.level.WorldDataConfiguration.DEFAULT),
    new WorldOptions(675,false,false),
    r->r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions());
   phase=1;
  }
  if(mc.player==null||!mc.hasSingleplayerServer())return;
  if(phase==1){
   var id=mc.player.getUUID();
   mc.getSingleplayerServer().execute(()->{
    var p=mc.getSingleplayerServer().getPlayerList().getPlayer(id);
    BodyCam.slot(p).insertItem(0,new ItemStack(BodyCam.G0.get()),false);
    p.getInventory().add(new ItemStack(BodyCam.G0.get()));
   });phase=10;at=ticks;
  }else if(phase==10 && ticks-at>300){phase=2;at=ticks;measure("warmup");
  }else if(phase==2 && ticks-at>60 && BodyCam.equipped(mc.player)){
   mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
   measure("without recording");CameraClient.start();phase=3;at=ticks;
  }else if(phase==3 && ticks-at>120){
   if((CameraClient.shown==null?mc.options.getCameraType():CameraClient.shown)!=CameraType.THIRD_PERSON_FRONT)throw new IllegalStateException("Recording changed player view");
   measure("recording");CameraClient.stop();phase=4;at=ticks;
  }else if(phase==4 && CameraClient.recorder==null){
   mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
   var id=mc.player.getUUID();
   mc.getSingleplayerServer().execute(()->{
       var player=mc.getSingleplayerServer().getPlayerList().getPlayer(id);
       net.minecraftforge.network.NetworkHooks.openScreen(player,new net.minecraft.world.SimpleMenuProvider((cid,inv,p)->{
           try{
               return (net.minecraft.world.inventory.AbstractContainerMenu)Class.forName("com.flpv.client.gui.reforger.ReforgerInventoryMenu")
                   .getConstructor(int.class,net.minecraft.world.entity.player.Inventory.class,net.minecraft.world.Container.class,net.minecraft.world.entity.Entity.class)
                   .newInstance(cid,inv,null,null);
           }catch(Exception ex){throw new IllegalStateException(ex);}
       },net.minecraft.network.chat.Component.literal("G-0 test")),buf->{buf.writeInt(-1);buf.writeInt(54);buf.writeUtf("Инвентарь");});
   });
   phase=5;at=ticks;
  }else if(phase==5 && ticks-at>40){
   Path folder=Path.of("E:/example-publish/bodycam-tests");
   try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(folder.resolve("chest.png"));}
   if(mc.player.containerMenu.getClass().getName().contains("Reforger")){
       int ix=mc.player.containerMenu.getClass().getField("bodycamSlot").getInt(mc.player.containerMenu);
       if(ix<0 || !mc.player.containerMenu.getSlot(ix).hasItem())throw new IllegalStateException("missing camera inventory slot");
       try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(folder.resolve("inventory-slot.png"));}
   }else throw new IllegalStateException("custom inventory did not open");
   Files.writeString(folder.resolve("smoke-result.txt"),"PASS recording completed, equipment visible, game frames captured");
   ended=true;mc.stop();
  }
 }
}
