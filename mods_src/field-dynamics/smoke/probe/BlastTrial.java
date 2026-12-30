package probe;
import com.fullfud.fullfud.client.particle.DroneParticleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import java.util.*;
import ru.front.field.FieldDynamics;
public final class BlastTrial {
    static long start,trace;
    static int peak,shots,frames,baseline;
    static boolean bad,enabled,finished;
    static final List<Long> timings=new ArrayList<>();
    static void frame(){
        long now=System.nanoTime();
        if(enabled){
            if(trace>0)timings.add(now-trace);
            trace=now;frames++;
        }
    }
    public static void inventory(Minecraft mc,int time){
        try{
            var f=DroneParticleManager.class.getDeclaredField("PARTICLES");f.setAccessible(true);
            var active=(java.util.List<?>)f.get(null);
            var classes=new TreeMap<Integer,Integer>();
            StringBuilder sample=new StringBuilder();
            var it=active.iterator();
            double maxZ=-99;int maxKind=-1;
            while(it.hasNext()){
                var p=it.next();
                Class<?> c=p.getClass();
                var kind=c.getDeclaredField("fieldMaterial");kind.setAccessible(true);
                var zField=c.getDeclaredField("z");zField.setAccessible(true);
                double z=((Number)zField.get(p)).doubleValue();
                if(z>maxZ){maxZ=z;maxKind=kind.getInt(p);}
                if(Boolean.getBoolean("field.iso")&&time>=280&&(time>=310||kind.getInt(p)==5))it.remove();
                if(classes.merge(kind.getInt(p),1,Integer::sum)==1){
                    sample.append(" kind=").append(kind.getInt(p));
                    for(String prop:new String[]{"x","y","z","age","maxAge"}){
                        var t=c.getDeclaredField(prop);t.setAccessible(true);sample.append(' ').append(Math.round(((Number)t.get(p)).doubleValue()*10)/10.0);
                    }
                }
            }
            if(Boolean.getBoolean("field.iso")&&time>=247)Smoke.LOG.info("BENCH ISO {} maxZ={} kind={} left={}",time,maxZ,maxKind,active.size());
            Smoke.LOG.info("BENCH LAYERS {} {} {}",time,classes,sample);
            var d=ivf.forge.client.particle.VehicleParticleClient.diagnostics();
            var counts=new java.util.TreeMap<>(d.emitted());counts.values().removeIf(t->t==0L);
            Smoke.LOG.info("BENCH NATIVE {} live={} {}",time,d.live(),counts);
            for(var e:mc.level.entitiesForRendering())if(e instanceof ivf.forge.vehicle.Bmp2Entity b)
                Smoke.LOG.info("BENCH HULL {} {} x={} z={} mask={} run={} fx={}",time,b.getId(),b.getX(),b.getZ(),b.damageMask(),b.running(),b.fx());
        }catch(Exception e){Smoke.LOG.info("BENCH layer failed",e);}
        Map<String,Integer> byClass=new TreeMap<>();
        try{
            for(var f:mc.particleEngine.getClass().getDeclaredFields()){
                if(!Map.class.isAssignableFrom(f.getType())||java.lang.reflect.Modifier.isStatic(f.getModifiers()))continue;
                if(!f.trySetAccessible())continue;
                if(f.get(mc.particleEngine) instanceof Map<?,?> m)for(var v:m.values()){
                    if(v instanceof Queue<?> q)for(var a:q)if(a instanceof Particle p){
                        String name=p.getClass().getSimpleName();
                        int cnt=byClass.merge(name,1,Integer::sum);
                        if((time==1||time==5)&&cnt<=2&&(name.equals("TerrainParticle")||name.equals("SourceParticle"))){
                            Smoke.LOG.info("BENCH TRACE {} {}",name,p.toString());
                            for(var field:p.getClass().getDeclaredFields())if(field.trySetAccessible()&&field.get(p) instanceof net.minecraft.core.BlockPos at)
                                Smoke.LOG.info("BENCH TRACE block {} {}",at,mc.level.getBlockState(at));
                        }
                    }
                }
            }
        }catch(Exception e){Smoke.LOG.info("BENCH FX inventory unavailable");}
        Smoke.LOG.info("BENCH FX {} live={} regular={}",time,DroneParticleManager.fieldCount(),byClass);
    }
    static void test(Minecraft mc,int n,int time){
        if(bad||finished)return;
        try{
            if(time==1||time==5||time==9||time==18||time==41||time==100||time==194||time==318)inventory(mc,time);
            if(n<965)return;
            if(n<992){baseline=Math.max(baseline,mc.getFps());return;}
            if(start==0){start=System.nanoTime();enabled=true;}
            if(n>=992+shots*3&&shots<18){
                double x=-6+2.45*(shots%6),y=-59.88+(shots%7==6?5.8:0),z=-56.5-2*(shots/6);
                ivf.forge.client.particle.BlastClient.api(x,y,z,shots%4==0?25:10,shots%5==1?"fuel":"he",shots%7==6);
                shots++;
            }
            int cap=FieldDynamics.PARTICLES.get(),active=DroneParticleManager.fieldCount();
            peak=Math.max(peak,active);if(active>cap)throw new IllegalStateException("Effect limit "+active+"/"+cap);
            if(n>=1085){
                enabled=false;finished=true;
                Collections.sort(timings);int count=timings.size();long dt=System.nanoTime()-start;
                Smoke.LOG.info("BENCH FX SERIES shots={} peak={}/{} remaining={} frames={} millis={} fps={} p95ms={} baseline={}",
                    shots,peak,cap,active,frames,dt/1000000,frames*1000000000L/dt,
                    count>2?timings.get((int)(count*.95))/1000000.0:0,baseline);
            }
        }catch(Exception e){bad=true;Smoke.LOG.error("BENCH FX FAILED",e);}
    }
}