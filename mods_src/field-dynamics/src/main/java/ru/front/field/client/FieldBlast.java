package ru.front.field.client;

import com.fullfud.fullfud.client.particle.DroneParticleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ru.front.field.FieldDynamics;
import ru.front.field.physics.BlastModel;

@Mod.EventBusSubscriber(modid=FieldDynamics.ID,value=Dist.CLIENT)
public final class FieldBlast {
    public static final int IVF=1, FLPV=2, DRONE=4, INBOUND=8;
    private static final BlastModel.Recent RECENT=new BlastModel.Recent();
    private static ClientLevel world;
    private static long shakeStart;
    private static double quake;
    private FieldBlast(){}
    @SubscribeEvent public static void unload(LevelEvent.Unload e){
        if(e.getLevel()==world){world=null;RECENT.clear();quake=0;}
    }
    public static boolean begin(int source,double x,double y,double z){
        var level=Minecraft.getInstance().level;
        if(level==null)return false;
        if(level!=world){world=level;RECENT.clear();quake=0;}
        return RECENT.accept(level.getGameTime(),x,y,z,source);
    }
    private static byte material(BlockState block){
        if(block==null)return 0;
        if(block.getFluidState().is(FluidTags.WATER))return 4;
        if(block.is(BlockTags.SNOW)||block.is(Blocks.POWDER_SNOW)||block.is(Blocks.ICE))return 6;
        if(block.is(BlockTags.SAND))return 2;
        if(block.is(BlockTags.LOGS)||block.is(BlockTags.PLANKS))return 5;
        if(block.is(BlockTags.MINEABLE_WITH_PICKAXE))return 3;
        return 0;
    }
    public static int ivf(double x,double y,double z,double visual,boolean air,boolean fuel,boolean buried,
                          int late,BlockState block,double nx,double ny,double nz){
        if(!begin(IVF,x,y,z))return 0;
        return DroneParticleManager.fieldEffect(new Vec3(x,y,z),visual,air?Vec3.ZERO:new Vec3(nx,ny,nz),material(block),
                fuel,buried,late,true,false);
    }
    public static void glass(ru.front.field.FieldNetwork.Glass packet){
        DroneParticleManager.fieldChips(new Vec3(packet.x(),packet.y(),packet.z()),packet.radius(),packet.count(),true);
    }
    public static void flpv(double x,double y,double z,float radius,boolean vehicle){
        if(!begin(FLPV,x,y,z))return;
        BlockPos at=BlockPos.containing(x,y+.3,z);
        BlockState ground=null;
        for(int i=0;i<4;i++){
            BlockPos p=at.below(i);if(!world.hasChunkAt(p))break;
            BlockState b=world.getBlockState(p);if(!b.isAir()){ground=b;break;}
        }
        double size=Math.min(300,Math.max(.25,5*Math.pow(radius/4.0,2.1)));
        DroneParticleManager.fieldEffect(new Vec3(x,y,z),size,ground==null?Vec3.ZERO:new Vec3(0,1,0),
            material(ground),vehicle,false,0,true,true);
    }
    /** Inbound уже создаёт объёмную сетку, пыль, обломки, отложенный звук и летящий фронт. Добавляем только свет. */
    public static void inbound(Vec3 at,double visual,boolean air,boolean buried){
        if(buried||visual<=0||!begin(INBOUND,at.x,at.y,at.z))return;
        DroneParticleManager.fieldEffect(at,visual,air?Vec3.ZERO:new Vec3(0,1,0),(byte)0,false,false,0,false,true);
    }
    public static void impulse(Vec3 at,double scale){
        var mc=Minecraft.getInstance();if(mc.player==null)return;
        double distance=mc.gameRenderer.getMainCamera().getPosition().distanceTo(at);
        double value=BlastModel.shake(distance,scale)*FieldDynamics.SHAKE.get();
        if(value<.01)return;
        long now=System.nanoTime();
        quake=Math.min(1.45,value+Math.max(0,quake)*Math.exp(-Math.max(0,now-shakeStart)/130000000.0)*.4);
        shakeStart=now+(long)(distance*2_915_452.0);
    }
    @SubscribeEvent public static void camera(ViewportEvent.ComputeCameraAngles e){
        if(quake<=0||Minecraft.getInstance().isPaused())return;
        double dt=(System.nanoTime()-shakeStart)*1e-9;if(dt<0)return;
        if(dt>.75){quake=0;return;}
        double a=quake*Math.exp(-dt*6.8);
        e.setPitch(e.getPitch()+(float)(a*(Math.sin(dt*68)+.33*Math.sin(dt*124))));
        e.setRoll(e.getRoll()+(float)(a*.59*Math.sin(dt*46.5)));
        e.setYaw(e.getYaw()+(float)(a*.39*Math.sin(dt*103)));
    }
}
