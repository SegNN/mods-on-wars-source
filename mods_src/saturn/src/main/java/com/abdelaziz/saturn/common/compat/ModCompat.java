package com.abdelaziz.saturn.common.compat;

import net.minecraftforge.fml.loading.FMLLoader;

public class ModCompat {
   public static final String MIXIN_PATH = "com.abdelaziz.saturn.mixin.";

   public static boolean applyModCompatibilities(String mixinClassName) {
      return FMLLoader.getLoadingModList().getModFileById("memoryleakfix") == null
            || !mixinClassName.startsWith("com.abdelaziz.saturn.mixin.leaks.biome_temperature_cache")
               && !mixinClassName.startsWith("com.abdelaziz.saturn.mixin.leaks.clear_memories")
               && !mixinClassName.startsWith("com.abdelaziz.saturn.mixin.leaks.read_resource")
         ? FMLLoader.getLoadingModList().getModFileById("radium") == null
            || !mixinClassName.startsWith("com.abdelaziz.saturn.mixin.miscellaneous.threading_detector")
               && !mixinClassName.startsWith("com.abdelaziz.saturn.mixin.leaks.biome_temperature_cache")
               && !mixinClassName.startsWith("com.abdelaziz.saturn.mixin.allocations.composter")
         : false;
   }
}
