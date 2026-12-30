package com.fullfud.fullfud.core;

public final class QmpManpadAmmo {
   private QmpManpadAmmo() {
   }

   public static boolean isLauncher(String packId, String systemName) {
      return "qmp_d".equals(packId) && ("igla_s".equals(systemName) || "igla_s1".equals(systemName) || "stinger".equals(systemName));
   }

   public static boolean isSupported(String packId, String systemName) {
      return "qmp_a".equals(packId) && ("iglas_rok".equals(systemName) || "sov_ammo_9m342".equals(systemName) || "usa_ammo_stinger_post".equals(systemName));
   }
}
