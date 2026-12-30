package probe;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.physics.math.Vec3;
import net.minecraft.client.Minecraft;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
public final class TrackTrial {
    static boolean done;
    static String point(Vec3 v){
        return String.format(Locale.ROOT,"%.3f,%.3f,%.3f",v.x(),v.y(),v.z());
    }
    static void report(Minecraft mc,int n){
        if(done||n<629||n>632||mc.level==null)return;
        try{
            for(var entity:mc.level.entitiesForRendering())if(entity instanceof Bmp2Entity b&&b.getX()<-35){
                var rig=b.rig();
                var f=b.assembly().binding().renderFrame(mc.getFrameTime()).snapshot();
                var root=f.bodies().get(rig.hull().id());
                var g=b.spec().gear();
                Smoke.LOG.info("BENCH CLIENT CHAIN={} light={} links={} roll={} track={} half={} thickness={} pitch={} body={} pose={}",
                    b.chain(),rig.lightweight(),rig.shoes().size(),g.rollerX(),g.trackX(),g.shoeHalfWidth(),g.shoeHalfThickness(),g.pitch(),b.position(),root.position());
                for(var pad:rig.shoes()){
                    var s=f.bodies().get(pad.body().id());
                    if(s!=null)sample("s"+pad.side()+"/"+pad.index(),s.position(),s.rotation().rotate(Vec3.Y));
                }
                if(rig.lightweight())for(int k=0;k<2;k++)for(int j=0;j<rig.tread().links();j++){
                    var t=rig.tread().pose(f,k,j);sample("q"+k+"/"+j,root.worldPoint(t.position()),root.rotation().multiply(t.rotation()).rotate(Vec3.Y));
                }
                for(var r:rig.rollers()){
                    var s=f.bodies().get(r.body().id());if(s!=null)sample("r"+r.side()+"/"+r.index(),s.position(),s.rotation().rotate(Vec3.Y));
                }
                done=true;
            }
        }catch(Throwable failure){Smoke.LOG.error("BENCH CLIENT TRACK FAIL",failure);done=true;}
    }
    static void sample(String name,Vec3 v,Vec3 y){
        if(v.x()>-45.5&&v.x()<-41&&v.z()<-24.5&&v.y()<-59.05)Smoke.LOG.info("BENCH PAD {} {} dir={}",name,point(v),point(y));
    }
}