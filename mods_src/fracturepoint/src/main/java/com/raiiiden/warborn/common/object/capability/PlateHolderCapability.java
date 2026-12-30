package com.raiiiden.warborn.common.object.capability;

import com.raiiiden.warborn.common.object.plate.MaterialType;
import com.raiiiden.warborn.common.object.plate.Plate;
import com.raiiiden.warborn.common.object.plate.ProtectionTier;
import net.minecraftforge.registries.RegistryObject;

public interface PlateHolderCapability {
   boolean hasFrontPlate();

   boolean hasBackPlate();

   Plate getFrontPlate();

   Plate getBackPlate();

   void insertFrontPlate(Plate var1);

   void insertBackPlate(Plate var1);

   void insertFrontPlate(ProtectionTier var1, MaterialType var2);

   void insertBackPlate(ProtectionTier var1, MaterialType var2);

   void damageFrontPlate(float var1);

   void damageBackPlate(float var1);

   void removeFrontPlate();

   void removeBackPlate();

   default void insertFrontPlate(RegistryObject<ProtectionTier> tierRef, RegistryObject<MaterialType> materialRef) {
      this.insertFrontPlate((ProtectionTier)tierRef.get(), (MaterialType)materialRef.get());
   }

   default void insertBackPlate(RegistryObject<ProtectionTier> tierRef, RegistryObject<MaterialType> materialRef) {
      this.insertBackPlate((ProtectionTier)tierRef.get(), (MaterialType)materialRef.get());
   }
}
