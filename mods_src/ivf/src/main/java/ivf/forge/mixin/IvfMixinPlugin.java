package ivf.forge.mixin;

import java.util.List;
import java.util.Set;
import net.minecraftforge.fml.loading.FMLLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class IvfMixinPlugin implements IMixinConfigPlugin {
   public void onLoad(String mixinPackage) {
   }

   public String getRefMapperConfig() {
      return null;
   }

   public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
      if (mixinClassName.endsWith(".QmpObjFacesMixin") || mixinClassName.endsWith(".MtsAircraftHitsMixin")) {
         return FMLLoader.getLoadingModList().getModFileById("mts") != null;
      } else if (mixinClassName.endsWith(".RebEmitterDamageMixin")) {
         return FMLLoader.getLoadingModList().getModFileById("fullfud") != null;
      } else if (mixinClassName.endsWith(".GameTestSelectionMixin")) {
         return Boolean.getBoolean("forge.gameTestServer");
      } else if (mixinClassName.endsWith(".ClientProbeWindowMixin")) {
         return Boolean.getBoolean("ivf.clientSmoke") || Boolean.getBoolean("ivf.escortFilm") || System.getProperty("ivf.film") != null;
      } else if (mixinClassName.endsWith(".NetLagMixin")) {
         return !System.getProperty("ivf.netLag", "").isBlank()
            || System.getProperty("ivf.emulateServer") != null && !System.getProperty("ivf.emulateServer").equalsIgnoreCase("false");
      } else if (mixinClassName.endsWith(".PerformanceWindowMixin")) {
         return Boolean.getBoolean("ivf.fpsBenchmark")
            || Boolean.getBoolean("ivf.particlePerf")
            || Boolean.getBoolean("ivf.clashBenchmark")
            || Boolean.getBoolean("ivf.wheelOffBenchmark")
            || Boolean.getBoolean("ivf.damageBenchmark");
      } else {
         return !mixinClassName.endsWith(".AudioCaptureLibraryMixin") && !mixinClassName.endsWith(".AudioCaptureEngineMixin")
            ? true
            : System.getProperty("ivf.film") != null
               || Boolean.getBoolean("ivf.acousticsDemo")
               || Boolean.getBoolean("ivf.escortFilm")
               || Boolean.getBoolean("ivf.aircraftWarningSmoke")
               || Boolean.getBoolean("ivf.audioVideo")
               || Boolean.getBoolean("ivf.su25Video")
               || Boolean.getBoolean("ivf.su25AirVideo")
               || Boolean.getBoolean("ivf.ah1zAudioVideo")
               || Boolean.getBoolean("ivf.su25EffectsVideo");
      }
   }

   public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
   }

   public List<String> getMixins() {
      return null;
   }

   public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
   }

   public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
   }
}
