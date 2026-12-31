package ivf.forge.aircraft.airfield.client;

import ivf.aircraft.weapons.HeatSource;
import ivf.forge.aircraft.airfield.AirfieldWeather;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.frame.client.AircraftClient;
import ivf.forge.client.SurfaceClimate;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.humvee.GlassWindows;
import ivf.humvee.light.Lamp;
import ivf.humvee.light.LampLayout;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.render.scene.RenderAssembly;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.slf4j.LoggerFactory;
import static ivf.forge.client.SurfaceClimate.sat;

/** Only client-side visual state. No world edits, packets or vehicle handling changes. */
public final class VehicleWeather {
    record Snapshot(Entity entity, BodyState root, RenderAssembly.Frame frame, List<RenderAssembly.Draw> draws,
                    SurfaceClimate climate, double distance, double interpolation) {}
    record Spot(Vec3 point, double radius, double power) {}
    private static final class State {
        final SurfaceClimate climate=new SurfaceClimate();
        double last=-1, speed;
    }
    private static final Map<Entity,State> states=new WeakHashMap<>();
    private static final Map<Entity,Snapshot> visible=new IdentityHashMap<>();
    private static final Matrix4f vp=new Matrix4f();
    private static boolean failed;
    private static Vec3 eye;
    private static float partial;
    private static final boolean OFF=Boolean.getBoolean("ivf.weather.off");
    private static final boolean TRACE=Boolean.getBoolean("ivf.weather.trace");
    private static final String PREVIEW=System.getProperty("ivf.weather.preview","");
    private static long traceAt, previewStart;
    private static String preview() {
        if(!"cycle".equals(PREVIEW))return PREVIEW;
        if(previewStart==0) previewStart=System.nanoTime();
        long seconds=(System.nanoTime()-previewStart)/1000000000L;
        return seconds<24?"rain":seconds<75?"snow":"";
    }
    private static void fail(RuntimeException ex) {
        failed=true;
        visible.clear();
        LoggerFactory.getLogger("ivf").error("IVF surface weather disabled until world reload",ex);
    }
    public static boolean replacement(Entity e) {
        return !OFF && !failed && visible.containsKey(e) && Double.isNaN(CockpitRain.forcedRain)
            && Double.isNaN(CockpitRain.forcedSnow) && Double.isNaN(CockpitRain.forcedSettled);
    }
    public static void collect(Entity e, RenderAssembly.Frame frame,List<RenderAssembly.Draw> draws,float fraction,Vec3 camera) {
        if(OFF || failed || Minecraft.getInstance().player==null || !(e instanceof HumveeEntity || e instanceof AircraftEntity || e instanceof Bmp2Entity)) return;
        try {
            double dist=e.distanceToSqr(camera.x(),camera.y(),camera.z());
            if(dist>48*48 || draws.isEmpty())return;
            String id=e instanceof HumveeEntity car?car.rig().car().chassis().id():
                e instanceof AircraftEntity plane?plane.assembly().binding().root().id():((Bmp2Entity)e).assembly().binding().root().id();
            BodyState root=frame.snapshot().bodies().get(id);
            if(root==null)return;
            State state=states.computeIfAbsent(e,k->new State());
            double time=e.level().getGameTime()+fraction;
            if(state.last<0 || time-state.last>=0.95 || time<state.last) {
                double dt=state.last<0?0.05:Math.max(0,Math.min(3,(time-state.last)/20));
                update(e,state,root,dt);
                state.last=time;
            }
            visible.put(e,new Snapshot(e,root,frame,draws,state.climate,dist,Math.max(0,(time-state.last)/20)));
        } catch(RuntimeException ex) { fail(ex); }
    }

    private static void update(Entity e,State s,BodyState root,double dt) {
        var world=e.level();
        var pos=BlockPos.containing(e.getX(),e.getY()+Math.max(1,e.getBbHeight()*0.8),e.getZ());
        Biome biome=world.getBiome(pos).value();
        var kind=biome.getPrecipitationAt(pos);
        double t=(biome.getBaseTemperature()-0.15)*24-Math.max(0,pos.getY()-80)*0.065;
        if(kind==Biome.Precipitation.SNOW)t=Math.min(-0.25,t);
        else if(kind==Biome.Precipitation.RAIN)t=Math.max(0.35,t);
        double amount=kind==Biome.Precipitation.NONE || !world.canSeeSky(pos) ||
            world.getHeight(Heightmap.Types.MOTION_BLOCKING,pos.getX(),pos.getZ())>pos.getY()?0:
            world.getRainLevel(1)*(1+0.55*world.getThunderLevel(1));
        double rain=amount*sat(0.45+t*0.4), snow=amount-rain;
        Vec3 wind=AirfieldWeather.windAt(world,pos.getX(),pos.getY(),pos.getZ()).vector();
        Vec3 velocity=root.linearVelocity();
        double engine=0,brake=0;
        boolean lit=false,closed=true;
        if(e instanceof HumveeEntity car) {
            engine=car.rig().engine().running()?1:0;
            brake=car.rig().input().brake()*sat(velocity.length()/8);
            lit=car.lightMode().on();
            var windows=GlassWindows.of(car.variant());
            closed=!windows.isEmpty() && windows.stream().noneMatch(w->car.damageState().glass().out(w.index()));
        } else if(e instanceof AircraftEntity plane) {
            var spec=CockpitGlazing.spec(plane);
            velocity=CockpitWeather.velocity(plane).multiply(spec==null?1:spec.airspeedScale());
            List<HeatSource> sources=new ArrayList<>();
            plane.heat(sources);
            for(HeatSource h:sources) engine=Math.max(engine,sat(h.intensity()*1.25));
            closed=CockpitWeather.closed(plane);
            lit=engine>0.15;
        } else if(e instanceof Bmp2Entity tracked) engine=tracked.running()?1:0;
        if(dt>0 && (!(e instanceof AircraftEntity a) || a.standsOnWheels()))
            brake=Math.max(brake,sat((s.speed-velocity.length())/(dt*6))*sat(s.speed/5));
        s.speed=velocity.length();
        if(preview().equals("rain")) { t=9; rain=1; snow=0; }
        if(preview().equals("snow")) { t=-6; snow=1; rain=0; }
        var inv=root.rotation().conjugate();
        int steps=Math.max(1,(int)Math.ceil(dt/0.1));
        for(int i=0;i<steps;i++) s.climate.step(dt/steps,t,rain,snow,inv.rotate(wind.subtract(velocity)),
            inv.rotate(Vec3.Y),engine,brake,lit,e.isVehicle(),closed,s.speed);
    }

