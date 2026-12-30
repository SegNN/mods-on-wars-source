package com.flpv.inbound.client;

import com.flpv.inbound.client.aim.Designator;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.client.settings.KeyConflictContext;

public final class Keys {
   public static final String CATEGORY = "key.categories.inbound";
   private static final IKeyConflictContext SCOPING = new IKeyConflictContext() {
      public boolean isActive() {
         return Designator.isScoping();
      }

      public boolean conflicts(IKeyConflictContext var1) {
         return var1 == this;
      }
   };
   public static final KeyMapping FIRE = new KeyMapping("key.inbound.fire", SCOPING, Type.MOUSE, 0, "key.categories.inbound");
   public static final KeyMapping CAMERA = new KeyMapping("key.inbound.camera", KeyConflictContext.IN_GAME, Type.KEYSYM, 78, "key.categories.inbound");
   public static final KeyMapping SECOND_KEY = new KeyMapping("key.inbound.second_key", KeyConflictContext.IN_GAME, Type.KEYSYM, 46, "key.categories.inbound");

   private Keys() {
   }
}
