package com.flpv.client.pvd;

import com.flpv.client.gui.reforger.ReforgerInventoryScreen;
import com.flpv.client.hud.FLPVRecruitPathHud;
import com.flpv.client.hud.FLPVTab;
import com.flpv.client.hud.HudState;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.flpv.client.ui.UiFont;
import com.flpv.economy.FLPVShiftModes;
import com.flpv.pvd.PvdCargo;
import com.mojang.blaze3d.platform.Window;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class YardClient {
   private static final String STORE = "yard";
   private static final String CRATE = "crate";
   private static YardClient.Yard yard;
   private static int mode;
   private static int done;
   private static int quota = 10;
   private static int state;
   private static PvdCargo kind = PvdCargo.AMMO;
   private static Vec3 lies = Vec3.ZERO;
   private static long takenAt;
   private static long marksAt;

   private YardClient() {
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         mode = var1.readByte();
         done = var1.readVarInt();
         quota = Math.max(1, var1.readVarInt());
      } else if (var0 == 2) {
         yard = var1.readBoolean()
            ? new YardClient.Yard(
               var1.readUtf(80),
               new Vec3(var1.readDouble(), var1.readDouble(), var1.readDouble()),
               var1.readVarInt(),
               var1.readVarInt(),
               Math.max(1, var1.readVarInt())
            )
            : null;
         marks();
      } else if (var0 == 3) {
         state = var1.readByte();
         if (state != 0) {
            kind = PvdCargo.of(var1.readByte());
            lies = new Vec3(var1.readDouble(), var1.readDouble(), var1.readDouble());
            takenAt = System.currentTimeMillis() + var1.readVarInt() * 1000L;
         }

         marks();
      }
   }

   private static void marks() {
      if (state == 1 && yard != null) {
         PvdMarks.set("yard", yard.at, 6.0, kind.colour, "Склад ящиков", kind.crate);
      } else {
         PvdMarks.clear("yard");
      }

      if (state == 2) {
         PvdMarks.set(
            "crate",
            lies,
            0.0,
            kind.colour,
            "Твой ящик",
            "через " + Math.max(1L, (takenAt - System.currentTimeMillis() + 59000L) / 60000L) + " мин его заберут"
         );
      } else {
         PvdMarks.clear("crate");
      }
   }

   public static YardClient.Yard yard() {
      return yard;
   }

   public static PvdCargo goal() {
      return FLPVShiftModes.cargo(mode);
   }

   public static int done() {
      return Math.min(done, quota);
   }

   public static int quota() {
      return quota;
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut var0) {
      yard = null;
      done = 0;
      mode = 0;
      state = 0;
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onRenderGui(Post var0) {
      if (state != 0) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player != null && var1.level != null) {
            long var2 = System.currentTimeMillis();
            if (state == 2 && var2 - marksAt > 10000L) {
               marksAt = var2;
               marks();
            }

            if (state == 1
               && yard != null
               && !var1.options.hideGui
               && !FLPVRecruitPathHud.hidden()
               && !FLPVTab.open()
               && !(var1.screen instanceof ReforgerInventoryScreen)) {
               Window var4 = var1.getWindow();
               float var5 = Math.max(2.0F, (float)Math.round(var4.getHeight() / 440.0F));
               int var6 = Math.max(1, Math.round(var4.getWidth() / var5));
               int var7 = Math.max(1, Math.round(var4.getHeight() / var5));
               float var8 = FLPVRecruitPathHud.bottom() > 0.0F ? FLPVRecruitPathHud.bottom() + 8.0F : Math.max(34.0F, var7 * 0.09F);
               HudState.clean();
               UiFont.enter();
               FLPVPixelCanvas var9 = FLPVPixelCanvas.anchored(var0.getGuiGraphics(), 0, 0, var6, var7, var5);
               var9.begin();

               try {
                  shadow(var9, (kind.crate + " готов").toUpperCase(Locale.ROOT), 8.0F, var8, 14.0F, 11.0F, -1);
                  shadow(var9, "Отнеси на склад завода", 8.0F, var8 + 15.0F, 10.0F, 8.0F, -998837);
               } finally {
                  var9.end();
                  UiFont.exit();
               }
            }
         }
      }
   }

   private static void shadow(FLPVPixelCanvas var0, String var1, float var2, float var3, float var4, float var5, int var6) {
      var0.alpha = 0.85F;
      var0.text(var1, var2 + 0.9F, var3 + 0.9F, 260.0F, var4, FLPVPixelCanvas.Align.LEFT, var5, -16777216);
      var0.alpha = 1.0F;
      var0.text(var1, var2, var3, 260.0F, var4, FLPVPixelCanvas.Align.LEFT, var5, var6);
   }

   public record Yard(String dim, Vec3 at, int ammo, int supply, int capacity) {
      public int stock(PvdCargo var1) {
         return var1 == PvdCargo.AMMO ? this.ammo : (var1 == PvdCargo.SUPPLY ? this.supply : 0);
      }
   }
}
