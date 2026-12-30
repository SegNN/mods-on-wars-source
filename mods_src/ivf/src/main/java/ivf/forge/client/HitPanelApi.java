package ivf.forge.client;

import ivf.forge.IvfClientConfig;

public final class HitPanelApi {
   private HitPanelApi() {
   }

   public static boolean visible() {
      return (Boolean)IvfClientConfig.HIT_PANEL_VISIBLE.get();
   }

   public static boolean toggle() {
      boolean next = !(Boolean)IvfClientConfig.HIT_PANEL_VISIBLE.get();
      IvfClientConfig.HIT_PANEL_VISIBLE.set(next);
      IvfClientConfig.SPEC.save();
      if (!next) {
         InspectionClient.clearReplay();
      }

      return next;
   }
}
