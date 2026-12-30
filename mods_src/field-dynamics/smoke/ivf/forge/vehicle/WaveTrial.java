package ivf.forge.vehicle;

import ivf.physics.math.Vec3;
import ivf.humvee.*;
import net.minecraft.client.*;
import net.minecraft.server.level.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.Entity;
import com.fullfud.fullfud.core.FullfudRegistries;
import java.io.PrintWriter;
import java.nio.file.*;
import java.util.Locale;
import ru.front.field.Fleet;

public final class WaveTrial {
    public static final boolean ON=Boolean.getBoolean("field.waves");
    private static final String[][] tests={{"grenade","heavy","contact"},{"FPV","SHAHED","GERAN"},{"centre","centre","centre"},{"centre","centre","centre"},{"mineSide","mineCentre","mineRight"},{"mineNear","mineRoad","mineFar"},{"mineMirror","mineClose","mineGrass"}};
    static final HumveeEntity[] cars=new HumveeEntity[3];
    static final Vec3[] from=new Vec3[3];
    static final org.slf4j.Logger LOG=com.mojang.logging.LogUtils.getLogger();
    static volatile int pic;
    static int last;
    static volatile boolean finished;
    static PrintWriter report;
    public static void client(Minecraft mc){
        mc.options.hideGui=true;
        if(!probe.Reel.ON&&pic>last){
            last=pic;
            try(var snap=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
                var file=new java.io.File(mc.gameDirectory,"screenshots/view-"+last+".png");
                file.getParentFile().mkdirs();snap.writeToFile(file);
            }catch(Exception e){LOG.error("BENCH WAVE photo",e);}
        }
        if(finished){probe.Reel.done();LOG.info("BENCH WAVE stopping");mc.stop();}
    }
    public static void event(ServerPlayer p,int n){
        if(finished)return;
        try{test(p,n);}catch(Throwable e){LOG.error("BENCH WAVE FAILED",e);finished=true;if(report!=null)report.close();}
    }
    static void test(ServerPlayer p,int n)throws Exception{
        if(n<8)return;
        ServerLevel l=p.serverLevel();var world=VehicleWorld.get(l);
        if(n==8){
            VehicleWorld.DORMANCY_FOR_TESTS=false;
            LOG.info("BENCH WAVE ivf.blastShove={}",System.getProperty("ivf.blastShove"));
            report=new PrintWriter(Files.newBufferedWriter(Path.of("waves.csv")));
            report.println("stage;lane;case;tick;dx;dy;dz;roll;pitch;yaw;wheel;debris;locked;driveLost;hull;cornerY");
            p.teleportTo(l,.5,-58.82,-2.6,0,6.5f);
            for(int i=0;i<3;i++){
                int x=(1-i)*7;
                for(int j=5;j<=19;j++)for(int k=-3;k<=3;k++){
                    var tile=Math.abs(k)==2||j==8||j==16?Blocks.QUARTZ_BLOCK:Math.abs(k)==0?Blocks.POLISHED_ANDESITE:Blocks.STONE;
                    l.setBlock(new BlockPos(x+k,-61,j),tile.defaultBlockState(),2);
                    l.setBlock(new BlockPos(x+k,-60,j),Blocks.AIR.defaultBlockState(),2);
                }
            }
        }
        if(n<40)return;
        int stage=(n-40)/158, t=(n-40)%158-71;
        if(stage>=tests.length){report.close();finished=true;return;}
        if(t==-71){
            if(stage==4)p.teleportTo(l,-17,-59.4,22,180,4);
            for(int i=0;i<3;i++){
                if(cars[i]!=null)cars[i].discard();
                cars[i]=HumveeEntity.spawn(l,.5+(1-i)*(stage>=4?18:7),-59.54,12,0,HumveeVariant.M1167,HumveeLivery.GREEN);
            }
        }
        if(t<0)return;
        for(int i=0;i<3;i++){
            var h=cars[i];var s=world.rootIfPresent(h);if(s==null)throw new IllegalStateException("missing car");
            String name=tests[stage][i];
            if(t==0){
                Vec3 pos=s.position();from[i]=pos;
                Vec3 side=new Vec3(pos.x()+2.2,s.centerOfMass().y()+.18,pos.z());
                Vec3 middle=new Vec3(pos.x(),-59.95,pos.z());
                if(name.equals("grenade"))Fleet.wave(h,side,1.3,-1,false);
                if(name.equals("heavy"))Fleet.wave(h,side,8,-1,false);
                if(name.equals("contact"))Fleet.wave(h,new Vec3(pos.x()+1.09,s.centerOfMass().y(),pos.z()),8,1,false);
                if(name.equals("centre"))Fleet.wave(h,middle,7.5,1,true);
                if(stage==1){
                    Entity drone=i==0?FullfudRegistries.FPV_DRONE_ENTITY.get().create(l):
                        i==1?FullfudRegistries.SHAHED_ENTITY.get().create(l):FullfudRegistries.GERAN_5_ENTITY.get().create(l);
                    drone.setPos(side.x(),side.y(),side.z());
                    var src=l.damageSources().explosion(drone,null);
                    var profile=DroneBlastWave.wave(src);
                    if(profile==null)throw new IllegalStateException("missing wave "+name);
                    boolean a=DroneBlastWave.shove(h,side,profile,1.0,1.0,src);
                    DroneBlastWave.fromExplosion(h,side,profile,src);
                    boolean b=DroneBlastWave.shove(h,side.add(new Vec3(.4,0,0)),profile,.6,1.0,src);
                    LOG.info("BENCH WAVE drone={} profile={} first={} repeat={}",name,profile,a,b);
                    drone.discard();
                }
                if(name.equals("mineRight")){
                    for(var wheel:h.rig().car().wheels()){
                        var loc=world.physics().state(wheel.body()).position().subtract(pos);
                        LOG.info("BENCH WAVE wheel {} offset {}",wheel.definition().id(),loc);
                    }
                    MineTrial.trigger(h);
                }
                if(name.startsWith("mine")&&!name.equals("mineRight")){
                    double offset=switch(name){
                        case "mineCentre" -> 0;
                        case "mineNear" -> 1.8;
                        case "mineFar" -> 3.4;
                        case "mineMirror" -> -2.2;
                        case "mineClose" -> 1.29;
                        default -> 2.2;
                    };
                    var at=middle.add(new Vec3(offset,0,0));
                    var mine=new com.flpv.explosives.entity.Tm62MEntity(l,at.x(),at.y(),at.z(),null);
                    if(l.addFreshEntity(mine))mine.detonate();
                }
            }
            Vec3 d=s.position().subtract(from[i]),x=s.rotation().rotate(Vec3.X),y=s.rotation().rotate(Vec3.Y),z=s.rotation().rotate(Vec3.Z);
            double roll=Math.toDegrees(Math.atan2(x.y(),y.y())),pitch=Math.toDegrees(Math.asin(Math.min(1,Math.max(-1,z.y()))));
            double yaw=Math.toDegrees(Math.atan2(z.x(),z.z()));
            var corner=s.worldPoint(new Vec3(1.15,0,2.16));
            if(t==82&&stage==4)LOG.info("BENCH WAVE post {} {} {} roll={} pitch={}",i,h.position(),s.position().subtract(from[i]),roll,pitch);
            report.printf(Locale.ROOT,"%d;%d;%s;%d;%.5f;%.5f;%.5f;%.3f;%.3f;%.3f;%s;%d;%s;%s;%.2f;%.5f%n",stage,i,name,t,d.x(),d.y(),d.z(),roll,pitch,yaw,
                    h.damageState().broken(HumveeDamage.Part.RIGHT_FRONT),h.rig().debrisBodies().size(),Fleet.locked(h),h.driveLost(),h.hullHealth(),corner.y());
        }
        if(t%10==0)report.flush();
        if(t==0||t==3||t==5||t==7||t==9||t==12||t==16||t==21||t==31||t==50||t==73)pic=1000+stage*100+t;
    }
}