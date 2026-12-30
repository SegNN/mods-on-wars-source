package ivf.humvee;

public final class HumveePhysicalRecoil {
   public static HumveePhysicalRecoil.Profile profile(HumveeVariant variant, HumveeWeaponSystem.Weapon weapon) {
      return switch (weapon) {
         case M2 -> new HumveePhysicalRecoil.Profile(50.0, variant.defaultWeapon().equals("crows") ? 0.065 : 0.025);
         case DSHK -> new HumveePhysicalRecoil.Profile(55.0, 0.025);
         case MK19 -> new HumveePhysicalRecoil.Profile(65.0, 0.045);
         case TOW -> new HumveePhysicalRecoil.Profile(3.0, 0.1);
         case SMOKE -> new HumveePhysicalRecoil.Profile(2.0, 0.04);
         case KPVT -> new HumveePhysicalRecoil.Profile(90.0, 0.03);
         case PKT -> new HumveePhysicalRecoil.Profile(12.0, 0.02);
         case S60_HE, S60_AP -> new HumveePhysicalRecoil.Profile(3000.0, 0.06);
         case A72_AP, A72_HE -> new HumveePhysicalRecoil.Profile(600.0, 0.05);
         case SPRUT_AP, SPRUT_HEAT, SPRUT_HE -> new HumveePhysicalRecoil.Profile(4000.0, 0.1);
         case TOS -> new HumveePhysicalRecoil.Profile(0.0, 0.025);
         case GRAD -> new HumveePhysicalRecoil.Profile(900.0, 0.06);
         case TURNTABLE -> new HumveePhysicalRecoil.Profile(1600.0, 0.08);
         case NONE -> new HumveePhysicalRecoil.Profile(0.0, 0.025);
      };
   }

   private HumveePhysicalRecoil() {
   }

   public record Profile(double impulse, double duration) {
   }
}
