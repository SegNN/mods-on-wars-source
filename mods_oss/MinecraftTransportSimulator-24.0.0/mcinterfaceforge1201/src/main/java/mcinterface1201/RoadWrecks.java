package mcinterface1201;

import java.util.ArrayList;
import java.util.WeakHashMap;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.entities.instances.PartGroundDevice;
import minecrafttransportsimulator.mcinterface.AWrapperWorld;
import minecrafttransportsimulator.systems.ConfigSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Server-side mechanical failures and short-lived visual scrap. A destroyed wheel never becomes an ItemEntity. */
@Mod.EventBusSubscriber(modid="mts")
public final class RoadWrecks {
    private static final String DEBRIS="mts_scrap";
    private static final WeakHashMap<Display.ItemDisplay,Vec3> pieces=new WeakHashMap<>();

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void detonate(ExplosionEvent.Detonate event) {
        if(!(event.getLevel() instanceof ServerLevel level) || !ConfigSystem.settings.damage.vehicleDestruction.value)return;
        Vec3 center=event.getExplosion().getPosition();
        Point3D point=new Point3D(center.x,center.y,center.z);
        for (var entity:new ArrayList<>(event.getAffectedEntities())) {
            if (!(entity instanceof BuilderEntityExisting builder) || !(builder.entity instanceof EntityVehicleF_Physics car)
                    || car.ignoreExplosiveDamage() || !car.isValid || car.definition.motorized.isAircraft)continue;
            double distance=3.45;
            PartGroundDevice nearest=null;
            for(var part:car.allParts) {
                if(!(part instanceof PartGroundDevice wheel) || wheel.isFake() || !wheel.isValid || wheel.isPermanent || wheel.isSpare ||
                        !wheel.parts.isEmpty() || !(wheel.definition.ground.isWheel||wheel.definition.ground.isTread))continue;
                double d=wheel.position.distanceTo(point);
                if(d<distance) {distance=d;nearest=wheel;}
            }
            if(nearest==null)continue;
            Vec3 pos=new Vec3(nearest.position.x,nearest.position.y,nearest.position.z);
            var obstacle=level.clip(new ClipContext(center,pos,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,entity));
            if(obstacle.getType()!=HitResult.Type.MISS && obstacle.getLocation().distanceToSqr(center)>.20)continue;
            double proximity=1-distance/3.45;
            double chance=Math.min(.96,.04+.85*proximity+.018*car.roadHits.currentValue+Math.min(.12,car.velocity*.12));
            if(level.random.nextDouble()>chance)continue;
            if(!(nearest.getStack() instanceof WrapperItemStack stack) || stack.stack.isEmpty())continue;
            CompoundTag tag=new CompoundTag();
            tag.put("item",stack.stack.copy().save(new CompoundTag()));
            tag.putString("item_display","fixed");
            tag.putBoolean("Invulnerable",true);
            tag.putBoolean("NoGravity",true);
            tag.putInt("interpolation_duration",1);
            tag.putInt("start_interpolation",0);
            var wreck=new Display.ItemDisplay(EntityType.ITEM_DISPLAY,level);
            wreck.load(tag);
            wreck.addTag(DEBRIS);
            wreck.setPos(pos.x,pos.y+.17,pos.z);
            Vec3 outward=new Vec3(pos.x-car.position.x,0,pos.z-car.position.z).normalize();
            Vec3 away=new Vec3(pos.x-center.x,0,pos.z-center.z);
            Vec3 speed=away.add(outward.scale(.9)).normalize().scale(.115+.16*proximity)
                    .add(car.motion.x*.23,.18+.13*proximity,car.motion.z*.23);
            if (pieces.size()>=48 || !level.addFreshEntity(wreck))continue;
            pieces.put(wreck,speed);
            nearest.entityOn.removePart(nearest,true,true);
            car.roadWear.setTo(Math.min(120,car.roadWear.currentValue+40+65*proximity),true);
            if(car.roadWear.currentValue>=100)car.roadFault.setTo(1,true);
        }
    }

    @SubscribeEvent public static void load(EntityJoinLevelEvent event) {
        if(!event.getLevel().isClientSide() && event.loadedFromDisk() && event.getEntity() instanceof Display.ItemDisplay display
                && display.getTags().contains(DEBRIS)) event.setCanceled(true);
    }

    @SubscribeEvent public static void tick(TickEvent.LevelTickEvent event) {
        if(event.phase!=TickEvent.Phase.END || event.level.isClientSide)return;
        var iterator=pieces.entrySet().iterator();
        while(iterator.hasNext()){
            var pair=iterator.next();
            var d=pair.getKey();
            if(d.level()!=event.level)continue;
            if(d.isRemoved() || d.tickCount>600){d.discard();iterator.remove();continue;}
            Vec3 v=pair.getValue();
            if(v==Vec3.ZERO)continue;
            Vec3 from=d.position(),to=from.add(v);
            var hit=event.level.clip(new ClipContext(from,to,ClipContext.Block.COLLIDER,ClipContext.Fluid.ANY,d));
            if(hit.getType()==HitResult.Type.BLOCK){
                Vec3 n=Vec3.atLowerCornerOf(hit.getDirection().getNormal());
                to=hit.getLocation().add(n.scale(.18));
                v=v.subtract(n.scale(1.43*v.dot(n))).scale(.75);
                if(v.length()<.10 && hit.getDirection()==Direction.UP)v=Vec3.ZERO;
            }
            d.setPos(to);
            d.setXRot(d.getXRot()+(float)v.length()*86);
            d.setYRot(d.getYRot()+2.1f);
            pair.setValue(v==Vec3.ZERO?v:v.scale(.988).add(0,-.055,0));
        }
    }
}
