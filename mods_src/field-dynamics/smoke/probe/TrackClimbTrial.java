package probe;

import ivf.forge.vehicle.*;
import ivf.physics.math.*;
import net.minecraft.client.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.decoration.ArmorStand;
import java.io.PrintWriter;
import java.nio.file.*;
import java.util.Locale;

public final class TrackClimbTrial {
    public static final boolean ON=Boolean.getBoolean("field.climb");
    static final boolean LEFT=Boolean.getBoolean("field.left");
    static final int LOW=LEFT?-2:1, HIGH=LOW+2;
    static final org.slf4j.Logger LOG=com.mojang.logging.LogUtils.getLogger();
    static Bmp2Entity tank;
    static ArmorStand pilot;
    static volatile int which,id=-1;
    static int last,stills;
    static volatile boolean finished;
    static PrintWriter report;
    public static boolean full(Bmp2Entity b){return ON&&which%2==0&&id==b.getId();}
    static double min,edge,halfWidth,span;
    static int tests,edges;
    static void sample(Vec3 p,Quat rot,double th){
        if(p.z()>-.6&&p.z()<1.6&&p.x()>LOW-.6&&p.x()<HIGH+.6){
            Vec3 up=rot.rotate(Vec3.Y),x=rot.rotate(Vec3.X).multiply(halfWidth),z=rot.rotate(Vec3.Z).multiply(span);
            var centre=p.add(up.multiply(up.y()>0?-th:th));
            for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++){
                Vec3 sole=centre.add(x.multiply(i)).add(z.multiply(j));
                if(sole.x()<LOW||sole.x()>=HIGH||sole.z()<0||sole.z()>=1)continue;
                double clearance=sole.y()+60-(which>=4?0:which>=2?1:.5);
                edge=Math.min(edge,clearance);edges++;
            }
        }
        if(p.x()<LOW||p.x()>=HIGH||p.z()<0||p.z()>=1)return;
        double height=which>=4?0:which>=2?1:.5;
        double bottom=p.y()-Math.abs(rot.rotate(Vec3.Y).y())*th;
        min=Math.min(min,bottom+60-height);tests++;
    }
    static void client(Minecraft mc){
        mc.options.hideGui=true;
        if(finished){Reel.done();if(report!=null)report.close();mc.stop();return;}
        if(Smoke.server==last)return;
        try{
            last=Smoke.server;
            if(report==null){
                report=new PrintWriter(Files.newBufferedWriter(Path.of("climb.csv")));
                report.println("stage;tick;full;x;z;y;links;gap;vy;vz;roll;points;sole");
            }
            if(!(mc.level.getEntity(id) instanceof Bmp2Entity b))return;
            var rig=b.rig();var cfg=b.spec().gear();
            var snapshot=b.assembly().binding().renderFrame(mc.getFrameTime()).snapshot();
            var root=snapshot.bodies().get(rig.hull().id());if(root==null)return;
            tests=edges=0;min=edge=32;halfWidth=cfg.shoeHalfWidth();span=cfg.pitch()*.48;
            for(var pad:rig.shoes()){
                var s=snapshot.bodies().get(pad.body().id());
                if(s!=null){
                    var local=rig.padOffset(snapshot,pad);
                    sample(s.worldPoint(local.position()),s.rotation().multiply(local.rotation()),cfg.shoeHalfThickness());
                }
            }
            if(rig.lightweight())for(int k=0;k<2;k++)for(int j=0;j<rig.tread().links();j++){
                var t=rig.tread().pose(snapshot,k,j);
                sample(root.worldPoint(t.position()),root.rotation().multiply(t.rotation()),cfg.shoeHalfThickness());
            }
            double roll=Math.toDegrees(Math.asin(root.rotation().rotate(Vec3.X).y()));
            var pos=root.position();var vel=root.linearVelocity();
            report.printf(Locale.ROOT,"%d;%d;%s;%.5f;%.5f;%.5f;%d;%.5f;%.3f;%.3f;%.2f;%d;%.5f%n",which,last,b.chain(),pos.x(),pos.z(),pos.y(),tests,min,vel.y(),vel.z(),roll,edges,edge);
            if(last%10==0)report.flush();
            if(last%6==0&&pos.z()>-4.1&&pos.z()<4.25&&stills<80&&!Reel.ON){
                try(var snap=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
                    var file=new java.io.File(mc.gameDirectory,"screenshots/view-"+last+".png");
                    file.getParentFile().mkdirs();snap.writeToFile(file);stills++;
                }
            }
        }catch(Throwable failure){LOG.error("BENCH CLIMB client FAILED",failure);finished=true;}
    }
    static void event(ServerPlayer p,int n){
        if(finished)return;
        try{test(p,n);}catch(Throwable e){LOG.error("BENCH CLIMB FAILED n="+n,e);finished=true;}
    }
    static void test(ServerPlayer p,int n){
        if(n<8)return;
        ServerLevel l=p.serverLevel();
        var sim=VehicleWorld.get(l);
        if(n==8){
            VehicleWorld.DORMANCY_FOR_TESTS=false;
            IvfSettings.get(l.getServer()).setTracks(TrackMode.CHAIN);
            IvfSettings.get(l.getServer()).setGuard(true);
            p.teleportTo(l,LEFT?-6.65:7.56,-60.69,.5,LEFT?-90:90,1);
            l.setDayTime(2200);
        }
        if(n<39)return;
        int i=(n-39)%280;which=(n-39)/280;
        if(which>=5||Reel.ON&&which>=4){finished=true;return;}
        if(i==0){
            if(LEFT&&which==2)p.teleportTo(l,-7.1,-60.55,3,-108,0);
            if(LEFT&&which==3)p.teleportTo(l,-7.4,-59.85,-1.8,-74,4);
            if(tank!=null){pilot.stopRiding();pilot.discard();tank.discard();}
            for(int x=LOW;x<HIGH;x++)l.setBlockAndUpdate(new BlockPos(x,-60,0),(which>=4?Blocks.AIR:which<2?Blocks.SMOOTH_STONE_SLAB:Blocks.SMOOTH_STONE).defaultBlockState());
            tank=Bmp2Entity.spawn(l,.5,-59.61,-6.5,0);
            if(tank==null)throw new IllegalStateException("spawn");
            id=tank.getId();tank.setFuelFraction(.8);
            if(which%2!=0)tank.addTag("flpv_convoy");
            pilot=new ArmorStand(l,.5,-59.6,-6.5);
            pilot.setInvisible(true);pilot.setInvulnerable(true);pilot.setNoGravity(true);
            if(!l.addFreshEntity(pilot))throw new IllegalStateException("bot");
        }
        if(i==30&&!tank.mountBot(pilot,0))throw new IllegalStateException("bot seat");
        if(i>=30){
            var s=sim.physics().state(tank.rig().hull());
            double v=s.linearVelocity().z();
            float throttle=i<52||tank.getZ()>7.5?0:v<2.8?.56F:.09F;
            tank.driveBot(throttle,0,i<52||tank.getZ()>7.5);
            if(tank.chain()){
                double clearance=20,xx=0,zz=0;
                for(var pad:tank.rig().shoes()){
                    var state=sim.physics().state(pad.body());
                    var pos=state.position();
                    if(pos.x()>=LOW&&pos.x()<HIGH&&pos.z()>=0&&pos.z()<1){
                        double floor=pos.y()-Math.abs(state.rotation().rotate(Vec3.Y).y())*tank.spec().gear().shoeHalfThickness()+60-(which>=4?0:which>=2?1:.5);
                        if(floor<clearance){xx=pos.x();zz=pos.z();clearance=floor;}
                    }
                }
                if(clearance<1)LOG.info("BENCH EDGE {} {} {} {} {} {} {}",which,i,tank.getZ(),xx,zz,clearance,tank.rig().climbing());
                double err=tank.rig().pinError();
                LOG.info("BENCH PINS {} {} {} {} {} {} {} {}",which,i,tank.getZ(),v,err,tank.rig().retainsEndWheels(),tank.rig().climbing(),tank.rig().engagedPins());
            }
            if(i%30==0||i==279)LOG.info("BENCH CLIMB {} i={} z={} speed={} chain={} active={} brake={} status={}",which,i,tank.getZ(),v,tank.chain(),tank.running(),tank.parking(),tank.damageMask());
        }
    }
}
