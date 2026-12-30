package com.fullfud.fullfud.mixin.compat;

import com.fullfud.fullfud.common.entity.Geran5Entity;
import com.fullfud.fullfud.common.entity.Geran5HitGeometry;
import com.fullfud.fullfud.core.MtsGeranHitBridge;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import mcinterface1201.WrapperEntity;
import minecrafttransportsimulator.baseclasses.BoundingBox;
import minecrafttransportsimulator.baseclasses.Damage;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.mcinterface.IWrapperEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"mcinterface1201.WrapperWorld"},
   remap = false
)
public abstract class MtsGeranWorldHitMixin {
   @Inject(
      method = {"attackEntities"},
      at = {@At("RETURN")},
      cancellable = true,
      require = 1
   )
   private void fullfud$includeGeran(Damage damage, Point3D motion, boolean generateList, CallbackInfoReturnable<List<IWrapperEntity>> ci) {
      Level level = ((MtsWorldAccessor)this).fullfud$getLevel();
      BoundingBox box = damage.box;
      Point3D center = box.globalCenter;
      AABB area = new AABB(
         center.x - box.widthRadius,
         center.y - box.heightRadius,
         center.z - box.depthRadius,
         center.x + box.widthRadius,
         center.y + box.heightRadius,
         center.z + box.depthRadius
      );
      Vec3 start = MtsGeranHitBridge.vector(center);
      Vec3 end = motion == null ? start : start.add(MtsGeranHitBridge.vector(motion));
      if (motion != null) {
         area = area.expandTowards(motion.x, motion.y, motion.z).inflate(Geran5HitGeometry.MTS_QUERY_PADDING);
      }

      List<IWrapperEntity> hits = generateList ? new ArrayList<>((Collection<? extends IWrapperEntity>)ci.getReturnValue()) : null;
      List<Geran5Entity> candidates = new ArrayList<>(level.getEntitiesOfClass(Geran5Entity.class, area));
      candidates.addAll(MtsGeranHitBridge.ghostCandidates(level, area));

      for (Geran5Entity geran : candidates) {
         if (geran.isAlive() && (motion == null || Geran5HitGeometry.clipMts(geran, start, end) != null)) {
            WrapperEntity wrapper = WrapperEntity.getWrapperFor(geran);
            if (generateList) {
               hits.add(wrapper);
            } else {
               wrapper.attack(damage);
            }
         }
      }

      if (generateList) {
         ci.setReturnValue(hits);
      }
   }
}
