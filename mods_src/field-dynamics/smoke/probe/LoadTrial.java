package probe;
import ivf.forge.vehicle.*;
import ivf.physics.math.Vec3;
import net.minecraft.client.*;
import net.minecraft.server.level.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import java.util.ArrayList;
import java.util.Locale;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.lang.reflect.Field;

/** Test-only. Sample VehicleWorld.guardChain itself, including its stock speed governor. */
public final class LoadTrial {
    public static final boolean ON=Boolean.getBoolean("field.load");
    static final int[] CASES={2,4,8,12,16,3};
    static final ArrayList<Bmp2Entity> fleet=new ArrayList<>();
    static int stage,k;
    static final boolean CREW=Boolean.getBoolean("field.crew");
    static final ArrayList<Integer> seats=new ArrayList<>();
    public static boolean occupied(Bmp2Entity v){return ON&&CREW&&seats.contains(v.getId());}
    static volatile int pic;
    static volatile boolean finished;
    static double oldAvg;
    static Field average,filled,limit,floor;
    static int last;
    static long prior;
    static PrintWriter report;
    static Field field(String n)throws Exception{
        Field f=VehicleWorld.class.getDeclaredField(n);f.setAccessible(true);return f;
    }
    static void client(Minecraft mc){
        mc.options.hideGui=true;
        if(pic>last){
            last=pic;
            try(var snap=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
                var file=new java.io.File(mc.gameDirectory,"screenshots/view-"+last+".png");
                file.getParentFile().mkdirs();snap.writeToFile(file);
            }catch(Exception e){Smoke.LOG.error("BENCH LOAD photo",e);}
        }
        if(finished){Smoke.LOG.info("BENCH LOAD stopping");mc.stop();}
    }
    static void event(ServerPlayer p,int n){
        if(finished)return;
        try{test(p,n);}catch(Throwable e){Smoke.LOG.error("BENCH LOAD FAILED",e);finished=true;if(report!=null)report.close();}
    }
    static void test(ServerPlayer p,int n)throws Exception{
        if(n<8)return;
        ServerLevel l=p.serverLevel();var world=VehicleWorld.get(l);var cfg=IvfSettings.get(l.getServer());
        if(n==8){
            VehicleWorld.DORMANCY_FOR_TESTS=false;
            average=field("physicsAverage");filled=field("physicsFilled");limit=field("chainLimit");floor=field("floorTicks");
            report=new PrintWriter(Files.newBufferedWriter(Path.of("tracks.csv")));
            report.println("size;tick;spawned;chain;links;kmh;rawMs;guardMs;limitMps;floorTicks;wallMs;z;occupied;occupiedFull;botFull");
            p.teleportTo(l,.5,-54.0,-32,0,20);
            for(int row=0;row<16;row++){
                int x=(row%2==0?1:-1)*(3+6*(row/2));
                for(int z=-16;z<=42;z+=6){
                    int side=((z+16)/6+row)%2==0?1:-1;
                    l.setBlock(new BlockPos(x+2*side,-60,z),Blocks.SMOOTH_STONE_SLAB.defaultBlockState(),2);
                    l.setBlock(new BlockPos(x+side,-60,z),Blocks.SMOOTH_STONE_SLAB.defaultBlockState(),2);
                }
            }
        }
        if(n<55)return;
        int goal=CASES[stage];
        if(k==0){
            cfg.setGuard(true);
            cfg.setTracks(TrackMode.CHAIN);
            p.teleportTo(l,.5,-54.5,-32,0,20);
            Smoke.LOG.info("BENCH LOAD start size={} guard={} mode={}",goal,cfg.guard(),cfg.tracks());
        }
        if(k>=8&&fleet.size()<goal){
            int row=fleet.size();int x=(row%2==0?1:-1)*(3+6*(row/2));
            var v=Bmp2Entity.spawn(l,x+.5,-59.44,-17,0);
            if(v==null)throw new IllegalStateException("spawn "+row);
            if(CREW&&goal>=8&&row<goal-4)v.addTag("flpv_convoy");
            fleet.add(v);
        }
        if(CREW&&k==32){
            for(int j=0;j<Math.min(goal,4);j++){
                var v=fleet.get(goal-1-j);
                seats.add(v.getId());
            }
            Smoke.LOG.info("BENCH LOAD seats {}",seats.size());
        }
        if(CREW&&k==159)seats.subList(0,Math.max(0,seats.size()-1)).clear();
        int count=0,links=0,occupied=0,occupiedFull=0,botFull=0;
        double speed=0,z=0;
        for(var v:fleet){
            if(v.isRemoved())throw new IllegalStateException("despawn");
            if(v.chain())count++;
            if(occupied(v)||!v.getPassengers().isEmpty()){occupied++;if(v.chain())occupiedFull++;}
            if(v.getTags().contains("flpv_convoy")&&v.chain())botFull++;
            var rig=v.rig();links+=rig.shoes().size();
            var state=world.physics().state(rig.hull());
            z+=v.getZ();
            speed+=state.linearVelocity().z();
            if(k>=55&&k<213&&state.linearVelocity().z()<3.35){
                world.physics().addImpulse(rig.hull(),new Vec3(0,0,v.spec().mass()*.54),state.centerOfMass());
            }
        }
        int total=Math.max(1,fleet.size());
        speed/=total;z/=total;
        double avg=average.getDouble(world);
        double raw=filled.getInt(world)<=1?avg:4*avg-3*oldAvg;
        oldAvg=avg;
        long now=System.nanoTime();double wall=prior==0?0:(now-prior)*1e-6;prior=now;
        if(k%30==0||k==goal+8)Smoke.LOG.info("BENCH LOAD size={} k={} active={} links={} speed={} avg={} cap={} floor={} z={} mode={}",
             goal,k,count,links,speed,avg,limit.getDouble(world),floor.getInt(world),z,cfg.tracks());
        report.printf(Locale.ROOT,"%d;%d;%d;%d;%d;%.3f;%.5f;%.5f;%.2f;%d;%.3f;%.3f;%d;%d;%d%n",goal,k,fleet.size(),count,links,3.6*speed,raw,avg,limit.getDouble(world),floor.getInt(world),wall,z,occupied,occupiedFull,botFull);
        if(k%25==0)report.flush();
        if(k==80)p.teleportTo(l,.5,-52.7,19,180,16);
        if(k==66||k==102||k==125||k==155||k==185)pic=goal*1000+k;
        k++;
        if(k>=(goal==3?340:222)||k>=80&&count==0&&!cfg.tracks().chain()){
            Smoke.LOG.info("BENCH LOAD end size={} final={} physical={} k={}",goal,cfg.tracks(),count,k);
            report.flush();
            seats.clear();
            for(var v:fleet)v.discard();
            fleet.clear();stage++;k=0;
            if(stage>=CASES.length){finished=true;report.close();}
        }
    }
}