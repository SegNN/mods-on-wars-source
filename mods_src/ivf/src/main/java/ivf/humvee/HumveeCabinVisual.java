package ivf.humvee;

public final class HumveeCabinVisual {
   public static final String GEAR = "peredacha";
   public static final String TRANSFER = "transfer_lever";

   private HumveeCabinVisual() {
   }

   public static HumveeCabinPose.Lever lever(String mesh) {
      return switch (mesh) {
         case "peredacha" -> HumveeCabinPose.Lever.GEAR;
         case "transfer_lever" -> HumveeCabinPose.Lever.TRANSFER;
         default -> null;
      };
   }
}
