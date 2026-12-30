package com.flpv.client.render;

import com.flpv.data.FLPVStructures;
import software.bernie.geckolib.animatable.stateless.StatelessGeoObject;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class BuildStructureAnimatable implements StatelessGeoObject {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private final String geoPath;
   private final String texturePath;

   public BuildStructureAnimatable(String var1, String var2) {
      this.geoPath = var1;
      this.texturePath = var2;
   }

   public static BuildStructureAnimatable forStructure(FLPVStructures var0) {
      return new BuildStructureAnimatable(var0.geoPath(), var0.texturePath());
   }

   public String geoPath() {
      return this.geoPath;
   }

   public String texturePath() {
      return this.texturePath;
   }

   public void registerControllers(ControllerRegistrar var1) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public double getTick(Object var1) {
      return 0.0;
   }

   public void playAnimation(RawAnimation var1) {
   }

   public void stopAnimation(String var1) {
   }
}
