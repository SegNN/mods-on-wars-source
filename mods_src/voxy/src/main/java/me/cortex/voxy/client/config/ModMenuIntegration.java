package me.cortex.voxy.client.config;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import java.lang.reflect.Field;
import me.cortex.voxy.client.mixin.sodium.AccessorSodiumOptionsGUI;
import me.cortex.voxy.common.Logger;
import me.cortex.voxy.commonImpl.VoxyCommon;
import me.jellysquid.mods.sodium.client.SodiumClientMod;
import me.jellysquid.mods.sodium.client.gui.SodiumOptionsGUI;
import me.jellysquid.mods.sodium.client.gui.screen.ConfigCorruptedScreen;
import net.minecraft.client.gui.screens.Screen;

public class ModMenuIntegration implements ModMenuApi {
   public ConfigScreenFactory<?> getModConfigScreenFactory() {
      return parent -> {
         if (VoxyCommon.isAvailable()) {
            Screen screen = (Screen)(SodiumClientMod.options().isReadOnly()
               ? new ConfigCorruptedScreen(parent, AccessorSodiumOptionsGUI::newScreen)
               : AccessorSodiumOptionsGUI.newScreen(parent));

            try {
               Field field = SodiumOptionsGUI.class.getDeclaredField("currentPage");
               field.setAccessible(true);
               field.set(screen, VoxyConfigScreenPages.voxyOptionPage);
               field.setAccessible(false);
            } catch (Exception var3) {
               Logger.error("Failed to set the current page to voxy", var3);
            }

            return screen;
         } else {
            return null;
         }
      };
   }
}
