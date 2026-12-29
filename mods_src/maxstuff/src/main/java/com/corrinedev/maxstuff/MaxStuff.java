package com.corrinedev.maxstuff;

import com.mojang.logging.LogUtils;
import com.tacz.guns.api.resource.ResourceManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod("maxstuff")
public class MaxStuff {
   public static final String MODID = "maxstuff";
   public static final Logger LOGGER = LogUtils.getLogger();

   public MaxStuff() {
      IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
      MinecraftForge.EVENT_BUS.register(this);
      registerGunPack();
   }

   public static void registerGunPack() {
      String jarDefaultPackPath = String.format("/assets/%s/gunpack/%s", "maxstuff", "maxstuff");
      ResourceManager.registerExportResource(MaxStuff.class, jarDefaultPackPath);
   }
}
