package ivf.forge.client;

public final class FlipBackApi {
   private FlipBackApi() {
   }

   public static int overturnedTarget() {
      return FlipBackClient.nearestOverturned();
   }

   public static boolean startAuto(int entityId) {
      return FlipBackClient.beginAuto(entityId);
   }

   public static void externalKey(boolean down) {
      FlipBackClient.external(down);
   }

   public static int[] flipState() {
      return FlipBackClient.widgetState();
   }

   public static int[] shoveState() {
      return ShoveClient.state();
   }
}
