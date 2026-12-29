package com.daffatheone.daffas_arsenal;

import com.daffatheone.creative_tab_hope.DaffasArsenalItemRegistry;
import com.daffatheone.creative_tab_hope.DaffasArsenalTabRegistry;
import com.tacz.guns.api.resource.ResourceManager;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod("daffas_arsenal")
public class DaffasArsenalGuns {
   public static final String MOD_ID = "daffas_arsenal";
   public static final Logger LOGGER = LogManager.getLogger("daffas_arsenal");
   public static final String DEFAULT_GUN_PACK_NAME = "daffas_arsenal_guns";

   public DaffasArsenalGuns() {
      IEventBus modEventBus = (IEventBus)Bus.MOD.bus().get();
      DaffasArsenalTabRegistry.CREATIVE_MODE_TABS.register(modEventBus);
      DaffasArsenalItemRegistry.ITEMS.register(modEventBus);
      registerDefaultExtraGunPack();
   }

   private static void registerDefaultExtraGunPack() {
      String jarDefaultPackPath = "/addon/daffas";
      ResourceManager.registerExportResource(DaffasArsenalGuns.class, jarDefaultPackPath);
      LOGGER.info("Registered default gun pack: {} at {}", "daffas_arsenal_guns", jarDefaultPackPath);
   }
}
