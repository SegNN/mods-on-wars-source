package probe;

import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.aircraft.mi8.Mi8Variant;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.client.event.sound.PlaySoundSourceEvent;
import ru.front.field.FieldDynamics;

@Mod.EventBusSubscriber(modid=FieldDynamics.ID,value=Dist.CLIENT)
public final class RotorAudioTrial {
   static int menu, tick;
   static volatile boolean opened, joined, done;
   static Mi8Entity heli;
   static void log(String s){System.out.println("ROTQA "+System.currentTimeMillis()+" "+s);}
   @SubscribeEvent public static void played(PlaySoundSourceEvent e){
      if(!Boolean.getBoolean("rotor.qa"))return;
      var s=e.getSound();
      if(s.getLocation().toString().startsWith("ivf:"))log("SOURCE "+s.getLocation()+" "+s.getVolume()+" "+s.getPitch()+" "+s.getX()+" "+s.getY()+" "+s.getZ());
   }
   @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
      if(!Boolean.getBoolean("rotor.qa")||e.phase!=TickEvent.Phase.END)return;
      var mc=Minecraft.getInstance();
      if(done){log("end");mc.stop();return;}
      if(!opened&&mc.level==null&&mc.getOverlay()==null&&mc.screen!=null&&++menu>35){
         opened=true;mc.options.pauseOnLostFocus=false;
         log("start "+mc.screen.getClass().getName());
         mc.createWorldOpenFlows().createFreshLevel("BladeSound",new LevelSettings("BladeSound",GameType.CREATIVE,false,Difficulty.PEACEFUL,true,
             new GameRules(),WorldDataConfiguration.DEFAULT),new WorldOptions(5214L,false,false),
             r->r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions());
      }
      if(opened&&mc.level!=null&&mc.player!=null&&mc.getOverlay()==null&&mc.getSingleplayerServer()!=null){
         if(mc.screen!=null && mc.screen.getClass().getName().contains("AxiomIntroduction"))mc.setScreen(null);
         if(!joined)log("joined");
         joined=true;
      }
   }
   @SubscribeEvent public static void server(TickEvent.ServerTickEvent e){
      if(!Boolean.getBoolean("rotor.qa")||!joined||e.phase!=TickEvent.Phase.END)return;
      var server=e.getServer();
      if(server.isDedicatedServer()||server.getPlayerList().getPlayers().isEmpty())return;
      var p=server.getPlayerList().getPlayers().get(0);
      var level=server.overworld();
      tick++;
      if(tick==1)p.teleportTo(level,0,-60,-14,0,-8);
      int step=(tick-1)%178;
      int trial=(tick-1)/178 + (Boolean.getBoolean("rotor.tailOnly") ? 2 : 0);
      if(step==37){
         log("start trial "+trial);
         p.teleportTo(level,0,-60,-14,0,-8);
         heli=Mi8Entity.spawn(level,0,-60,0,0,null,Mi8Variant.AMTSH);
         heli.drive().hold(1.0);
      }
      if(step==59&&trial!=1)log("mount="+heli.mount(p,0));
      if(step==96){
         log("hit "+trial+" riding="+(p.getVehicle()==heli)+" rpm="+heli.drive().rotorRpm()+" pos="+heli.position()+" listener="+p.position());
         int x=trial==2?0:10, z=trial==2?-17:-1;
         for(int dx=trial==2?-3:0;dx<=(trial==2?3:0);dx++)
            for(int dz=trial==2?-1:0;dz<=(trial==2?1:0);dz++)
               for(int y=-56;y<=-53;y++)level.setBlockAndUpdate(new BlockPos(x+dx,y,z+dz),Blocks.STONE.defaultBlockState());
      }
      if(step==153){
         log("after "+trial+" rpm="+heli.drive().rotorRpm()+" damage="+heli.damage().save());
         p.stopRiding();heli.discard();
         int x=trial==2?0:10,z=trial==2?-17:-1;
         for(int dx=trial==2?-3:0;dx<=(trial==2?3:0);dx++)
            for(int dz=trial==2?-1:0;dz<=(trial==2?1:0);dz++)
               for(int y=-56;y<=-53;y++)level.setBlockAndUpdate(new BlockPos(x+dx,y,z+dz),Blocks.AIR.defaultBlockState());
         if(trial==2)done=true;
      }
   }
}
