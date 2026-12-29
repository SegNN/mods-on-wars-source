package com.abdelaziz.saturn.mixin;

import com.abdelaziz.saturn.common.Saturn;
import com.abdelaziz.saturn.common.compat.ModCompat;
import com.abdelaziz.saturn.common.config.ConfigBuilder;
import com.abdelaziz.saturn.common.config.Option;
import com.abdelaziz.saturn.common.config.SaturnOptions;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public class SaturnMixinPlugin implements IMixinConfigPlugin {
   public static final String MIXIN_PATH = "com.abdelaziz.saturn.mixin.";

   public void onLoad(String mixinPackage) {
      ConfigBuilder.build();
   }

   public String getRefMapperConfig() {
      return null;
   }

   public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
      for (Option option : SaturnOptions.getOptions()) {
         if (ConfigBuilder.getFileConfig().get(option.name()).toString().equals("false")
            && mixinClassName.startsWith("com.abdelaziz.saturn.mixin." + option.mixinClassPath())) {
            Saturn.getLogger().debug("Mixin " + mixinClassName + " is disabled by the config!");
            return false;
         }
      }

      return ModCompat.applyModCompatibilities(mixinClassName);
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
