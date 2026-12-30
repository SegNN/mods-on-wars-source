package ivf.humvee;

public enum SightClearance {
   WHOLE,
   GUN_CAMERA,
   PERISCOPE,
   INSTRUMENT;

   public boolean draws(String mesh, boolean turret, boolean kit, boolean lid) {
      if (this == WHOLE) {
         return true;
      } else {
         return !kit && !reactive(mesh) && (this != INSTRUMENT || !turret) ? this != PERISCOPE || turret || !lid : false;
      }
   }

   private static boolean reactive(String mesh) {
      return mesh.startsWith("bart_") || mesh.startsWith("kontakt");
   }
}
