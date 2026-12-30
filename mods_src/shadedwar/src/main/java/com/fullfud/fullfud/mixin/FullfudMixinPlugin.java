package com.fullfud.fullfud.mixin;

import java.util.List;
import java.util.Set;
import net.minecraftforge.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class FullfudMixinPlugin implements IMixinConfigPlugin {
   private static final String COMPAT_PACKAGE = "com.fullfud.fullfud.mixin.compat.";
   private boolean mtsInstalled;

   public void onLoad(String mixinPackage) {
      LoadingModList mods = LoadingModList.get();
      this.mtsInstalled = mods != null && mods.getModFileById("mts") != null;
   }

   public String getRefMapperConfig() {
      return null;
   }

   public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
      return this.mtsInstalled || !mixinClassName.startsWith("com.fullfud.fullfud.mixin.compat.");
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
