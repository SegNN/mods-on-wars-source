package com.example.remotec4.client.road;

import java.util.ArrayList;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.ClipContext;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid="allah",value=Dist.CLIENT)
public final class BlastScene {
    @Mod.EventBusSubscriber(modid="allah",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Sources {
        @SubscribeEvent(priority=EventPriority.LOWEST)
        public static void register(RegisterParticleProvidersEvent e) {
            // Use existing packets, including the vanilla explosion packet used by MTS and TaCZ.
            e.registerSpecial(ParticleTypes.EXPLOSION_EMITTER,(type,w,x,y,z,u,v,k)->{ignite(w,x,y,z,1f);return null;});
            e.registerSpecial(ParticleTypes.EXPLOSION,(type,w,x,y,z,u,v,k)->{ignite(w,x,y,z,.61f);return null;});
            var flash=ForgeRegistries.PARTICLE_TYPES.getValue(new ResourceLocation("allah","c4_flash"));
            if (flash instanceof SimpleParticleType p) e.registerSpecial(p,(type,w,x,y,z,u,v,k)->{ignite(w,x,y,z,1.14f);return null;});
        }
    }

    private static ClientLevel scene;
    static final ArrayList<Cloud> clouds=new ArrayList<>(12);
    static final class Cloud {
        final Vec3 origin;
        final float scale,seed,ground;
        final int soil;
        double start;
        final ArrayList<Shard> shards=new ArrayList<>();
        Cloud(ClientLevel world, Vec3 point,float size,double now){
            origin=point; start=now; scale=size;
            Random rng=new Random(Double.doubleToLongBits(point.x*31+point.z*71+point.y+now));
            seed=rng.nextFloat()*90;
            BlockPos pos=BlockPos.containing(point);
            int kind=-1;
            double height=point.y;
            if(!world.getFluidState(pos).isEmpty())kind=3;
            else for(int i=0;i<5;i++){
                var block=world.getBlockState(pos.below(i));
                var shape=block.getCollisionShape(world,pos.below(i));
                if (shape.isEmpty() && !block.is(Blocks.SNOW))continue;
                height=pos.getY()-i+(shape.isEmpty()?.125:shape.max(net.minecraft.core.Direction.Axis.Y));
                if (point.y-height>2.65*size) break;
                kind=block.is(BlockTags.SAND)?1:block.is(Blocks.SNOW)||block.is(Blocks.SNOW_BLOCK)||block.is(Blocks.POWDER_SNOW)?2:
                    block.is(BlockTags.DIRT)?4:0;
                break;
            }
            soil=kind;
            ground=(float)Math.min(.28,height-point.y);
            int count=kind==3?0:Math.round((clouds.size()<4?37:11)*size);
            for (int i=0;i<count;i++)shards.add(new Shard(point,size,rng));
        }
        float age(double now){return (float)Math.max(0,now-start);}
    }
    static final class Shard {
        final Vec3[] tail=new Vec3[10];
        Vec3 velocity;
        final float lifetime;
        int bounces;
        Shard(Vec3 point,float size,Random r) {
            double a=6.283*r.nextDouble(),speed=(3+15*r.nextDouble())*size;
            java.util.Arrays.fill(tail,point);
            velocity=new Vec3(speed*Math.sin(a),size*(2+14*r.nextDouble()),speed*Math.cos(a));
            lifetime=.6f+1.5f*r.nextFloat();
        }
        void advance(ClientLevel w) {
            Vec3 from=tail[0],to=from.add(velocity.scale(.05));
            velocity=velocity.scale(.943).add(0,-.69,0);
            var hit=w.clip(new ClipContext(from,to,ClipContext.Block.COLLIDER,ClipContext.Fluid.ANY,Minecraft.getInstance().player));
            if(hit.getType()==HitResult.Type.BLOCK){
                Vec3 normal=Vec3.atLowerCornerOf(hit.getDirection().getNormal());
                to=hit.getLocation().add(normal.scale(.025));
                velocity=velocity.subtract(normal.scale(1.48*velocity.dot(normal))).scale(.71);
                bounces++;
            }
            System.arraycopy(tail,0,tail,1,tail.length-1);
            tail[0]=to;
        }
    }

    static double time() {
        return (scene.getGameTime()+Minecraft.getInstance().getFrameTime())*.05;
    }
    public static void ignite(ClientLevel w,double x,double y,double z,float scale){
        if(w!=scene){scene=w;clouds.clear();}
        Vec3 pos=new Vec3(x,y,z);
        var cam=Minecraft.getInstance().gameRenderer.getMainCamera();
        if (cam.getPosition().distanceToSqr(pos)>128*128) return;
        double now=time();
        for (Cloud c:clouds)if(c.age(now)<.15 && c.origin.distanceToSqr(pos)<1.44)return;
        if(clouds.size()>=12)clouds.remove(0);
        clouds.add(new Cloud(w,pos,scale,now));
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        Minecraft mc=Minecraft.getInstance();
        if(e.phase!=TickEvent.Phase.END)return;
        if(scene!=mc.level){clouds.clear();scene=null;}
        if(scene==null||mc.isPaused()||mc.player==null)return;
        double now=time();
        clouds.removeIf(c->c.age(now)>22.5 || c.origin.distanceToSqr(mc.player.position())>144*144);
        for(Cloud c:clouds){
            c.shards.removeIf(s->s.bounces>2||c.age(now)>s.lifetime);
            for(Shard s:c.shards)s.advance(scene);
        }
    }
    @SubscribeEvent public static void camera(ViewportEvent.ComputeCameraAngles e) {
        if(scene==null || scene!=Minecraft.getInstance().level)return;
        double roll=0,pitch=0;
        for(Cloud c:clouds) {
            double d=c.origin.distanceTo(e.getCamera().getPosition());
            double t=c.age(time())-d/190;
            if(t<0 || t>.27)continue;
            double amp=c.scale*Math.max(0,1-d/45)*Math.pow(1-t/.27,2);
            roll+=Math.sin(t*82)*amp*1.35;
            pitch+=Math.sin(t*63)*amp*1.7;
        }
        e.setRoll(e.getRoll()+(float)Math.max(-2,Math.min(2,roll)));
        e.setPitch(e.getPitch()+(float)Math.max(-2.6,Math.min(2.6,pitch)));
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent e){
        if(scene==null || scene!=Minecraft.getInstance().level||clouds.isEmpty())return;
        if(e.getStage()==RenderLevelStageEvent.Stage.AFTER_PARTICLES)BlastRenderer.capture();
        if(e.getStage()==RenderLevelStageEvent.Stage.AFTER_WEATHER)BlastRenderer.draw(e,clouds,time());
    }
}
