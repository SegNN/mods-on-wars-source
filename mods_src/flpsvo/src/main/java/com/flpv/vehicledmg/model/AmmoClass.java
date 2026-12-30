package com.flpv.vehicledmg.model;

public enum AmmoClass {
   SMALL_ARMS("пистолетная"),
   RIFLE("винтовочная"),
   HEAVY_MG("крупнокалиберная"),
   AUTOCANNON("автопушка"),
   CANNON_AP("бронебойный снаряд"),
   CANNON_HE("фугасный снаряд"),
   ATGM_HEAT("ПТУР"),
   ROCKET_HEAT("реактивная граната"),
   GRENADE("граната"),
   SHRAPNEL("осколок"),
   BLAST("взрыв"),
   COLLISION("столкновение"),
   FIRE("огонь"),
   MELEE("ближний бой"),
   UNKNOWN("неизвестно");

   private final String russian;

   private AmmoClass(String var3) {
      this.russian = var3;
   }

   public String russian() {
      return this.russian;
   }

   public boolean isExplosive() {
      return this == CANNON_HE || this == GRENADE || this == BLAST || this == ATGM_HEAT || this == ROCKET_HEAT;
   }

   public boolean isShaped() {
      return this == ATGM_HEAT || this == ROCKET_HEAT;
   }

   public boolean isKinetic() {
      return this == SMALL_ARMS || this == RIFLE || this == HEAVY_MG || this == AUTOCANNON || this == CANNON_AP || this == SHRAPNEL;
   }

   public boolean isAreaEffect() {
      return this == GRENADE || this == BLAST;
   }
}
