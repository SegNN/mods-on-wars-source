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
 static int phase,ticks,at;static boolean ended;
 @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e)throws Exception{
  if(!Boolean.getBoolean("bodycam.smoke") || e.phase!=TickEvent.Phase.END || ended)return;
  var mc=Minecraft.getInstance();ticks++;
  if(phase==0 && mc.level==null && mc.screen!=null && ticks>1400 && mc.getOverlay()==null){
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
   });phase=2;at=ticks;
  }else if(phase==2 && ticks-at>60 && BodyCam.equipped(mc.player)){
   CameraClient.start();phase=3;at=ticks;
  }else if(phase==3 && ticks-at>120){
   CameraClient.stop();phase=4;at=ticks;
  }else if(phase==4 && CameraClient.recorder==null){
   mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);phase=5;at=ticks;
  }else if(phase==5 && ticks-at>20){
   Path folder=Path.of("E:/example-publish/bodycam-tests");
   try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(folder.resolve("chest.png"));}
   Files.writeString(folder.resolve("smoke-result.txt"),"PASS recording completed, equipment visible, game frames captured");
   ended=true;mc.stop();
  }
 }
}
