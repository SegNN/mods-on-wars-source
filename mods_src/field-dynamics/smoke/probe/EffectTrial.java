package probe;
import net.minecraft.client.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import com.fullfud.fullfud.client.particle.DroneParticleManager;
import com.fullfud.fullfud.client.vfx.VfxRenderPipeline;
import org.joml.Vector4f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
public final class EffectTrial {
    public static final boolean ON=Boolean.getBoolean("field.stage");
    static final boolean DIAG=Boolean.getBoolean("field.diag");
    static volatile boolean finished;
    static int shot;
    static int last;
    static final org.slf4j.Logger LOG=com.mojang.logging.LogUtils.getLogger();
    static void event(ServerPlayer p,int n){
        if(finished)return;
        try{
            var l=p.serverLevel();
            if(n==8){
                p.teleportTo(l,.5,-59.15,-11.5,0,1.3f);
                for(int x=-14;x<=14;x++)for(int z=-14;z<=14;z++){
                    if((x==0&&z==0)||(Math.abs(x)==5&&z==0)||(x==0&&Math.abs(z)==5)){
                        l.setBlockAndUpdate(new BlockPos(x,-60,z),(z==0&&x==0?Blocks.RED_CONCRETE:Blocks.YELLOW_CONCRETE).defaultBlockState());
                    }else if(Math.abs(z)<2||Math.abs(x)<2)l.setBlockAndUpdate(new BlockPos(x,-61,z),Blocks.SMOOTH_STONE.defaultBlockState());
                    else if(Math.abs(x)==2||Math.abs(z)==2)l.setBlockAndUpdate(new BlockPos(x,-61,z),Blocks.WHITE_CONCRETE.defaultBlockState());
                }
            }
            if(n==221)p.teleportTo(l,12.5,-59.15,.5,90,1.3f);
            if(n==351)p.teleportTo(l,.5,-59.15,12.5,180,1.3f);
            if(n==481)p.teleportTo(l,-11.5,-59.15,.5,-90,1.3f);
            if(n==620)p.teleportTo(l,-13,-59.24,10,-125,2.4f);
            if(n==775)p.teleportTo(l,20,-59.2,2,86,-6f);
            if(n>960)finished=true;
        }catch(Throwable failure){LOG.error("BENCH STAGE event",failure);finished=true;}
    }
    static void client(Minecraft mc){
        mc.options.hideGui=true;
        if(finished){Reel.done();mc.stop();return;}
        int n=Smoke.server;
        if(n==last||n<91)return;
        last=n;
        try{
            var zero=new Vec3(.5,-58.94,.5);
            if(n<568)DroneParticleManager.fieldEngine(zero,Vec3.ZERO,2,false,false);
            if(n==100||n==250||n==390||n==507||n==550){
                var camera=mc.gameRenderer.getMainCamera();
                Vec3 rel=zero.subtract(camera.getPosition());
                var view=new Matrix4f(VfxRenderPipeline.blastView());
                var proj=new Matrix4f(VfxRenderPipeline.blastProjection());
                var p=new Vector4f((float)rel.x,(float)rel.y,(float)rel.z,1);
                var projected=proj.transform(view.transform(p));
                var f=new Vector3f(0,0,-1).rotate(camera.rotation());
                LOG.info("BENCH STAGE n={} saved={} cam={} f={} ndc={} {} {}",n,VfxRenderPipeline.hasBlastFrame(),camera.getPosition(),f,projected.x/projected.w,projected.y/projected.w,projected.z/projected.w);
                BlastTrial.inventory(mc,n);
            }
            if(DIAG&&n<568){
                var field=DroneParticleManager.class.getDeclaredField("PARTICLES");field.setAccessible(true);
                for(var p:(java.util.List<?>)field.get(null)){
                    var prop=p.getClass().getDeclaredField("fieldMaterial");prop.setAccessible(true);
                    prop.setInt(p,(n/65)%2==1?5:2);
                }
            }
            if(n>=657&&shot==0){shot++;ivf.forge.client.particle.BlastClient.api(.5,-58.93,.5,14,"fuel",false);}
            if(n>=823&&shot==1){shot++;ivf.forge.client.particle.BlastClient.api(.5,-53,7.1,14,"he",true);}
        }catch(Throwable failure){LOG.error("BENCH STAGE client",failure);finished=true;}
    }
}
