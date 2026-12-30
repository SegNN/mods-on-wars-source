package ivf.forge.vehicle;
import java.util.ArrayList;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.level.ExplosionEvent;
public final class MineTrial {
    public static volatile ivf.physics.math.Vec3 explosion;
    public static void trigger(HumveeEntity h){
        var level=h.level();var car=h.rig().car();
        var wheel=car.wheels().stream().filter(w->car.attached(w)&&w.definition().id().equals("right-front")).findFirst().orElseThrow();
        var at=VehicleWorld.get(level).physics().state(wheel.body()).position().add(new ivf.physics.math.Vec3(0,-.456,0));
        var charge=new com.flpv.explosives.entity.Tm62MEntity(level,at.x(),at.y(),at.z(),null);
        if(!level.addFreshEntity(charge))throw new IllegalStateException("FLPV spawn");
        charge.detonate();
        explosion=at;
    }
    public static void detonate(HumveeEntity h,boolean render){
        var level=h.level();var car=h.rig().car();
        var wheel=car.wheels().stream().filter(w->car.attached(w)&&w.definition().id().equals("right-front")).findFirst().orElseThrow();
        var at=VehicleWorld.get(level).physics().state(wheel.body()).position().add(new ivf.physics.math.Vec3(0,-.38,0));
        ArrayList<Entity> targets=new ArrayList<>();targets.add(h);
        Explosion ex=new Explosion(level,null,at.x(),at.y(),at.z(),3.0f,false,Explosion.BlockInteraction.KEEP);
        MineBlast.detonate(new ExplosionEvent.Detonate(level,ex,targets),at,7.5);
        if(render)explosion=at;
    }
}
