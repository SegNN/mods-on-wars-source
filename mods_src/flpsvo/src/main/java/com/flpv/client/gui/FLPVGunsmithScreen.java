package com.flpv.client.gui;

import com.flpv.client.gui.work.RangeApp;
import com.flpv.client.hud.FLPVRangeHud;
import com.flpv.client.kpk.AppHostScreen;
import com.flpv.client.render.FLPVRangeRender;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;

public final class FLPVGunsmithScreen extends AppHostScreen {
   private static FLPVGunsmithScreen open;

   private FLPVGunsmithScreen(int var1) {
      super(Component.translatable("flpv.gunsmith.title"), var1x -> new RangeApp(var1x, var1));
   }

   private RangeApp range() {
      return (RangeApp)this.app;
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      switch (var0) {
         case 1:
            int var5 = var1.readInt();
            FLPVGunsmithScreen var6 = open != null && open.range().npcId == var5 && Minecraft.getInstance().screen == open ? open : new FLPVGunsmithScreen(var5);
            var6.range().state(var1);
            if (var6 != open) {
               Minecraft.getInstance().setScreen(var6);
               open = var6;
            }
            break;
         case 2:
            RangeApp.compat(var1, open == null ? null : open.range());
            break;
         case 3:
            boolean var2 = var1.readBoolean();
            String var3 = var1.readUtf(160);
            boolean var4 = var1.readBoolean();
            if (open != null) {
               open.range().result(var2, var3, var4);
            }
         case 4:
         default:
            break;
         case 5:
            FLPVRangeRender.receive(var1);
            break;
         case 6:
            FLPVRangeHud.hit(var1);
      }
   }

   @Override
   public void removed() {
      super.removed();
      if (open == this) {
         open = null;
      }
   }
}