    static List<Spot> heat(Snapshot s) {
        List<Spot> zones=new ArrayList<>();
        var c=s.climate;
        var inv=s.root.rotation().conjugate();
        if(s.entity instanceof HumveeEntity car) {
            Vec3 engine=car.variant().enginePoint();
            zones.add(new Spot(engine,1.08,c.motor));
            double tail=Double.POSITIVE_INFINITY;
            for(var wheel:car.rig().car().wheels()) {
                var body=s.frame.snapshot().bodies().get(wheel.body().id());
                if(body==null) continue;
                Vec3 wheelPos=inv.rotate(body.position().subtract(s.root.position()));
                zones.add(new Spot(wheelPos,0.68,c.brakes));
                tail=Math.min(tail,wheelPos.z());
            }
            if(Double.isFinite(tail)) zones.add(new Spot(new Vec3(-0.55,0.38,tail-0.64),0.48,c.motor));
            for(Lamp lamp:LampLayout.lamps(car.variant())) {
                if(lamp.kind()==Lamp.Kind.HEAD || lamp.kind()==Lamp.Kind.TAIL)
                    zones.add(new Spot(lamp.center(),lamp.kind()==Lamp.Kind.HEAD?0.36:0.21,c.lamps*0.78));
            }
        } else if(s.entity instanceof AircraftEntity plane) {
            List<HeatSource> sources=new ArrayList<>();
            plane.heat(sources);
            for(var h:sources) if(h.intensity()>0.012 || h.axis()!=null)
                zones.add(new Spot(inv.rotate(h.position().subtract(s.root.position())),1.42,
                    Math.min(c.motor,0.28+h.intensity())));
        } else if(s.entity instanceof Bmp2Entity tracked) zones.add(new Spot(tracked.enginePoint(),1.18,c.motor));
        return zones;
    }
    static Vec3 cabin(Entity e) {
        if(e instanceof HumveeEntity car && !car.variant().seats().isEmpty())
            return car.variant().seats().get(0).add(Vec3.Y.multiply(0.52));
        if(e instanceof AircraftEntity a && CockpitGlazing.spec(a)!=null) return CockpitGlazing.spec(a).eye();
        return new Vec3(0,1.25,0);
    }
    static void glass(Snapshot s) {
        if(s.entity instanceof HumveeEntity car) {
            for(var w:GlassWindows.of(car.variant())) {
                if(car.damageState().glass().out(w.index()))continue;
                BodyState body=s.root;
                Vec3 pivot=Vec3.ZERO;
                for(var door:car.rig().doors()) if(door.spec().mesh().equals(w.part())) {
                    body=s.frame.snapshot().bodies().get(door.body().id());
                    pivot=door.spec().pivot();
                    break;
                }
                if(body!=null) WeatherPass.window(w,body,pivot,WeatherPass.hasWipers(w));
            }
        } else if(s.entity instanceof AircraftEntity plane) {
            var glazing=CockpitGlazing.of(plane);
            if(glazing==null)return;
            for(var pane:glazing.panes) {
                var pose=pane.object==null?null:AircraftClient.pose(plane,pane.object);
                if(pose==null || pose.visible()) WeatherPass.pane(pane,s.root,pose);
            }
        }
    }

    static void stage(RenderLevelStageEvent event) {
        if(OFF || failed || visible.isEmpty())return;
        if(event.getStage()==RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            vp.set(event.getProjectionMatrix()).mul(event.getPoseStack().last().pose());
            var p=event.getCamera().getPosition();
            eye=new Vec3(p.x,p.y,p.z);
            partial=event.getPartialTick();
        } else if(event.getStage()==RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            try {
                var mc=Minecraft.getInstance();
                if(eye==null || mc.level==null)return;
                List<Snapshot> batch=visible.values().stream().filter(s->(s.climate.visible() || s.entity instanceof HumveeEntity && s.distance<=24*24) && s.entity.level()==mc.level)
                    .sorted(Comparator.comparingDouble(Snapshot::distance)).limit(10).toList();
                if(!batch.isEmpty()) WeatherPass.render(batch,eye,vp,partial);
                if(TRACE && System.nanoTime()>traceAt) {
                    traceAt=System.nanoTime()+5000000000L;
                    LoggerFactory.getLogger("ivf").info("IVF weather visible={} active={} preview={} vertices={}",visible.size(),batch.size(),preview(),WeatherPass.vertices);
                }
            } catch(RuntimeException ex) { fail(ex); }
            finally { visible.clear();eye=null; }
        }
    }
    static void clear() {
        states.clear(); visible.clear(); failed=false; eye=null;
        if(com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread()) WeatherPass.release();
        else com.mojang.blaze3d.systems.RenderSystem.recordRenderCall(WeatherPass::release);
    }
}
