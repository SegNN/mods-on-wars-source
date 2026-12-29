package com.corrinedev.addon;

import com.tacz.guns.api.resource.ResourceManager;
import net.minecraftforge.fml.common.Mod;

@Mod("endlessammo")
public class Gunpack {
   public static final String MODID = "endlessammo";

   public Gunpack() {
      String path = String.format("/addon/%s", "endlessammo");
      ResourceManager.registerExportResource(this.getClass(), path);
   }
}
