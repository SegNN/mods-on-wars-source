package com.flpv.compat;

import java.util.UUID;

public final class VehicleStatus {
   public final UUID vehicleId;
   public final String vehicleName;
   public final int fuelCurrent;
   public final int fuelMax;
   public final int fuelPct;
   public final int mainAmmoCurrent;
   public final int mainAmmoMax;
   public final int mainAmmoPct;
   public final boolean hasMainAmmo;
   public final int specialAmmoCurrent;
   public final int specialAmmoMax;
   public final int specialAmmoPct;
   public final boolean hasSpecialAmmo;
   public final int overallReadinessPct;

   public VehicleStatus(
      UUID var1,
      String var2,
      int var3,
      int var4,
      int var5,
      int var6,
      int var7,
      int var8,
      boolean var9,
      int var10,
      int var11,
      int var12,
      boolean var13,
      int var14
   ) {
      this.vehicleId = var1;
      this.vehicleName = var2;
      this.fuelCurrent = var3;
      this.fuelMax = var4;
      this.fuelPct = var5;
      this.mainAmmoCurrent = var6;
      this.mainAmmoMax = var7;
      this.mainAmmoPct = var8;
      this.hasMainAmmo = var9;
      this.specialAmmoCurrent = var10;
      this.specialAmmoMax = var11;
      this.specialAmmoPct = var12;
      this.hasSpecialAmmo = var13;
      this.overallReadinessPct = var14;
   }

   public UUID vehicleId() {
      return this.vehicleId;
   }

   public String vehicleName() {
      return this.vehicleName;
   }

   public int fuelCurrent() {
      return this.fuelCurrent;
   }

   public int fuelMax() {
      return this.fuelMax;
   }

   public int fuelPct() {
      return this.fuelPct;
   }

   public int mainAmmoCurrent() {
      return this.mainAmmoCurrent;
   }

   public int mainAmmoMax() {
      return this.mainAmmoMax;
   }

   public int mainAmmoPct() {
      return this.mainAmmoPct;
   }

   public boolean hasMainAmmo() {
      return this.hasMainAmmo;
   }

   public int specialAmmoCurrent() {
      return this.specialAmmoCurrent;
   }

   public int specialAmmoMax() {
      return this.specialAmmoMax;
   }

   public int specialAmmoPct() {
      return this.specialAmmoPct;
   }

   public boolean hasSpecialAmmo() {
      return this.hasSpecialAmmo;
   }

   public int overallReadinessPct() {
      return this.overallReadinessPct;
   }
}
