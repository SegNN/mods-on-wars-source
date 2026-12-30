package ivf.forge.client;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import ivf.forge.IvfClientConfig;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class ActionHint {
   private static final int PLATE = 1514783;
   private static final int KEY = 14853967;
   private static final int KEY_TEXT = 1709066;
   private static final int TEXT = 16777215;
   private static final int ROLE = 14275782;
   private static final int OFF = 10132122;
   private static final double REST = 0.07;
   private static final double IN = 0.12;
   private static final double OUT = 0.1;
   private static ActionHint.Line offered;
   private static ActionHint.Line shown;
   private static double rested;
   private static double alpha;
   private static long nanos;

   private ActionHint() {
   }

   public static boolean enabled() {
      return (Boolean)IvfClientConfig.HOVER_HINTS.get() || Boolean.getBoolean("ivf.hoverHints");
   }

   public static void offer(Component action, Component role, boolean enabled) {
      offered = new ActionHint.Line(Component.translatable("hint.ivf.key.use"), action, role, enabled);
   }

   public static void offer(Component key, Component action) {
      offered = new ActionHint.Line(key, action, null, true);
   }

   public static String line() {
      return shown != null && !(alpha <= 0.5) ? shown.text() : null;
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void draw(Post event) {
      ActionHint.Line wanted = offered;
      offered = null;
      long now = Util.getNanos();
      double dt = nanos == 0L ? 0.0 : Math.min(0.1, (now - nanos) * 1.0E-9);
      nanos = now;
      if (wanted != null && shown != null && wanted.text().equals(shown.text())) {
         shown = wanted;
         rested = 0.07;
         alpha = Math.min(1.0, alpha + dt / 0.12);
      } else {
         alpha = Math.max(0.0, alpha - dt / 0.1);
         if (wanted == null) {
            rested = 0.0;
         } else {
            rested += dt;
         }

         if (alpha <= 0.0) {
            shown = null;
            if (wanted != null && rested >= 0.07) {
               shown = wanted;
            }
         }
      }

      if (shown != null && !(alpha <= 0.02)) {
         GuiGraphics g = event.getGuiGraphics();
         Window window = event.getWindow();
         Font font = Minecraft.getInstance().font;
         int pixels = Math.max(1, Math.round(window.getHeight() / 540.0F));
         float scale = (float)(pixels / window.getGuiScale());
         g.pose().pushPose();
         g.pose().translate(window.getGuiScaledWidth() / 2.0F, window.getGuiScaledHeight() / 2.0F, 0.0F);
         g.pose().scale(scale, scale, 1.0F);
         RenderSystem.enableBlend();
         paint(g, font, shown, 14 - (int)Math.round((1.0 - alpha) * 3.0), alpha * alpha * (3.0 - 2.0 * alpha));
         g.pose().popPose();
      }
   }

   private static int fade(int rgb, double alpha) {
      return Math.max(5, (int)Math.round(255.0 * alpha)) << 24 | rgb;
   }

   private static void paint(GuiGraphics g, Font font, ActionHint.Line line, int x, double a) {
      int top = -6;
      int height = 13;
      if (line.enabled()) {
         String key = line.key().getString();
         int w = font.width(key) + 7;
         IvfUi.pixelPanel(g, x, top, w, height, 2, fade(14853967, a));
         g.drawString(font, key, x + 4, top + 3, fade(1709066, a), false);
         x += w + 2;
      }

      String action = line.action().getString() + (line.role() == null ? "" : ":");
      String role = line.role() == null ? "" : line.role().getString();
      int w = font.width(action) + (role.isEmpty() ? 0 : font.width(role) + 4) + 9;
      IvfUi.pixelPanel(g, x, top, w, height, 2, fade(1514783, 0.6 * a));
      g.drawString(font, action, x + 5, top + 3, fade(line.enabled() ? 16777215 : 10132122, a), true);
      if (!role.isEmpty()) {
         g.drawString(font, role, x + 5 + font.width(action) + 4, top + 3, fade(14275782, a), true);
      }
   }

   private record Line(Component key, Component action, Component role, boolean enabled) {
      String text() {
         return this.key.getString() + "|" + this.action.getString() + "|" + (this.role == null ? "" : this.role.getString());
      }
   }
}
