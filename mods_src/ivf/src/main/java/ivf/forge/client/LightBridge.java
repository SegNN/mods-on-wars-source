package ivf.forge.client;

public final class LightBridge {
   private LightBridge() {
   }

   public static boolean shaderPackInUse() {
      return IrisCompat.shaderPackInUse();
   }
}
