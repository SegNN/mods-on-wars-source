package com.flpv.client.kpk;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.IKeyConflictContext;

public final class TabletKeys {
   private static final IKeyConflictContext IN_TABLET = new IKeyConflictContext() {
      public boolean isActive() {
         return Minecraft.getInstance().screen instanceof TabletScreen;
      }

      public boolean conflicts(IKeyConflictContext var1) {
         return var1 == this;
      }
   };
   public static final KeyMapping BACK = key("back", 259);
   public static final KeyMapping CENTER = key("map_center", 32);
   public static final KeyMapping INFO = key("map_info", 73);
   public static final KeyMapping ZOOM_IN = key("map_zoom_in", 61);
   public static final KeyMapping ZOOM_OUT = key("map_zoom_out", 45);

   private TabletKeys() {
   }

   private static KeyMapping key(String var0, int var1) {
      return new KeyMapping("key.flpv.kpk_" + var0, IN_TABLET, Type.KEYSYM, var1, "key.categories.flpv");
   }

   static void register(RegisterKeyMappingsEvent var0) {
      var0.register(BACK);
      var0.register(CENTER);
      var0.register(INFO);
      var0.register(ZOOM_IN);
      var0.register(ZOOM_OUT);
   }

   public static boolean matches(KeyMapping var0, int var1, int var2) {
      return var0.isActiveAndMatches(InputConstants.getKey(var1, var2));
   }

   public static boolean matchesAnywhere(KeyMapping var0, int var1, int var2) {
      return var0.matches(var1, var2);
   }
}
